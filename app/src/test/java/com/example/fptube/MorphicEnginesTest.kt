package br.com.fpagency.fptube

import android.os.PowerManager
import br.com.fpagency.fptube.morphic.context.MorphicContextState
import br.com.fpagency.fptube.morphic.context.MorphicWindowSizeClass
import br.com.fpagency.fptube.morphic.motion.MorphicMotionIntensity
import br.com.fpagency.fptube.morphic.motion.MorphicMotionTokens
import br.com.fpagency.fptube.morphic.performance.MorphicAutoTierResolver
import br.com.fpagency.fptube.morphic.performance.MorphicQualityMode
import br.com.fpagency.fptube.morphic.performance.MorphicQualityTier
import br.com.fpagency.fptube.morphic.tokens.MorphicPalettes
import br.com.fpagency.fptube.morphic.tokens.MorphicThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorphicEnginesTest {

    @Test
    fun testWcagContrastRatiosForAllPalettes() {
        val standardPalettes = listOf(MorphicPalettes.Dark, MorphicPalettes.Amoled, MorphicPalettes.Light)
        standardPalettes.forEach { palette ->
            assertTrue(
                "onCanvas/canvas contrast failed for isDark=${palette.isDark}, isAmoled=${palette.isAmoled}",
                MorphicPalettes.calculateContrastRatio(palette.onCanvas, palette.canvas) >= 4.5
            )
            assertTrue(
                "onSurface/surfaceCore contrast failed for isDark=${palette.isDark}, isAmoled=${palette.isAmoled}",
                MorphicPalettes.calculateContrastRatio(palette.onSurface, palette.surfaceCore) >= 4.5
            )
            assertTrue(
                "onSurfaceMuted/surfaceCore contrast failed for isDark=${palette.isDark}, isAmoled=${palette.isAmoled}",
                MorphicPalettes.calculateContrastRatio(palette.onSurfaceMuted, palette.surfaceCore) >= 4.5
            )
        }

        val highContrastPalettes = listOf(MorphicPalettes.HighContrastDark, MorphicPalettes.HighContrastLight)
        highContrastPalettes.forEach { palette ->
            assertTrue(
                "High contrast onCanvas/canvas must meet >= 7.0",
                MorphicPalettes.calculateContrastRatio(palette.onCanvas, palette.canvas) >= 7.0
            )
            assertTrue(
                "High contrast onSurface/surfaceCore must meet >= 7.0",
                MorphicPalettes.calculateContrastRatio(palette.onSurface, palette.surfaceCore) >= 7.0
            )
            assertTrue(
                "High contrast onPrimary/primary must meet >= 7.0",
                MorphicPalettes.calculateContrastRatio(palette.onPrimary, palette.primary) >= 7.0
            )
        }
    }

    @Test
    fun testAutoTierImmediateDowngradeAndHysteresisUpgrade() {
        val resolver = MorphicAutoTierResolver(upgradeHysteresisMs = 15_000L, sdkIntProvider = { 35 })

        val idle = MorphicContextState()
        val initial = resolver.resolve(MorphicQualityMode.AUTO, idle, previousState = null, nowMs = 1_000L)
        assertEquals(MorphicQualityTier.ULTRA, initial.effectiveTier)

        // Immediate downgrade on power save mode
        val powerSave = idle.copy(isPowerSaveMode = true)
        val downgraded = resolver.resolve(MorphicQualityMode.AUTO, powerSave, previousState = initial, nowMs = 2_000L)
        assertEquals(MorphicQualityTier.ESSENTIAL, downgraded.effectiveTier)

        // Upgrade blocked before 15s hysteresis window elapses
        val tooSoon = resolver.resolve(MorphicQualityMode.AUTO, idle, previousState = downgraded, nowMs = 10_000L)
        assertEquals(MorphicQualityTier.ESSENTIAL, tooSoon.effectiveTier)

        // Upgrade permitted after 15s stabilization
        val stabilized = resolver.resolve(MorphicQualityMode.AUTO, idle, previousState = downgraded, nowMs = 18_000L)
        assertEquals(MorphicQualityTier.ULTRA, stabilized.effectiveTier)

        // Thermal severe forces ESSENTIAL immediately
        val thermalSevere = idle.copy(thermalLevel = PowerManager.THERMAL_STATUS_SEVERE)
        assertEquals(
            MorphicQualityTier.ESSENTIAL,
            resolver.resolve(MorphicQualityMode.AUTO, thermalSevere, stabilized, nowMs = 19_000L).effectiveTier
        )

        // 5+ concurrent downloads caps at BALANCED
        val heavyDownloads = idle.copy(activeDownloadsCount = 5)
        assertEquals(
            MorphicQualityTier.BALANCED,
            resolver.resolve(MorphicQualityMode.AUTO, heavyDownloads, stabilized, nowMs = 20_000L).effectiveTier
        )
    }

    @Test
    fun testAutoTierRespectsApi30FallbackWithoutAgsl() {
        val resolverApi30 = MorphicAutoTierResolver(sdkIntProvider = { 30 })
        val resolved = resolverApi30.resolve(MorphicQualityMode.AUTO, MorphicContextState(), null, 0L)
        assertEquals(MorphicQualityTier.BALANCED, resolved.effectiveTier)

        val forcedUltra = resolverApi30.resolve(MorphicQualityMode.ULTRA, MorphicContextState(), null, 0L)
        assertEquals(MorphicQualityTier.BALANCED, forcedUltra.effectiveTier)
    }

    @Test
    fun testMotionTokensRespectReduceMotion() {
        val standard = MorphicMotionTokens(intensity = MorphicMotionIntensity.STANDARD, reduceMotion = false)
        assertTrue(standard.microDurationMs in 80..150)
        assertTrue(standard.commonDurationMs in 150..250)
        assertTrue(standard.structuralDurationMs in 250..400)

        val reduced = MorphicMotionTokens(intensity = MorphicMotionIntensity.STANDARD, reduceMotion = true)
        assertTrue(reduced.effectiveReduceMotion)
        assertTrue(reduced.microDurationMs <= 80)
        assertTrue(reduced.structuralDurationMs <= 100)
    }

    @Test
    fun testThemeModeAndWindowSizeClassMapping() {
        assertEquals(MorphicThemeMode.AMOLED, MorphicThemeMode.fromKey("AMOLED"))
        assertEquals(MorphicThemeMode.LIGHT, MorphicThemeMode.fromKey("Claro"))
        assertEquals(MorphicWindowSizeClass.COMPACT, MorphicWindowSizeClass.fromWidthDp(412))
        assertEquals(MorphicWindowSizeClass.MEDIUM, MorphicWindowSizeClass.fromWidthDp(700))
        assertEquals(MorphicWindowSizeClass.EXPANDED, MorphicWindowSizeClass.fromWidthDp(1024))
    }
}
