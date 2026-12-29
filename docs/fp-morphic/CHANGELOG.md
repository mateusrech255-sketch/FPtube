# Changelog — FP Morphic × FPtube

## [1.0.0] (FPtube `1.0.1`) — 2026-12-29

### Adicionado
- Sistema de tokens `MorphicTokens` com 5 paletas (Dark, AMOLED, Light, High Contrast Dark, High Contrast Light) e tipografia `monoMetric` (`tnum`).
- Motores centrais: `MorphicContextEngine`, `MorphicAutoTierResolver` (5 modos + histerese de 15 s), `MorphicMaterialEngine` (8 materiais), `MorphicShaders` (AGSL estático API 33+), `MorphicMotionTokens`, `MorphicHaptics` e `MorphicTouchNode` (`Modifier.Node`).
- Ecossistema de componentes reutilizáveis em `:core:ui` e componentes especializados do FPtube em `:app`.
- Navegação adaptativa `MorphicBar` (crista especular deformada por mola + IME aware + slot `MorphicMiniPlayer`) e `MorphicNavigationRail`.
- `BandwidthController` global e `DownloadTransferCoordinator` (concorrência real 1..50 + teto global de 24 conexões HTTP).
- `MorphicPlaybackManager` (`ExoPlayer` + `MediaSession` únicos compartilhados), `MorphicMiniPlayer`, `MorphicPlayerOverlay`, modo `MorphicCinema`, PiP e `MorphicAmbientEngine`.
- Seletor SAF de pasta personalizada, configurações padrão de download/áudio, acessibilidade, reprodução e limpeza de temporários em `SettingsScreen`.
- 7 modos de ordenação, alternância Lista/Grade adaptativa e ficha técnica `MorphicMediaDetailsContent` na biblioteca.
- Novos testes unitários em `MorphicEnginesTest`, `DownloadsSortAndSecurityTest` e `DownloadTransferCoordinatorTest`.
- 24 documentos técnicos em `docs/fp-morphic/` e `docs/fptube/`.

### Corrigido
- `simultaneousDownloads` agora é efetivamente aplicado pelo motor via `DownloadTransferCoordinator`.
- `DownloadWorker` agora persiste `downloadedSize` e `totalSize` reais e preserva `.part`/`.seg` em falhas transitórias para retomada HTTP Range.
- Removido I/O síncrono de disco (`File.exists()`/`length()`) de `FormatUtils.formatSizeProgress(...)` na Main Thread.
- Corrigido potencial `ClassCastException` de `ContextWrapper` em `Theme.kt` via `findHostActivity()`.
- Corrigido potencial `FileUriExposedException` em `VideoPlayerActivity.openInExternalPlayer()` usando `FileProvider`.
- Corrigido polling infinito em background em `DiagnosticViewModel` usando `SharingStarted.WhileSubscribed(5000)`.
- Corrigidos qualificadores AGSL `layout(color)` em `MorphicShaders.kt` para compatibilidade real com `setColorUniform(...)` no Skia/SDK 37.

## [1.0.1] — 2026-12-29

### Adicionado
- Verificação obrigatória de novas versões via HTTPS (`AppUpdateChecker` e `AppUpdateManager`), consultando GitHub Releases (`FPtube-APK` / `fptube-vX.Y.Z.apk`) e `https://fpagency.com.br/fptube`, com persistência em DataStore e rechecagem automática ao voltar ao primeiro plano ou recuperar rede.
- Tela de bloqueio `MorphicForceUpdateScreen` integrada a `MainActivity`, `ShareActivity` e `VideoPlayerActivity`, com redirecionamento seguro via `Intent.ACTION_VIEW` (sem permissão `REQUEST_INSTALL_PACKAGES`).
- Testes unitários em `AppUpdateCheckerTest` cobrindo comparação semântica, pré-lançamentos, tag contínua `FPtube-APK`, manifesto/HTML oficial e sanitização de URLs.

### Alterado
- Removido o selo `"Beyond Glass. Beyond Static."` da tela inicial (`SearchScreen`).
- Removido o subtítulo `"FPtube • Powered by FP Morphic"` da tela de configurações (`SettingsScreen`).
- Atualizado o destino do link `official_repository` em `SettingsScreen` para `https://fpagency.com.br/fptube`.

