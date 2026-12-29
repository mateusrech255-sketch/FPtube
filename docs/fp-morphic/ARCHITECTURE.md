# Arquitetura Modular — FP Morphic

O design system foi organizado sem criar módulos Gradle desnecessários, separando claramente o núcleo reutilizável (`:core:ui`) das integrações específicas do FPtube (`:app`).

```mermaid
flowchart TD
    subgraph CoreUI[":core:ui — br.com.fpagency.fptube.morphic"]
        Tokens["tokens/ (MorphicTokens)"]
        Context["context/ (MorphicContextEngine)"]
        Perf["performance/ (MorphicAutoTierResolver)"]
        Shaders["rendering/ (MorphicShaders AGSL)"]
        Materials["materials/ (MorphicMaterialEngine)"]
        Motion["motion/ (MorphicMotionTokens)"]
        Haptics["haptics/ (MorphicHaptics)"]
        Touch["interaction/ (Modifier.Node Touch)"]
        Theme["theme/ (MorphicDesignTheme)"]
        Components["components/ (MorphicSurface, Button, ...)"]
        Nav["navigation/ (MorphicBar, Rail)"]
    end

    subgraph App[":app — br.com.fpagency.fptube.ui.morphic"]
        Links["links/ (MorphicLinkComponents)"]
        Downloads["downloads/ (MorphicDownloadComponents)"]
        Player["player/ (PlaybackManager, Overlay, MiniPlayer, Ambient)"]
    end

    Tokens --> Theme
    Context --> Perf
    Perf --> Theme
    Shaders --> Materials
    Materials --> Components
    Motion --> Theme
    Haptics --> Theme
    Touch --> Components
    Theme --> Components
    Theme --> Nav
    Components --> Links
    Components --> Downloads
    Components --> Player
    Nav --> App
```

## Provedores de `CompositionLocal`

`MorphicDesignTheme` fornece `MorphicTheme.colors`, `typography`, `shapes`, `spacing`, `elevation`, `interaction`, `motion`, `context`, `quality` e `haptics` via `staticCompositionLocalOf`, sincronizando também o `MaterialTheme` subjacente (para preservar acessibilidade, ripple nativo e compatibilidade com APIs Material 3 como `ModalBottomSheet` e `AlertDialog`).

## Compatibilidade de Pacotes no Repositório

Arquivos pré-existentes permanecem em `src/main/java/com/example/fptube/...` com `package br.com.fpagency.fptube...`. Novos arquivos FP Morphic residem em `src/main/java/br/com/fpagency/fptube/...`, mantendo total coerência de namespace.

## Fachada de Compatibilidade

[FPTubeComponents.kt](../../core/ui/src/main/java/com/example/fptube/core/ui/components/FPTubeComponents.kt) e [Theme.kt](../../core/ui/src/main/java/com/example/fptube/core/ui/theme/Theme.kt) preservam assinaturas legadas e delegam internamente para os primitivos FP Morphic.
