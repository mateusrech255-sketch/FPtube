# Ecossistema de Componentes — FP Morphic

Todos os componentes abaixo existem e estão em uso real no FPtube.

## Primitivos Reutilizáveis (`:core:ui` — `br.com.fpagency.fptube.morphic`)

| Arquivo | Componentes |
|---|---|
| `components/MorphicSurface.kt` | `MorphicSurface`, `MorphicCard` (cantos adaptativos + `morphicTouch` + `morphicMaterial`) |
| `components/MorphicButtons.kt` | `MorphicButton` (`PRIMARY`, `SECONDARY`, `TONAL`, `DESTRUCTIVE`), `MorphicCompactButton`, `MorphicIconButton` |
| `components/MorphicInputs.kt` | `MorphicTextField`, `MorphicSearchBar`, `MorphicSlider`, `MorphicSwitch` |
| `components/MorphicSelectors.kt` | `MorphicBadge`, `MorphicChip`, `MorphicSegmentedSelector`, `MorphicTabs` |
| `components/MorphicFeedback.kt` | `MorphicProgress` (`progressProvider` em Draw phase), `MorphicSkeleton`, `MorphicSectionHeader`, `MorphicSettingRow`, `MorphicEmptyState`, `MorphicErrorState`, `MorphicDialog`, `MorphicBottomSheet` |
| `navigation/MorphicBar.kt` | `MorphicBar` (crista especular deformada por mola + slot `miniPlayerContent` + IME aware), `MorphicNavigationRail` |

## Especializações do FPtube (`:app` — `br.com.fpagency.fptube.ui.morphic`)

| Arquivo | Componentes |
|---|---|
| `links/MorphicLinkComponents.kt` | `MorphicLinkInput`, `MorphicPlatformIndicator`, `MorphicLinkPreviewCard`, `MorphicFormatOptionCard` |
| `downloads/MorphicDownloadComponents.kt` | `MorphicDownloadSummary`, `MorphicDownloadCard` (`isSelectedProvider` lambda), `MorphicMediaDetailsContent`, `MorphicSortOrderList` |
| `player/MorphicMiniPlayer.kt` | `MorphicMiniPlayer` |
| `player/MorphicPlayerOverlay.kt` | `MorphicPlayerOverlay` (Cinema Mode, duplo-toque, velocidade, faixas) |
| `player/MorphicPlaybackManager.kt` | `MorphicPlaybackManager` (ExoPlayer + MediaSession compartilhados) |
| `player/MorphicAmbientEngine.kt` | `MorphicAmbientEngine` |

## Componentes do Prompt Não Criados Separadamente (Escopo Pragmático)

Para evitar código morto sem uso real, `MorphicDropdown`, `MorphicTooltip`, `MorphicSnackbar`, `MorphicCheckbox`, `MorphicFloatingButton` e `MorphicSelectionIndicator` foram atendidos pelos primitivos Material 3 temados ou `MorphicDialog`/`MorphicChip` existentes no app.
