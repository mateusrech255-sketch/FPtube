# Guia de Integração — FP Morphic (Ecossistema FP Agency)

Este guia orienta a adoção do núcleo FP Morphic (ex.: no **FPedit**) reutilizando o pacote `br.com.fpagency.fptube.morphic` (que poderá futuramente ser extraído para um módulo `:design-system:morphic` publicado em Maven local ou Composite Build).

## 1. Envolver a Raiz da UI

```kotlin
val envContext = rememberSystemEnvironmentContext(
    currentRoute = currentRoute,
    activeDownloadsCount = activeCount,
    isPlaybackActive = isPlaying,
    ambientEnabled = ambientEnabled,
    hapticsEnabled = hapticsEnabled
)

MorphicDesignTheme(
    themeMode = MorphicThemeMode.fromKey(themeKey),
    highContrast = highContrast,
    qualityMode = MorphicQualityMode.fromKey(qualityKey),
    motionIntensity = MorphicMotionIntensity.fromKey(motionKey),
    reduceMotionOverride = reduceMotion,
    hapticsEnabled = hapticsEnabled,
    morphicContext = envContext
) {
    // Conteúdo da aplicação
}
```

## 2. Aplicar Matéria Digital e Toque Nativo (`Modifier.Node`)

```kotlin
MorphicSurface(
    material = MorphicMaterialType.SATIN,
    shape = MorphicTheme.shapes.lgShape,
    isActiveState = isActive
) {
    // Conteúdo
}

MorphicButton(
    text = "Exportar Projeto",
    style = MorphicButtonStyle.PRIMARY,
    onClick = onExport
)
```

## 3. Barra de Navegação e Progresso em Fase de Draw

- Use `MorphicBar` em telas `COMPACT` (`< 600.dp`) e `MorphicNavigationRail` em telas `MEDIUM`/`EXPANDED`.
- Em barras de progresso ou timelines de alta frequência (ex.: renderização de vídeo no FPedit), sempre passe **lambda** (`progressProvider = { progressState.value }`) para `MorphicProgress` evitando recompor a tela inteira.

## 4. Ícones Vetoriais Econômicos

No FPtube, `material-icons-extended` aponta para `material-icons-core` para manter o APK Release em ~6 MiB. Ícones adicionais são declarados manualmente em `FPTubeFilledIcons.kt` e `FPTubeOutlinedIcons.kt`.
