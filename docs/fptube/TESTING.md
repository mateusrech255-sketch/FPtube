# Estratégia e Resultados de Testes — FPtube

## Execução Realizada via Gradle (Android Studio MCP)

Comando executado:
```text
:library:engine:testDebugUnitTest :app:testFossDebugUnitTest :app:testPlayDebugUnitTest :app:assembleFossDebug :app:assemblePlayDebug :app:assembleFossRelease
```

| Suíte | Resultado |
|---|---|
| `:library:engine:testDebugUnitTest` | **31 passed, 0 failed, 0 skipped** |
| `:app:testFossDebugUnitTest` | **19 passed, 0 failed, 0 skipped** |
| `:app:testPlayDebugUnitTest` | **19 passed, 0 failed, 0 skipped** |
| `:app:assembleFossDebug` | **Build OK** (`49,532,001 bytes`) |
| `:app:assemblePlayDebug` | **Build OK** (`49,168,481 bytes`) |
| `:app:assembleFossRelease` (R8) | **Build OK** (`6,370,627 bytes`) |

## Novos Testes Adicionados

1. [MorphicEnginesTest.kt](../../app/src/test/java/com/example/fptube/MorphicEnginesTest.kt) (5 testes):
   - Contraste WCAG 2.2 AA (`>= 4.5:1`) e Alto Contraste (`>= 7.0:1`) em todas as 5 paletas.
   - Downgrade imediato (`isPowerSaveMode`, `THERMAL_STATUS_SEVERE`, 5+ downloads) e histerese de upgrade de 15 s no `MorphicAutoTierResolver`.
   - Fallback API 30 sem AGSL.
   - `MorphicMotionTokens` respeitando `reduceMotion`.
   - Mapeamento de `MorphicThemeMode` e `MorphicWindowSizeClass`.
2. [DownloadsSortAndSecurityTest.kt](../../app/src/test/java/com/example/fptube/DownloadsSortAndSecurityTest.kt) (3 testes):
   - Todos os modos de ordenação + filtragem combinada em `DownloadsQueryProcessor`.
   - Allowlist `MainActivity.sanitizeInitialRoute`.
   - `FormatUtils.formatSizeProgress` em memória pura (sem I/O) + formatadores de duração e velocidade agregada.
3. [DownloadTransferCoordinatorTest.kt](../../library/engine/src/test/java/br/com/fpagency/fptube/engine/DownloadTransferCoordinatorTest.kt) (3 testes):
   - Teto global de 24 conexões HTTP mesmo em 50 downloads simultâneos.
   - Limite de concorrência e ordenação FIFO sem perda de tarefas.
   - `BandwidthController` parseando e atualizando limites `64 kbps`, `100 Mbps` e `Ilimitado`.

## Testes Não Executados Nesta Sessão

- **Testes instrumentados (`androidTest`) e reprodução/download real com mídia de rede**: não executados pois o `SM_A346M` estava com tela bloqueada (Keyguard/AOD) e sem servidor local de mídia.
- **Visual Lint / Renderização de Previews**: bloqueado por ausência de `androidx.compose.ui:ui-tooling` em `debugImplementation` (`Missing ComposeViewAdapter`).
