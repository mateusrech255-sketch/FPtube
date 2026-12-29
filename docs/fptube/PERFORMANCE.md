# Engenharia de Desempenho — FPtube

## Otimizações Aplicadas

### Jetpack Compose & Renderização
1. **Deferimento de fase (Draw/Layout)**: `MorphicProgress` lê `progressProvider: () -> Float` em `onDrawBehind`; `MorphicBar` anima a crista especular via `Path.rewind()` em `drawWithCache` e elevação de ícones em `graphicsLayer`.
2. **Custom Modifier com `Modifier.Node`**: `MorphicTouchElement` / `MorphicTouchNode` substituem qualquer uso de `Modifier.composed`, eliminando subcomposição e recomposição durante press/glow.
3. **Lazy Layouts**: `key` primitivo (`Long`/`String`) e `contentType` explícitos em `DownloadsScreen`, `DiagnosticScreen` e `DeveloperScreen`.
4. **Isolamento de seleção**: `MorphicDownloadCard` recebe `isSelectedProvider: () -> Boolean` em vez de ler `selectedIds.contains(id)` no escopo externo de `items`.
5. **Lifecycle-aware collection**: `collectAsStateWithLifecycle()` adotado em `MainActivity`, `MainScreen`, `SearchScreen`, `ShareActivity`, `ShareScreen`, `DownloadsScreen`, `SettingsScreen` e `VideoPlayerActivity`.
6. **Shader AGSL estático**: `MorphicShaders` compila e valida uma única vez, sem uniforms de tempo em superfícies estáticas, e desce para `BALANCED`/`ESSENTIAL` automaticamente sob pressão térmica/energética.

### Main Thread, I/O e Memória
1. **Zero I/O de disco em recomposição**: removido `File(filePath).exists()` / `file.length()` de `FormatUtils.formatSizeProgress(...)`.
2. **Cache Coil limitado**: `FPtubeApplication` implementa `ImageLoaderFactory` com `MemoryCache` (15% ou 10% em low-RAM), `DiskCache` (64 MB) e `RGB_565` automático em dispositivos low-RAM.
3. **Pool de threads limitado**: `WorkManager` configurado com `Executors.newFixedThreadPool(8)` e `DownloadTransferCoordinator` limitando o pool HTTP global a 24 conexões simultâneas.
4. **Suspensão de polling em background**: `DiagnosticViewModel` migrado para `SharingStarted.WhileSubscribed(5000)`.

Consulte medições reais e limitações em [BENCHMARKS.md](../fp-morphic/BENCHMARKS.md).
