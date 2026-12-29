# Arquitetura de Armazenamento — FPtube

## Conformidade com Scoped Storage (API 30+)

O FPtube opera com **zero permissões invasivas de armazenamento** (todas bloqueadas preventivamente em `AndroidManifest.xml` via `tools:node="remove"`):
- `MANAGE_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, `READ_MEDIA_IMAGES` e `READ_MEDIA_VISUAL_USER_SELECTED` removidas explicitamente.

## Fluxo de Gravação (`FileMover.kt`)

1. **SAF (Pasta Personalizada Opcional)**: agora exposta ao usuário em **Configurações → Downloads → Local dos downloads** via `ActivityResultContracts.OpenDocumentTree()`, persistindo permissão com `takePersistableUriPermission(READ | WRITE)`.
2. **MediaStore (Padrão)**: gravação atômica usando `IS_PENDING = 1` → cópia → `IS_PENDING = 0` nas coleções `Movies/FPtube`, `Music/FPtube`, `Pictures/FPtube` ou `Downloads/FPtube`. Em falha, remove entradas órfãs `IS_PENDING = 1`.
3. **Fallback privado**: diretório `getExternalFilesDir(DIRECTORY_DOWNLOADS)/FPtube`, validado com `canonicalPath` contra path traversal.

## Segurança e Integridade

- `FileMover.sanitizeFileName` remove caracteres proibidos, sequências `..` e limita nomes a 120 caracteres.
- `SegmentedDownloader.hasEnoughDiskSpace` verifica `StatFs.availableBytes >= requiredBytes + 16 MB` antes de iniciar transferências grandes.
- `StorageUtils.renameFile` e `deleteFile` operam com `ContentResolver` / `DocumentFile` para URIs `content://` e validação de diretório canônico para arquivos legados.
- `StorageAuditManager.performEmergencyCleanup` limpa cache (>1h), temporários órfãos em `no_backup/downloads` (>6h por padrão), relatórios antigos e diretórios legados de plugins — **nunca apaga arquivos concluídos do usuário**.
