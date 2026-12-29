# Compatibilidade — FP Morphic × FPtube

## Matriz de Versões Android

| API / Versão | Status | Comportamento FP Morphic |
|---|---|---|
| Android 11 (API 30) | Suportado (`minSdk = 30`) | `Brush.linearGradient` direcional, `MorphicHaptics` (`CONFIRM`/`REJECT`), Scoped Storage `MediaStore`, `OnThermalStatusChangedListener`, `PictureInPicture` |
| Android 12 (API 31) | Suportado | Mesmo pipeline estável sem AGSL |
| Android 13 (API 33) | Suportado | Ativa `RuntimeShader` AGSL estático em `ADVANCED`/`ULTRA`, `RECEIVER_NOT_EXPORTED` explícito, `POST_NOTIFICATIONS` sob demanda |
| Android 14–16 (API 34–36) | Suportado | Edge-to-edge nativo, `FOREGROUND_SERVICE_TYPE_DATA_SYNC`, `isNavigationBarContrastEnforced = false` |
| Android 17 (API 37) | Testado fisicamente (`SM_A346M`) | `compileSdk = 37`, `targetSdk = 37`; build/instalação/execução validados no Samsung Galaxy A34 5G |

## Fatores de Forma e Janelas

- **Smartphones Retrato (`< 600.dp`)**: `MorphicBar` inferior acoplada ao `MorphicMiniPlayer` e recolhimento automático ao abrir o teclado (`IME`).
- **Smartphones Paisagem / Dobráveis / Tablets (`>= 600.dp`)**: `MorphicNavigationRail` lateral com `displayCutout` insets, layout duas colunas em `SearchScreen` e `LazyVerticalGrid(GridCells.Adaptive(310.dp))` em `DownloadsScreen`.
- **Mudanças de Configuração**: `rememberSaveable` em `urlText`, `selectedType`, `selectedFormatId`, `isSearchActive`, `showSortDialog`, `isChecked` legal e filtro de idioma; `rememberLazyListState()` / `rememberLazyGridState()`; sessão de mídia compartilhada em `MorphicPlaybackManager`.
- **Não foi adicionado** `android:configChanges` nem lock de orientação em `MainActivity`.
