# Design Tokens — FP Morphic

Fonte de verdade: [MorphicTokens.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/tokens/MorphicTokens.kt).

## Cores Institucionais Preservadas (`MorphicBrandPalette`)

| Token | Hex | Uso |
|---|---|---|
| `PrimaryBlue` | `#007AFF` | Identidade primária (Dark / AMOLED) |
| `PrimaryBlueDark` | `#0056B3` | Tom de apoio institucional |
| `PrimaryBlueAccessibleLight` | `#005BC5` | Primária calibrada para contraste >= 5.7:1 no tema claro |
| `SecondaryCyan` | `#5AC8FA` | Destaque secundário / preparação |
| `BrandSolarStart` | `#FFC107` | Gradiente oficial do ícone do launcher |
| `BrandFlameEnd` | `#FF3D00` | Gradiente oficial do ícone do launcher |

## Paletas Semânticas (`MorphicPalettes`)

- **`Dark`**: `canvas = #08090C`, `surfaceCore = #111318`, `surfaceSatin = #161921`, `surfaceCarbon = #0E1015`, `surfaceCeramic = #1C2029`, `surfaceTitanium = #171B24`, `onCanvas = #F2F4F8`, `onSurfaceMuted = #A9B2C3`.
- **`Amoled`**: deriva de `Dark` com `canvas = #000000`, `surfaceCore = #07080B`, `surfaceCarbon = #050608`, `rimSpecular = #36FFFFFF`.
- **`Light`**: `canvas = #F4F6FA`, `surfaceCore = #FFFFFF`, `surfaceCarbon = #E8EDF5`, `surfaceTitanium = #EDF1F7`, `onCanvas = #0D1117`, `onSurfaceMuted = #475263`.
- **`HighContrastDark` / `HighContrastLight`**: bordas reforçadas (`outlineStrong`) e contraste >= 7.0:1 validado por teste unitário (`MorphicEnginesTest.testWcagContrastRatiosForAllPalettes`).

## Tipografia (`MorphicTypographyTokens`)

| Estilo | Tamanho | Peso | Observação |
|---|---:|---|---|
| `displayLarge` | `30.sp` | Black | Títulos principais |
| `headlineMedium` | `24.sp` | Bold | Cabeçalhos |
| `titleLarge` / `titleMedium` / `titleSmall` | `20/16/14.sp` | SemiBold | Cards, barras e itens |
| `bodyLarge` / `bodyMedium` | `15/13.sp` | Normal | Conteúdo |
| `labelLarge` / `labelSmall` | `13/11.sp` | SemiBold / Medium | Controles e metadados |
| `monoMetric` | `12.sp` | SemiBold (`Monospace`) | `fontFeatureSettings = "tnum"` (velocidade, ETA, bytes, clock) |

## Geometria, Espaçamento e Elevação

- **`MorphicShapeTokens`**: `xs = 8.dp`, `sm = 12.dp`, `md = 16.dp`, `lg = 22.dp`, `xl = 28.dp`, `pill = 999.dp`.
- **`MorphicSpacingTokens`**: `xxs = 4.dp`, `xs = 8.dp`, `sm = 12.dp`, `md = 16.dp`, `lg = 24.dp`, `xl = 32.dp`, `xxl = 48.dp`.
- **`MorphicElevationTokens`**: `flat = 0.dp`, `low = 2.dp`, `medium = 6.dp`, `high = 12.dp`.
- **`MorphicInteractionTokens`**: `minTouchTarget = 48.dp`, `pressScale = 0.975f`, `softPressScale = 0.985f`, `disabledAlpha = 0.42f`.

## Orçamentos Teóricos de Quadro (`MorphicPerformanceTokens`)

| Taxa | Orçamento |
|---:|---:|
| 60 Hz | `16.67 ms` |
| 90 Hz | `11.11 ms` |
| 120 Hz | `8.33 ms` |
| 144 Hz | `6.94 ms` |
| 165 Hz | `6.06 ms` |
