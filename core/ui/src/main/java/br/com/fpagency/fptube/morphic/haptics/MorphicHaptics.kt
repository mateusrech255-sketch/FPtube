package br.com.fpagency.fptube.morphic.haptics

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

enum class MorphicHapticKind {
    TICK,
    TAP,
    CONFIRM,
    LONG_PRESS,
    REJECT
}

/**
 * Permission-free native haptic feedback controller using Android View feedback constants.
 * Respects user preference in Settings -> Accessibility -> Haptic feedback.
 */
@Immutable
class MorphicHaptics(
    private val view: View,
    private val enabled: Boolean
) {
    fun perform(kind: MorphicHapticKind) {
        if (!enabled) return
        val constant = when (kind) {
            MorphicHapticKind.TICK -> HapticFeedbackConstants.CLOCK_TICK
            MorphicHapticKind.TAP -> HapticFeedbackConstants.KEYBOARD_TAP
            MorphicHapticKind.CONFIRM -> HapticFeedbackConstants.CONFIRM
            MorphicHapticKind.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            MorphicHapticKind.REJECT -> HapticFeedbackConstants.REJECT
        }
        runCatching { view.performHapticFeedback(constant) }
    }
}

@Composable
fun rememberMorphicHaptics(enabled: Boolean): MorphicHaptics {
    val view = LocalView.current
    return remember(view, enabled) { MorphicHaptics(view, enabled) }
}
