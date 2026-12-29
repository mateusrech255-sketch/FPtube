# Segurança, Privacidade e Conformidade — FPtube

## Princípios de Privacidade por Padrão

- Sem conta obrigatória, sem anúncios, sem rastreadores, sem telemetria em nuvem e sem `AD_ID`.
- Logs permanecem exclusivamente locais em Room (`DatabaseLogger`), com sanitização automática de URLs, IDs de vídeo e tokens/segredos (`sanitizeLogText`).
- `android:allowBackup="false"` e `android:usesCleartextTraffic="false"` (`network_security_config.xml` permite apenas HTTPS com CAs do sistema).
- Acesso à área de transferência ocorre **somente por clique explícito** no botão Colar (`MorphicClipboardAction`), nunca em background.

## Hardening de Componentes, Intents e URIs

| Vetor | Medida Aplicada |
|---|---|
| Permissões invasivas | 15 permissões sensíveis bloqueadas via `tools:node="remove"` em `AndroidManifest.xml` |
| `INITIAL_ROUTE` (`MainActivity`) | Validada em `onCreate` e `onNewIntent` contra allowlist estrita `setOf("search", "downloads", "settings")` |
| `ACTION_SEND` (`ShareActivity`) | Suporta `onNewIntent`, limita texto recebido a `4096` chars e valida URL via `NetworkSecurityUtils.isSafeExternalUrl(..., resolveDns = false)` |
| `FileUriExposedException` (`VideoPlayerActivity`) | `openInExternalPlayer()` converte URIs `file://` através de `FileProvider.getUriForFile` |
| `PendingIntent` | Todos os `PendingIntent` de notificações usam `PendingIntent.FLAG_IMMUTABLE` |
| SSRF e OOM de rede | `NetworkSecurityUtils` valida cada redirect contra loopback/RFC 1918/CGNAT/link-local/metadata e limita leituras de texto a 8 MB |
| Path Traversal | `FileMover.sanitizeFileName` e `NetworkSecurityUtils.sanitizeFileId` bloqueiam `../`, `/`, `\`, caracteres de controle e nomes >120 chars |
| Conformidade `play` vs `foss` | `EnginePolicyHolder` aplica `ALLOW_YOUTUBE` e `ALLOW_WATERMARK_REMOVAL` conforme o flavor (`foss` = `true`, `play` = `false`) |
| `FileProvider` | Exportado como `false`, `grantUriPermissions="true"`, escopado a diretórios privados em `file_paths.xml` |
| Verificação de atualização (`AppUpdateChecker`) | Consulta apenas HTTPS (`api.github.com` e `fpagency.com.br`), payload limitado a 256 KB, validação anti-SSRF via `NetworkSecurityUtils`, allowlist estrita de hosts (`fpagency.com.br`, `www.fpagency.com.br`, `github.com`) e abertura via `Intent.ACTION_VIEW` sem `REQUEST_INSTALL_PACKAGES` |

## Nota de Segurança Operacional

O FPtube não implementa bypass de DRM, autenticação privada ou controles técnicos de acesso; respeita integralmente as políticas das plataformas e os termos de uso aceitos no onboarding (`LegalOnboardingScreen`).
