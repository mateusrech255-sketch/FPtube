package br.com.fpagency.fptube.morphic.performance

import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import br.com.fpagency.fptube.morphic.context.MorphicContextState

/**
 * Five visual quality modes of FP Morphic Adaptive Performance Engine.
 */
enum class MorphicQualityMode(val storageKey: String) {
    AUTO("Auto"),
    ESSENTIAL("Essential"),
    BALANCED("Balanced"),
    ADVANCED("Advanced"),
    ULTRA("Ultra");

    companion object {
        fun fromKey(key: String?): MorphicQualityMode = when (key) {
            "Essential" -> ESSENTIAL
            "Balanced" -> BALANCED
            "Advanced" -> ADVANCED
            "Ultra" -> ULTRA
            else -> AUTO
        }
    }
}

enum class MorphicQualityTier(val level: Int) {
    ESSENTIAL(0),
    BALANCED(1),
    ADVANCED(2),
    ULTRA(3);

    val supportsDirectionalSheen: Boolean get() = level >= BALANCED.level
    val supportsShaders: Boolean get() = level >= ADVANCED.level
    val supportsRichShadows: Boolean get() = level >= ADVANCED.level
    val supportsAmbientLighting: Boolean get() = level >= BALANCED.level
}

@Immutable
data class MorphicTierState(
    val effectiveTier: MorphicQualityTier,
    val lastTransitionTimeMs: Long = 0L
)

/**
 * Deterministic, pure Kotlin tier resolver with asymmetric hysteresis:
 * - Downgrades are immediate to protect downloads, playback, battery, and thermals.
 * - Upgrades require a stabilization window (default 15s) to prevent visual oscillation.
 */
class MorphicAutoTierResolver(
    private val upgradeHysteresisMs: Long = 15_000L,
    private val sdkIntProvider: () -> Int = { Build.VERSION.SDK_INT }
) {
    fun computeRawTargetTier(context: MorphicContextState): MorphicQualityTier {
        if (context.isPowerSaveMode ||
            context.isLowRamDevice ||
            context.thermalLevel >= PowerManager.THERMAL_STATUS_SEVERE
        ) {
            return MorphicQualityTier.ESSENTIAL
        }

        if (context.thermalLevel >= PowerManager.THERMAL_STATUS_MODERATE ||
            context.activeDownloadsCount >= 5
        ) {
            return MorphicQualityTier.BALANCED
        }

        if (context.activeDownloadsCount in 2..4 || context.isVideoFullscreen) {
            return MorphicQualityTier.ADVANCED
        }

        return if (sdkIntProvider() >= Build.VERSION_CODES.TIRAMISU) {
            MorphicQualityTier.ULTRA
        } else {
            MorphicQualityTier.BALANCED
        }
    }

    fun resolve(
        mode: MorphicQualityMode,
        context: MorphicContextState,
        previousState: MorphicTierState?,
        nowMs: Long
    ): MorphicTierState {
        if (mode != MorphicQualityMode.AUTO) {
            val forced = when (mode) {
                MorphicQualityMode.ESSENTIAL -> MorphicQualityTier.ESSENTIAL
                MorphicQualityMode.BALANCED -> MorphicQualityTier.BALANCED
                MorphicQualityMode.ADVANCED -> if (sdkIntProvider() >= Build.VERSION_CODES.TIRAMISU) {
                    MorphicQualityTier.ADVANCED
                } else {
                    MorphicQualityTier.BALANCED
                }
                MorphicQualityMode.ULTRA -> if (sdkIntProvider() >= Build.VERSION_CODES.TIRAMISU) {
                    MorphicQualityTier.ULTRA
                } else {
                    MorphicQualityTier.BALANCED
                }
                MorphicQualityMode.AUTO -> MorphicQualityTier.BALANCED
            }
            return MorphicTierState(effectiveTier = forced, lastTransitionTimeMs = nowMs)
        }

        val target = computeRawTargetTier(context)
        if (previousState == null) {
            return MorphicTierState(effectiveTier = target, lastTransitionTimeMs = nowMs)
        }

        // Immediate downgrade for safety and responsiveness.
        if (target.level < previousState.effectiveTier.level) {
            return MorphicTierState(effectiveTier = target, lastTransitionTimeMs = nowMs)
        }

        // Same tier: preserve timestamp.
        if (target.level == previousState.effectiveTier.level) {
            return previousState
        }

        // Upgrade requires full stabilization window.
        val elapsed = nowMs - previousState.lastTransitionTimeMs
        return if (elapsed >= upgradeHysteresisMs) {
            MorphicTierState(effectiveTier = target, lastTransitionTimeMs = nowMs)
        } else {
            previousState
        }
    }
}
