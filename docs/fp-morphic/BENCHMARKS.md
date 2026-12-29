# Benchmarks e Medições Reais — FP Morphic × FPtube

**Ambiente físico de referência:** Samsung Galaxy A34 5G (`SM_A346M`, `a34xub`), Android 17 (`SDK 37`).  
**Variante medida:** `fossDebug` (assinatura compatível para `adb install -r` não-destrutivo) + tamanho do artefato `fossRelease` (R8 ativo).  
**Observação crítica:** builds `debug` possuem verificação ART adicional; não representam o desempenho final do APK `release` (R8).

## 1. Artefatos de Build (Bytes Exatos)

| Artefato | Antes | Depois | Diferença |
|---|---:|---:|---:|
| `app-foss-debug.apk` | `47,542,873` (~45.34 MiB) | `49,532,001` (~47.24 MiB) | `+1,989,128` (+4.18%) |
| `app-play-debug.apk` | *(não medido no baseline)* | `49,168,481` (~46.89 MiB) | — |
| `app-foss-release-unsigned.apk` (R8 + shrinkResources) | *(não medido no baseline)* | `6,370,627` (~6.08 MiB) | — |

## 2. Inicialização e Memória no `SM_A346M` (`fossDebug`)

| Métrica | Baseline | Pós-implementação (1ª medição) | Pós-correção AGSL (`layout(color)`) |
|---|---:|---:|---:|
| Cold Start `WaitTime` (`am start -S -W`) | `3110 ms` | `3091 ms` | `3033 ms` |
| Warm Start `WaitTime` (baseline) | `21 ms` | *(não repetido — tela bloqueada)* | *(não repetido — tela bloqueada)* |
| `TOTAL PSS` | `62,612 KB` | `70,608 KB` | `79,096 KB` |
| `TOTAL RSS` | `148,440 KB` | `164,392 KB` | `172,248 KB` |
| `Native Heap` | `6,332 KB` | `7,676 KB` | `7,800 KB` |
| `Dalvik Heap` | `3,140 KB` | `5,272 KB` | `5,272 KB` |
| `Graphics` | `276 KB` | `276 KB` | `276 KB` |
| Erros `AndroidRuntime:E` | `0` | `0` | `0` |

> **Análise transparente do aumento de PSS (`+16.5 MB` em Debug):** o delta pós-implementação inclui a inicialização do `MorphicDesignTheme`, novas estruturas de `StateFlow`/`MorphicPlaybackManager` (lazy), sincronização de preferências em DataStore, e compilação do `RuntimeShader` AGSL na etapa final (+8.5 MB PSS). Recomenda-se perfilar em build `release` (R8 + Baseline Profile) e com o aparelho desbloqueado para validar o footprint real em produção.

## 3. Métricas Não Coletadas e Motivo Real

- **`gfxinfo` (P50 / P90 / P95 / P99 / Jank Rate interativo)**: não coletado com frames de navegação porque o `SM_A346M` estava com a tela bloqueada em `NotificationShade` / Keyguard/AOD durante a sessão (respeitou-se a política de não tentar desbloquear o dispositivo pessoal do usuário).
- **Renderização de Compose Previews / Visual Lint**: `studio_render_compose_preview` e `studio_visual_lint_service_tool` retornaram `Missing ComposeViewAdapter unable to render`, pois o projeto não declara `androidx.compose.ui:ui-tooling` em `debugImplementation`.
- **Throughput de download real / tempo de abertura do player / perda de quadros / temperatura / energia**: não medidos em laboratório de rede controlada nesta sessão; nenhum número foi estimado ou inventado.

## 4. Suíte de Testes Unitários (JVM)

| Módulo / Variant | Baseline | Final | Falhas |
|---|---:|---:|---:|
| `:library:engine:testDebugUnitTest` | `28` | `31` | `0` |
| `:app:testFossDebugUnitTest` | `11` | `19` | `0` |
| `:app:testPlayDebugUnitTest` | *(não executado)* | `19` | `0` |
