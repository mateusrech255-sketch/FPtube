# FP Morphic — Adaptive Digital Matter

> **Beyond Glass. Beyond Static.**  
> **Organização:** FP Agency  
> **Aplicação de referência:** FPtube (`1.0.1`, `br.com.fpagency.tube`)  
> **Reutilização planejada:** Ecossistema FP Agency (incluindo FPedit)

## Visão Geral

**FP Morphic** é a linguagem proprietária de design e engenharia de interface da FP Agency, implementada diretamente sobre Kotlin, Jetpack Compose e Material 3 (como camada de semântica e acessibilidade), com suporte a Android 11+ (`minSdk = 30`, `compileSdk = 37`, `targetSdk = 37`).

Diferente de abordagens baseadas em transparência excessiva, desfoque contínuo ou cópia de estéticas existentes (Liquid Glass, Glassmorphism, Neumorphism), o FP Morphic modela **matéria digital adaptativa**: superfícies minerais/metálicas discretas com iluminação direcional estática, geometria responsiva ao estado, movimento físico interrompível, feedback háptico opcional e adaptação determinística ao desempenho e estado real do dispositivo.

## Módulos e Organização no FPtube

- **Núcleo reutilizável (`:core:ui`)**: `br.com.fpagency.fptube.morphic.*`
  - `tokens/`, `theme/`, `context/`, `performance/`, `rendering/`, `materials/`, `motion/`, `haptics/`, `interaction/`, `components/`, `navigation/`.
- **Especializações FPtube (`:app`)**: `br.com.fpagency.fptube.ui.morphic.*`
  - `links/`, `downloads/`, `player/`, `preview/`.

## Índice da Documentação

| Documento | Escopo |
|---|---|
| [DESIGN_PHILOSOPHY.md](DESIGN_PHILOSOPHY.md) | Os 8 pilares conceituais e posicionamento visual |
| [DESIGN_TOKENS.md](DESIGN_TOKENS.md) | Paletas WCAG 2.2 AA/AAA, tipografia tabular, shapes, espaçamentos e orçamentos de quadro |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Separação entre núcleo compartilhável e camada de produto |
| [MATERIAL_ENGINE.md](MATERIAL_ENGINE.md) | 8 materiais digitais e shader AGSL estático (API 33+) |
| [MOTION_ENGINE.md](MOTION_ENGINE.md) | Tokens temporais, física de molas e redução de movimento |
| [TOUCH_ENGINE.md](TOUCH_ENGINE.md) | Resposta tátil com `Modifier.Node` e `MorphicHaptics` |
| [CONTEXT_ENGINE.md](CONTEXT_ENGINE.md) | Adaptação determinística ao ambiente e `WindowSizeClass` |
| [PERFORMANCE_ENGINE.md](PERFORMANCE_ENGINE.md) | 5 modos de qualidade visual com histerese assimétrica (15 s) |
| [COMPONENTS.md](COMPONENTS.md) | Catálogo de componentes reutilizáveis e fachada `FPTubeComponents` |
| [ACCESSIBILITY.md](ACCESSIBILITY.md) | Contraste, TalkBack, alvos de 48 dp, i18n (31 idiomas) e RTL |
| [INTEGRATION_GUIDE.md](INTEGRATION_GUIDE.md) | Como adotar FP Morphic em outros apps FP Agency (ex.: FPedit) |
| [COMPATIBILITY.md](COMPATIBILITY.md) | Matriz API 30–37, fallbacks e fatores de forma |
| [BENCHMARKS.md](BENCHMARKS.md) | Métricas reais medidas antes × depois |
| [CHANGELOG.md](CHANGELOG.md) | Histórico de alterações |
| [ROADMAP.md](ROADMAP.md) | Evoluções planejadas |
