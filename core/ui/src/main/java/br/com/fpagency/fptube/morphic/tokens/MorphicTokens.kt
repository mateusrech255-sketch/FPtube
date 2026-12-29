package br.com.fpagency.fptube.morphic.tokens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow

/**
 * FP Morphic Design Tokens — "Beyond Glass. Beyond Static."
 * Adaptive Digital Matter shared across the FP Agency ecosystem.
 *
 * Official FPtube institutional colors are preserved as the chromatic anchor:
 * PrimaryBlue (#007AFF), PrimaryBlueDark (#0056B3), SecondaryCyan (#5AC8FA),
 * BrandSolarStart (#FFC107), BrandFlameEnd (#FF3D00).
 */
enum class MorphicThemeMode(val storageKey: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro"),
    AMOLED("AMOLED");

    companion object {
        fun fromKey(key: String?): MorphicThemeMode = when (key) {
            "Claro", "Light" -> LIGHT
            "Escuro", "Dark" -> DARK
            "AMOLED" -> AMOLED
            else -> SYSTEM
        }
    }
}

object MorphicBrandPalette {
    val PrimaryBlue = Color(0xFF007AFF)
    val PrimaryBlueDark = Color(0xFF0056B3)
    val PrimaryBlueAccessibleLight = Color(0xFF005BC5) // >= 5.7:1 contrast on #FFFFFF / #F4F6FA
    val SecondaryCyan = Color(0xFF5AC8FA)
    val SecondaryCyanDark = Color(0xFF006D9C)
    val BrandSolarStart = Color(0xFFFFC107)
    val BrandFlameEnd = Color(0xFFFF3D00)
    val SuccessGreen = Color(0xFF34C759)
    val SuccessGreenAccessibleLight = Color(0xFF1A7F37)
    val WarningAmber = Color(0xFFFFB300)
    val WarningAmberAccessibleLight = Color(0xFF9A6700)
    val ErrorRed = Color(0xFFFF453A)
    val ErrorRedAccessibleLight = Color(0xFFC62828)
}

@Immutable
data class MorphicColorPalette(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val isHighContrast: Boolean,
    val canvas: Color,
    val surfaceCore: Color,
    val surfaceSatin: Color,
    val surfaceCarbon: Color,
    val surfaceCeramic: Color,
    val surfaceTitanium: Color,
    val surfaceElevated: Color,
    val onCanvas: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val rimSpecular: Color,
    val rimShadow: Color,
    val outline: Color,
    val outlineStrong: Color,
    val statusQueued: Color,
    val statusPreparing: Color,
    val statusDownloading: Color,
    val statusPaused: Color,
    val statusProcessing: Color,
    val statusCompleted: Color,
    val statusCancelled: Color,
    val statusError: Color,
    val ambientDefault: Color
)

object MorphicPalettes {

    val Dark = MorphicColorPalette(
        isDark = true,
        isAmoled = false,
        isHighContrast = false,
        canvas = Color(0xFF08090C),
        surfaceCore = Color(0xFF111318),
        surfaceSatin = Color(0xFF161921),
        surfaceCarbon = Color(0xFF0E1015),
        surfaceCeramic = Color(0xFF1C2029),
        surfaceTitanium = Color(0xFF171B24),
        surfaceElevated = Color(0xFF212630),
        onCanvas = Color(0xFFF2F4F8),
        onSurface = Color(0xFFF2F4F8),
        onSurfaceMuted = Color(0xFFA9B2C3),
        primary = MorphicBrandPalette.PrimaryBlue,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF0E294A),
        onPrimaryContainer = Color(0xFFBBD9FF),
        secondary = MorphicBrandPalette.SecondaryCyan,
        onSecondary = Color(0xFF04141D),
        rimSpecular = Color(0x2EFFFFFF),
        rimShadow = Color(0x55000000),
        outline = Color(0xFF282E3A),
        outlineStrong = Color(0xFF3E4657),
        statusQueued = Color(0xFFB0BACB),
        statusPreparing = Color(0xFF5AC8FA),
        statusDownloading = Color(0xFF3B9CFF),
        statusPaused = Color(0xFFFFC107),
        statusProcessing = Color(0xFF7FD4FF),
        statusCompleted = Color(0xFF34C759),
        statusCancelled = Color(0xFF8E97A8),
        statusError = Color(0xFFFF5247),
        ambientDefault = MorphicBrandPalette.PrimaryBlue
    )

    val Amoled = Dark.copy(
        isAmoled = true,
        canvas = Color(0xFF000000),
        surfaceCore = Color(0xFF07080B),
        surfaceSatin = Color(0xFF0B0D12),
        surfaceCarbon = Color(0xFF050608),
        surfaceCeramic = Color(0xFF10131B),
        surfaceTitanium = Color(0xFF0C0F16),
        surfaceElevated = Color(0xFF151923),
        rimSpecular = Color(0x36FFFFFF),
        outline = Color(0xFF222833),
        outlineStrong = Color(0xFF384252)
    )

    val Light = MorphicColorPalette(
        isDark = false,
        isAmoled = false,
        isHighContrast = false,
        canvas = Color(0xFFF4F6FA),
        surfaceCore = Color(0xFFFFFFFF),
        surfaceSatin = Color(0xFFF8FAFD),
        surfaceCarbon = Color(0xFFE8EDF5),
        surfaceCeramic = Color(0xFFFFFFFF),
        surfaceTitanium = Color(0xFFEDF1F7),
        surfaceElevated = Color(0xFFE3E9F2),
        onCanvas = Color(0xFF0D1117),
        onSurface = Color(0xFF11161F),
        onSurfaceMuted = Color(0xFF475263),
        primary = MorphicBrandPalette.PrimaryBlueAccessibleLight,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD8E8FF),
        onPrimaryContainer = Color(0xFF002F6C),
        secondary = MorphicBrandPalette.SecondaryCyanDark,
        onSecondary = Color(0xFFFFFFFF),
        rimSpecular = Color(0xCCFFFFFF),
        rimShadow = Color(0x1E0D1B2A),
        outline = Color(0xFFCDD6E3),
        outlineStrong = Color(0xFF94A3B8),
        statusQueued = Color(0xFF475569),
        statusPreparing = Color(0xFF026AA2),
        statusDownloading = Color(0xFF005BC5),
        statusPaused = Color(0xFF9A6700),
        statusProcessing = Color(0xFF006D9C),
        statusCompleted = Color(0xFF1A7F37),
        statusCancelled = Color(0xFF525F73),
        statusError = Color(0xFFC62828),
        ambientDefault = MorphicBrandPalette.PrimaryBlueAccessibleLight
    )

    val HighContrastDark = Dark.copy(
        isHighContrast = true,
        canvas = Color(0xFF000000),
        surfaceCore = Color(0xFF0A0C10),
        surfaceSatin = Color(0xFF101319),
        surfaceCarbon = Color(0xFF060709),
        surfaceCeramic = Color(0xFF151922),
        surfaceTitanium = Color(0xFF12161E),
        surfaceElevated = Color(0xFF1B202B),
        onCanvas = Color(0xFFFFFFFF),
        onSurface = Color(0xFFFFFFFF),
        onSurfaceMuted = Color(0xFFD8E0EC),
        primary = Color(0xFF66B2FF),
        onPrimary = Color(0xFF001A38),
        primaryContainer = Color(0xFF113966),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFF8BE0FF),
        onSecondary = Color(0xFF001924),
        rimSpecular = Color(0x88FFFFFF),
        outline = Color(0xFF6B7890),
        outlineStrong = Color(0xFFA7B4C9)
    )

    val HighContrastLight = Light.copy(
        isHighContrast = true,
        canvas = Color(0xFFFFFFFF),
        surfaceCore = Color(0xFFF7F9FC),
        surfaceSatin = Color(0xFFF1F4F9),
        surfaceCarbon = Color(0xFFE4E9F2),
        surfaceCeramic = Color(0xFFFFFFFF),
        surfaceTitanium = Color(0xFFEAEFF6),
        surfaceElevated = Color(0xFFDCE3EE),
        onCanvas = Color(0xFF000000),
        onSurface = Color(0xFF000000),
        onSurfaceMuted = Color(0xFF1E2633),
        primary = Color(0xFF003E8A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC5DCFA),
        onPrimaryContainer = Color(0xFF001C42),
        secondary = Color(0xFF004B6E),
        onSecondary = Color(0xFFFFFFFF),
        rimSpecular = Color(0xFFFFFFFF),
        outline = Color(0xFF475569),
        outlineStrong = Color(0xFF1E293B)
    )

    fun resolve(mode: MorphicThemeMode, systemDark: Boolean, highContrast: Boolean): MorphicColorPalette {
        val isDark = when (mode) {
            MorphicThemeMode.LIGHT -> false
            MorphicThemeMode.DARK, MorphicThemeMode.AMOLED -> true
            MorphicThemeMode.SYSTEM -> systemDark
        }
        return when {
            isDark && highContrast -> HighContrastDark
            !isDark && highContrast -> HighContrastLight
            mode == MorphicThemeMode.AMOLED -> Amoled
            isDark -> Dark
            else -> Light
        }
    }

    /**
     * WCAG 2.2 relative luminance contrast ratio helper for automated accessibility verification.
     */
    fun calculateContrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}

@Immutable
data class MorphicTypographyTokens(
    val displayLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    val headlineMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    val titleLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    val titleSmall: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.05.sp
    ),
    val bodyLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.15.sp
    ),
    val labelLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    val labelSmall: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.35.sp
    ),
    /**
     * Tabular numerals (`tnum`) prevent horizontal jitter on high-frequency metrics
     * (download speed, bytes transferred, ETA, and player timeline clock).
     */
    val monoMetric: TextStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
)

@Immutable
data class MorphicShapeTokens(
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 22.dp,
    val xl: Dp = 28.dp,
    val pill: Dp = 999.dp
) {
    val xsShape = RoundedCornerShape(xs)
    val smShape = RoundedCornerShape(sm)
    val mdShape = RoundedCornerShape(md)
    val lgShape = RoundedCornerShape(lg)
    val xlShape = RoundedCornerShape(xl)
    val pillShape = RoundedCornerShape(pill)

    /** Adaptive geometry corner morphing based on state (e.g., idle vs selected/active). */
    fun adaptiveCorner(base: Dp, active: Boolean, boost: Dp = 4.dp): RoundedCornerShape =
        RoundedCornerShape(if (active) base + boost else base)
}

@Immutable
data class MorphicSpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp
)

@Immutable
data class MorphicElevationTokens(
    val flat: Dp = 0.dp,
    val low: Dp = 2.dp,
    val medium: Dp = 6.dp,
    val high: Dp = 12.dp
)

@Immutable
data class MorphicInteractionTokens(
    val minTouchTarget: Dp = 48.dp,
    val pressScale: Float = 0.975f,
    val softPressScale: Float = 0.985f,
    val disabledAlpha: Float = 0.42f
)

@Immutable
data class MorphicAccessibilityTokens(
    val minContrastAaNormal: Double = 4.5,
    val minContrastHigh: Double = 7.0,
    val minFontScaleCheck: Float = 1.3f
)

@Immutable
data class MorphicPerformanceTokens(
    val frameBudget60HzMs: Float = 16.67f,
    val frameBudget90HzMs: Float = 11.11f,
    val frameBudget120HzMs: Float = 8.33f,
    val frameBudget144HzMs: Float = 6.94f,
    val frameBudget165HzMs: Float = 6.06f,
    val hysteresisUpgradeMs: Long = 15_000L
)
