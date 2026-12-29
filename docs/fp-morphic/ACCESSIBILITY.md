# Acessibilidade e Internacionalização — FP Morphic

Referência complementar: **WCAG 2.2 AA** (contraste >= 4.5:1 padrão, >= 7.0:1 em Alto Contraste).

## Verificações Automatizadas

Em [MorphicEnginesTest.kt](../../app/src/test/java/com/example/fptube/MorphicEnginesTest.kt), `testWcagContrastRatiosForAllPalettes` valida matematicamente:
- `Dark`, `Amoled` e `Light`: `onCanvas/canvas`, `onSurface/surfaceCore`, `onSurfaceMuted/surfaceCore` >= **4.5:1**.
- `HighContrastDark` e `HighContrastLight`: `onCanvas/canvas`, `onSurface/surfaceCore`, `onPrimary/primary` >= **7.0:1**.

## Recursos de Acessibilidade Implementados

- **TalkBack e Semântica**: `Role.Tab`, `Role.Button`, `Role.RadioButton`, `selected`, `contentDescription` em todos os botões de ícone e `ProgressBarRangeInfo` em `MorphicProgress`.
- **Alvos de toque**: `defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)` ou `minimumInteractiveComponentSize()` nos botões e itens interativos.
- **Independência cromática**: estados de download exibem ícone distinto + rótulo textual + cor semântica (nunca apenas cor).
- **Redução de movimento**: respeita `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` e oferece toggle manual em **Configurações → Acessibilidade**.
- **Feedback háptico opcional**: toggle manual sem exigir permissão `VIBRATE`.
- **Escala tipográfica e RTL**: tamanhos em `sp`, `padding(start/end)`, `Arrangement`, ícones `AutoMirrored` (`ArrowBack`).

## Internacionalização (i18n)

- O repositório mantém **30 idiomas individuais + `zh` genérico + `System` (31 opções no seletor)** em `core/ui/src/main/res/values-*/strings.xml` e `app/src/main/res/xml/locales_config.xml`.
- Todas as novas strings de FP Morphic foram adicionadas em **PT (default)**, **EN (`values-en`)** e **ES (`values-es`)**.
- Nos arquivos de idiomas secundários restantes, `tools:ignore="MissingTranslation"` evita falhas de Lint em Release; tradução nativa dos demais 27 locales permanece no roadmap.
- Strings antes fixas em `SearchScreen`, `ShareScreen`, `VideoPlayerActivity` e `SettingsScreen` foram migradas para `strings.xml`.
