package br.com.fpagency.fptube.core.ui.theme

import androidx.compose.runtime.Composable
import br.com.fpagency.fptube.morphic.context.MorphicContextState
import br.com.fpagency.fptube.morphic.motion.MorphicMotionIntensity
import br.com.fpagency.fptube.morphic.performance.MorphicQualityMode
import br.com.fpagency.fptube.morphic.theme.MorphicDesignTheme
import br.com.fpagency.fptube.morphic.tokens.MorphicThemeMode

@Composable
fun FPtubeTheme(
    themeMode: String = "Sistema",
    dynamicColor: Boolean = false,
    highContrast: Boolean = false,
    qualityTierPreference: String = "Auto",
    motionIntensity: String = "Padrão",
    reduceMotionOverride: Boolean = false,
    hapticsEnabled: Boolean = true,
    morphicContext: MorphicContextState = MorphicContextState(),
    configureSystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    MorphicDesignTheme(
        themeMode = MorphicThemeMode.fromKey(themeMode),
        highContrast = highContrast,
        qualityMode = MorphicQualityMode.fromKey(qualityTierPreference),
        motionIntensity = MorphicMotionIntensity.fromKey(motionIntensity),
        reduceMotionOverride = reduceMotionOverride,
        hapticsEnabled = hapticsEnabled,
        morphicContext = morphicContext,
        configureSystemBars = configureSystemBars,
        content = content
    )
}
