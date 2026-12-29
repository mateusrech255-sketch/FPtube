package br.com.fpagency.fptube.morphic.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import br.com.fpagency.fptube.morphic.context.MorphicContextState
import br.com.fpagency.fptube.morphic.haptics.MorphicHaptics
import br.com.fpagency.fptube.morphic.haptics.rememberMorphicHaptics
import br.com.fpagency.fptube.morphic.motion.MorphicMotionIntensity
import br.com.fpagency.fptube.morphic.motion.MorphicMotionTokens
import br.com.fpagency.fptube.morphic.performance.MorphicAutoTierResolver
import br.com.fpagency.fptube.morphic.performance.MorphicQualityMode
import br.com.fpagency.fptube.morphic.performance.MorphicQualityTier
import br.com.fpagency.fptube.morphic.performance.MorphicTierState
import br.com.fpagency.fptube.morphic.tokens.MorphicColorPalette
import br.com.fpagency.fptube.morphic.tokens.MorphicElevationTokens
import br.com.fpagency.fptube.morphic.tokens.MorphicInteractionTokens
import br.com.fpagency.fptube.morphic.tokens.MorphicPalettes
import br.com.fpagency.fptube.morphic.tokens.MorphicShapeTokens
import br.com.fpagency.fptube.morphic.tokens.MorphicSpacingTokens
import br.com.fpagency.fptube.morphic.tokens.MorphicThemeMode
import br.com.fpagency.fptube.morphic.tokens.MorphicTypographyTokens

private val LocalMorphicColors = staticCompositionLocalOf { MorphicPalettes.Dark }
private val LocalMorphicTypography = staticCompositionLocalOf { MorphicTypographyTokens() }
private val LocalMorphicShapes = staticCompositionLocalOf { MorphicShapeTokens() }
private val LocalMorphicSpacing = staticCompositionLocalOf { MorphicSpacingTokens() }
private val LocalMorphicElevation = staticCompositionLocalOf { MorphicElevationTokens() }
private val LocalMorphicInteraction = staticCompositionLocalOf { MorphicInteractionTokens() }
private val LocalMorphicMotion = staticCompositionLocalOf { MorphicMotionTokens() }
private val LocalMorphicContext = staticCompositionLocalOf { MorphicContextState() }
private val LocalMorphicQuality = staticCompositionLocalOf { MorphicQualityTier.BALANCED }
private val LocalMorphicHaptics = staticCompositionLocalOf<MorphicHaptics?> { null }

/**
 * Primary access point for the FP Morphic Design System.
 */
object MorphicTheme {
    val colors: MorphicColorPalette
        @Composable @ReadOnlyComposable get() = LocalMorphicColors.current

    val typography: MorphicTypographyTokens
        @Composable @ReadOnlyComposable get() = LocalMorphicTypography.current

    val shapes: MorphicShapeTokens
        @Composable @ReadOnlyComposable get() = LocalMorphicShapes.current

    val spacing: MorphicSpacingTokens
        @Composable @ReadOnlyComposable get() = LocalMorphicSpacing.current

    val elevation: MorphicElevationTokens
        @Composable @ReadOnlyComposable get() = LocalMorphicElevation.current

    val interaction: MorphicInteractionTokens
        @Composable @ReadOnlyComposable get() = LocalMorphicInteraction.current

    val motion: MorphicMotionTokens
        @Composable @ReadOnlyComposable get() = LocalMorphicMotion.current

    val context: MorphicContextState
        @Composable @ReadOnlyComposable get() = LocalMorphicContext.current

    val quality: MorphicQualityTier
        @Composable @ReadOnlyComposable get() = LocalMorphicQuality.current

    val haptics: MorphicHaptics?
        @Composable @ReadOnlyComposable get() = LocalMorphicHaptics.current
}

/**
 * Safely unwraps ContextWrappers (dialogs, bottom sheets, locale wrappers) to find the host Activity.
 */
tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun MorphicColorPalette.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        tertiary = statusPreparing,
        onTertiary = Color(0xFF001A26),
        background = canvas,
        onBackground = onCanvas,
        surface = surfaceCore,
        onSurface = onSurface,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = onSurfaceMuted,
        surfaceContainerLowest = canvas,
        surfaceContainerLow = surfaceCarbon,
        surfaceContainer = surfaceCore,
        surfaceContainerHigh = surfaceSatin,
        surfaceContainerHighest = surfaceElevated,
        error = statusError,
        onError = Color.White,
        outline = outlineStrong,
        outlineVariant = outline
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        tertiary = statusPreparing,
        onTertiary = Color.White,
        background = canvas,
        onBackground = onCanvas,
        surface = surfaceCore,
        onSurface = onSurface,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = onSurfaceMuted,
        surfaceContainerLowest = surfaceCore,
        surfaceContainerLow = surfaceSatin,
        surfaceContainer = surfaceTitanium,
        surfaceContainerHigh = surfaceCarbon,
        surfaceContainerHighest = surfaceElevated,
        error = statusError,
        onError = Color.White,
        outline = outlineStrong,
        outlineVariant = outline
    )
}

private fun MorphicTypographyTokens.toMaterialTypography(): Typography = Typography(
    displayLarge = displayLarge,
    headlineMedium = headlineMedium,
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = titleSmall,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    labelLarge = labelLarge,
    labelSmall = labelSmall
)

@Composable
fun MorphicDesignTheme(
    themeMode: MorphicThemeMode = MorphicThemeMode.SYSTEM,
    highContrast: Boolean = false,
    qualityMode: MorphicQualityMode = MorphicQualityMode.AUTO,
    motionIntensity: MorphicMotionIntensity = MorphicMotionIntensity.STANDARD,
    reduceMotionOverride: Boolean = false,
    hapticsEnabled: Boolean = true,
    morphicContext: MorphicContextState = MorphicContextState(),
    configureSystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val palette = remember(themeMode, systemDark, highContrast) {
        MorphicPalettes.resolve(themeMode, systemDark, highContrast)
    }

    val tierResolver = remember { MorphicAutoTierResolver() }
    var previousTierState by remember { mutableStateOf<MorphicTierState?>(null) }
    val resolvedTierState = remember(qualityMode, morphicContext) {
        tierResolver.resolve(
            mode = qualityMode,
            context = morphicContext,
            previousState = previousTierState,
            nowMs = System.currentTimeMillis()
        )
    }
    SideEffect {
        previousTierState = resolvedTierState
    }

    val typographyTokens = remember { MorphicTypographyTokens() }
    val shapeTokens = remember { MorphicShapeTokens() }
    val spacingTokens = remember { MorphicSpacingTokens() }
    val elevationTokens = remember { MorphicElevationTokens() }
    val interactionTokens = remember { MorphicInteractionTokens() }
    val effectiveReduceMotion = reduceMotionOverride || morphicContext.systemReduceMotion
    val motionTokens = remember(motionIntensity, effectiveReduceMotion) {
        MorphicMotionTokens(
            intensity = motionIntensity,
            reduceMotion = effectiveReduceMotion
        )
    }
    val haptics = rememberMorphicHaptics(enabled = hapticsEnabled && morphicContext.hapticsEnabled)

    val view = LocalView.current
    if (configureSystemBars && !view.isInEditMode) {
        SideEffect {
            val window = view.context.findHostActivity()?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
            window.isNavigationBarContrastEnforced = false
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !palette.isDark
            controller.isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    val materialColorScheme = remember(palette) { palette.toMaterialColorScheme() }
    val materialTypography = remember(typographyTokens) { typographyTokens.toMaterialTypography() }

    CompositionLocalProvider(
        LocalMorphicColors provides palette,
        LocalMorphicTypography provides typographyTokens,
        LocalMorphicShapes provides shapeTokens,
        LocalMorphicSpacing provides spacingTokens,
        LocalMorphicElevation provides elevationTokens,
        LocalMorphicInteraction provides interactionTokens,
        LocalMorphicMotion provides motionTokens,
        LocalMorphicContext provides morphicContext,
        LocalMorphicQuality provides resolvedTierState.effectiveTier,
        LocalMorphicHaptics provides haptics
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = materialTypography,
            content = content
        )
    }
}
