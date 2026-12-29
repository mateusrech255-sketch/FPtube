# Morphic Context Engine

Implementação: [MorphicContextEngine.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/context/MorphicContextEngine.kt).

## Sinais Determinísticos (`MorphicContextState`)

| Campo | Origem | Impacto |
|---|---|---|
| `windowSizeClass` | `screenWidthDp` (`COMPACT < 600`, `MEDIUM 600..839`, `EXPANDED >= 840`) | Alterna `MorphicBar` ↔ `MorphicNavigationRail`, layout 1↔2 colunas em `SearchScreen` e grade adaptativa em `DownloadsScreen` |
| `isLandscape` | `Configuration.ORIENTATION_LANDSCAPE` | Adaptação de navegação e player |
| `activeDownloadsCount` / `queuedDownloadsCount` | `DownloadsViewModel.summary` | Badge, filamento na barra e teto adaptativo de efeitos |
| `isPlaybackActive` / `isVideoFullscreen` | `MorphicPlaybackManager.sessionState` | Priorização de pipeline multimídia |
| `isPowerSaveMode` | `PowerManager.isPowerSaveMode` + `ACTION_POWER_SAVE_MODE_CHANGED` | Downgrade imediato para `ESSENTIAL` e desativação do `MorphicAmbientEngine` |
| `thermalLevel` | `PowerManager.OnThermalStatusChangedListener` (`API 30+`) | `MODERATE` limita a `BALANCED`; `SEVERE+` força `ESSENTIAL` |
| `isLowRamDevice` | `ActivityManager.isLowRamDevice` | Força `ESSENTIAL` e habilita `RGB_565` + cache Coil reduzido (10%) |
| `systemReduceMotion` | `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` | Transições lineares curtas sem molas |

## Ciclo de Vida

`rememberSystemEnvironmentContext()` é registrado **uma única vez na raiz (`MainActivity`)**, usando `DisposableEffect` com `Context.RECEIVER_NOT_EXPORTED` (API 33+) e desregistro limpo no `onDispose`. Nenhum item de lista registra receivers ou listeners.
