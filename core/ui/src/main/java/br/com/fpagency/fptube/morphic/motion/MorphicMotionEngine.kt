package br.com.fpagency.fptube.morphic.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

enum class MorphicMotionIntensity(val storageKey: String) {
    STANDARD("Padrão"),
    GENTLE("Suave"),
    REDUCED("Reduzida");

    companion object {
        fun fromKey(key: String?): MorphicMotionIntensity = when (key) {
            "Suave", "Gentle" -> GENTLE
            "Reduzida", "Reduced" -> REDUCED
            else -> STANDARD
        }
    }
}

/**
 * Centralized physical motion tokens and specs for FP Morphic.
 * Reference durations:
 * - Microinteractions: 80–150 ms
 * - Common transitions: 150–250 ms
 * - Structural transformations: 250–400 ms
 */
@Immutable
data class MorphicMotionTokens(
    val intensity: MorphicMotionIntensity = MorphicMotionIntensity.STANDARD,
    val reduceMotion: Boolean = false
) {
    val effectiveReduceMotion: Boolean
        get() = reduceMotion || intensity == MorphicMotionIntensity.REDUCED

    val microDurationMs: Int
        get() = when {
            effectiveReduceMotion -> 60
            intensity == MorphicMotionIntensity.GENTLE -> 140
            else -> 110
        }

    val commonDurationMs: Int
        get() = when {
            effectiveReduceMotion -> 80
            intensity == MorphicMotionIntensity.GENTLE -> 240
            else -> 200
        }

    val structuralDurationMs: Int
        get() = when {
            effectiveReduceMotion -> 100
            intensity == MorphicMotionIntensity.GENTLE -> 360
            else -> 310
        }

    val morphEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val crispEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> microSpec(): FiniteAnimationSpec<T> = if (effectiveReduceMotion) {
        tween(durationMillis = microDurationMs, easing = LinearEasing)
    } else {
        tween(durationMillis = microDurationMs, easing = crispEasing)
    }

    fun <T> commonSpec(): FiniteAnimationSpec<T> = if (effectiveReduceMotion) {
        tween(durationMillis = commonDurationMs, easing = LinearEasing)
    } else {
        tween(durationMillis = commonDurationMs, easing = morphEasing)
    }

    fun <T> structuralSpec(): FiniteAnimationSpec<T> = if (effectiveReduceMotion) {
        tween(durationMillis = structuralDurationMs, easing = LinearEasing)
    } else {
        tween(durationMillis = structuralDurationMs, easing = morphEasing)
    }

    fun <T> microSpring(): FiniteAnimationSpec<T> = if (effectiveReduceMotion) {
        tween(durationMillis = microDurationMs, easing = LinearEasing)
    } else if (intensity == MorphicMotionIntensity.GENTLE) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f)
    } else {
        spring(dampingRatio = 0.78f, stiffness = 700f)
    }

    fun <T> physicalSpring(): FiniteAnimationSpec<T> = if (effectiveReduceMotion) {
        tween(durationMillis = commonDurationMs, easing = LinearEasing)
    } else if (intensity == MorphicMotionIntensity.GENTLE) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 340f)
    } else {
        spring(dampingRatio = 0.80f, stiffness = 380f)
    }

    fun <T> structuralSpring(): FiniteAnimationSpec<T> = if (effectiveReduceMotion) {
        tween(durationMillis = structuralDurationMs, easing = LinearEasing)
    } else if (intensity == MorphicMotionIntensity.GENTLE) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 240f)
    } else {
        spring(dampingRatio = 0.86f, stiffness = 280f)
    }
}
