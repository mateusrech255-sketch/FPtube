package br.com.fpagency.fptube.morphic.materials

import android.graphics.Shader
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.morphic.performance.MorphicQualityTier
import br.com.fpagency.fptube.morphic.rendering.MorphicShaders
import br.com.fpagency.fptube.morphic.tokens.MorphicColorPalette

/**
 * Eight digital matter finishes of the FP Morphic Material Engine.
 */
enum class MorphicMaterialType {
    CORE,
    SATIN,
    CARBON,
    CERAMIC,
    TITANIUM,
    AURORA,
    MATTE,
    ADAPTIVE
}

@Immutable
data class MorphicMaterialSpec(
    val baseColor: Color,
    val endColor: Color,
    val specularRimColor: Color,
    val shadowRimColor: Color,
    val microGrainIntensity: Float,
    val directionalSheen: Float,
    val borderWidth: Dp,
    val shadowElevation: Dp
)

object MorphicMaterialResolver {
    fun resolve(
        type: MorphicMaterialType,
        palette: MorphicColorPalette,
        accentColor: Color? = null,
        isSelected: Boolean = false,
        isActiveState: Boolean = false
    ): MorphicMaterialSpec {
        val effectiveAccent = accentColor ?: palette.primary
        val effectiveType = if (type == MorphicMaterialType.ADAPTIVE) {
            when {
                isSelected -> MorphicMaterialType.AURORA
                isActiveState -> MorphicMaterialType.SATIN
                else -> MorphicMaterialType.CORE
            }
        } else type

        val isDark = palette.isDark
        val highContrastBoost = if (palette.isHighContrast) 1.6f else 1.0f

        return when (effectiveType) {
            MorphicMaterialType.CORE -> MorphicMaterialSpec(
                baseColor = palette.surfaceCore,
                endColor = if (isDark) palette.surfaceCarbon else palette.surfaceSatin,
                specularRimColor = palette.rimSpecular,
                shadowRimColor = palette.outline,
                microGrainIntensity = if (isDark) 0.012f else 0.008f,
                directionalSheen = if (isDark) 0.06f else 0.12f,
                borderWidth = if (palette.isHighContrast) 1.5.dp else 0.85.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp
            )
            MorphicMaterialType.SATIN -> MorphicMaterialSpec(
                baseColor = palette.surfaceSatin,
                endColor = palette.surfaceElevated.copy(alpha = if (isDark) 0.92f else 0.6f),
                specularRimColor = palette.rimSpecular.copy(alpha = (palette.rimSpecular.alpha * 1.15f).coerceAtMost(1f)),
                shadowRimColor = palette.outlineStrong.copy(alpha = 0.45f),
                microGrainIntensity = if (isDark) 0.014f else 0.009f,
                directionalSheen = if (isDark) 0.11f else 0.18f,
                borderWidth = if (palette.isHighContrast) 1.5.dp else 1.dp,
                shadowElevation = if (isDark) 2.dp else 2.dp
            )
            MorphicMaterialType.CARBON -> MorphicMaterialSpec(
                baseColor = palette.surfaceCarbon,
                endColor = if (isDark) Color(0xFF0A0C10) else Color(0xFFDCE3EE),
                specularRimColor = palette.rimSpecular.copy(alpha = palette.rimSpecular.alpha * 0.75f),
                shadowRimColor = palette.outline,
                microGrainIntensity = if (isDark) 0.022f else 0.014f,
                directionalSheen = if (isDark) 0.05f else 0.08f,
                borderWidth = if (palette.isHighContrast) 1.5.dp else 0.9.dp,
                shadowElevation = 0.dp
            )
            MorphicMaterialType.CERAMIC -> MorphicMaterialSpec(
                baseColor = palette.surfaceCeramic,
                endColor = palette.surfaceSatin,
                specularRimColor = palette.rimSpecular,
                shadowRimColor = palette.outline.copy(alpha = 0.8f),
                microGrainIntensity = 0.007f,
                directionalSheen = if (isDark) 0.08f else 0.22f,
                borderWidth = if (palette.isHighContrast) 1.5.dp else 1.dp,
                shadowElevation = if (isDark) 3.dp else 4.dp
            )
            MorphicMaterialType.TITANIUM -> MorphicMaterialSpec(
                baseColor = palette.surfaceTitanium,
                endColor = if (isDark) Color(0xFF0F131B) else Color(0xFFE0E6F0),
                specularRimColor = palette.rimSpecular.copy(alpha = (palette.rimSpecular.alpha * 1.2f * highContrastBoost).coerceAtMost(1f)),
                shadowRimColor = palette.outlineStrong.copy(alpha = 0.65f),
                microGrainIntensity = if (isDark) 0.018f else 0.012f,
                directionalSheen = if (isDark) 0.14f else 0.2f,
                borderWidth = if (palette.isHighContrast) 1.75.dp else 1.dp,
                shadowElevation = if (isDark) 6.dp else 5.dp
            )
            MorphicMaterialType.AURORA -> {
                val tintAlpha = if (isDark) 0.18f else 0.11f
                MorphicMaterialSpec(
                    baseColor = blendColors(palette.surfaceElevated, effectiveAccent, tintAlpha),
                    endColor = blendColors(palette.surfaceCore, effectiveAccent, tintAlpha * 0.45f),
                    specularRimColor = effectiveAccent.copy(alpha = if (palette.isHighContrast) 0.9f else 0.55f),
                    shadowRimColor = effectiveAccent.copy(alpha = 0.22f),
                    microGrainIntensity = 0.010f,
                    directionalSheen = 0.16f,
                    borderWidth = if (palette.isHighContrast) 1.8.dp else 1.15.dp,
                    shadowElevation = if (isDark) 2.dp else 3.dp
                )
            }
            MorphicMaterialType.MATTE -> MorphicMaterialSpec(
                baseColor = palette.surfaceCore,
                endColor = palette.surfaceCore,
                specularRimColor = palette.outline,
                shadowRimColor = palette.outline,
                microGrainIntensity = 0f,
                directionalSheen = 0f,
                borderWidth = if (palette.isHighContrast) 1.5.dp else 0.75.dp,
                shadowElevation = 0.dp
            )
            MorphicMaterialType.ADAPTIVE -> resolve(MorphicMaterialType.CORE, palette)
        }
    }

    private fun blendColors(base: Color, tint: Color, ratio: Float): Color {
        val inv = 1f - ratio
        return Color(
            red = base.red * inv + tint.red * ratio,
            green = base.green * inv + tint.green * ratio,
            blue = base.blue * inv + tint.blue * ratio,
            alpha = 1f
        )
    }
}

/**
 * Applies FP Morphic digital matter rendering with tier-aware fallback:
 * - ESSENTIAL: solid fill + crisp border (zero shaders, zero shadows).
 * - BALANCED: cached directional linear gradient + dual-tone specular bevel border.
 * - ADVANCED / ULTRA (API 33+): cached static AGSL RuntimeShader with mineral grain + anisotropic sheen.
 *
 * Notice: no continuous frame loop is scheduled; static surfaces render once and stay cached.
 */
fun Modifier.morphicMaterial(
    type: MorphicMaterialType,
    shape: Shape,
    palette: MorphicColorPalette,
    qualityTier: MorphicQualityTier,
    accentColor: Color? = null,
    isSelected: Boolean = false,
    isActiveState: Boolean = false,
    borderOverrideColor: Color? = null
): Modifier {
    val spec = MorphicMaterialResolver.resolve(
        type = type,
        palette = palette,
        accentColor = accentColor,
        isSelected = isSelected,
        isActiveState = isActiveState
    )
    val effectiveElevation = if (qualityTier.supportsRichShadows) spec.shadowElevation else 0.dp

    return this
        .graphicsLayer {
            this.shape = shape
            this.clip = true
            this.shadowElevation = effectiveElevation.toPx()
        }
        .drawWithCache {
            val strokePx = spec.borderWidth.toPx()
            val outline = shape.createOutline(size, layoutDirection, this)
            val useAgsl = qualityTier.supportsShaders &&
                spec.microGrainIntensity > 0f &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                MorphicShaders.isAgslSupported()

            val agslBrush: ShaderBrush? = if (useAgsl) {
                runCatching {
                    val shader = MorphicShaders.createDigitalMatterShader()
                    shader.setFloatUniform("uSize", size.width, size.height)
                    shader.setColorUniform("uBaseColor", spec.baseColor.toArgbInt())
                    shader.setColorUniform("uEndColor", spec.endColor.toArgbInt())
                    shader.setFloatUniform(
                        "uRimColor",
                        spec.specularRimColor.red,
                        spec.specularRimColor.green,
                        spec.specularRimColor.blue,
                        spec.specularRimColor.alpha
                    )
                    shader.setFloatUniform("uGrain", spec.microGrainIntensity)
                    shader.setFloatUniform("uSheen", spec.directionalSheen)
                    ShaderBrush(shader as Shader)
                }.getOrNull()
            } else {
                null
            }

            val fillBrush: Brush? = if (agslBrush == null && qualityTier.supportsDirectionalSheen && spec.baseColor != spec.endColor) {
                Brush.linearGradient(
                    colors = listOf(spec.baseColor, spec.endColor),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.85f, size.height)
                )
            } else {
                agslBrush
            }

            val rimBrush: Brush = if (borderOverrideColor != null) {
                Brush.linearGradient(listOf(borderOverrideColor, borderOverrideColor))
            } else if (qualityTier.supportsDirectionalSheen) {
                Brush.linearGradient(
                    colors = listOf(spec.specularRimColor, spec.shadowRimColor),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            } else {
                Brush.linearGradient(listOf(palette.outline, palette.outline))
            }

            val cachedPath = when (outline) {
                is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
                is Outline.Generic -> outline.path
                is Outline.Rectangle -> null
            }

            onDrawBehind {
                if (fillBrush != null) {
                    drawRect(brush = fillBrush, size = size)
                } else {
                    drawRect(color = spec.baseColor, size = size)
                }
                if (strokePx > 0f) {
                    val stroke = Stroke(width = strokePx)
                    when {
                        cachedPath != null -> drawPath(path = cachedPath, brush = rimBrush, style = stroke)
                        outline is Outline.Rectangle -> drawRect(
                            brush = rimBrush,
                            topLeft = Offset(strokePx / 2f, strokePx / 2f),
                            size = Size(
                                (size.width - strokePx).coerceAtLeast(0f),
                                (size.height - strokePx).coerceAtLeast(0f)
                            ),
                            style = stroke
                        )
                    }
                }
            }
        }
}

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f + 0.5f).toInt() and 0xFF
    val r = (red * 255f + 0.5f).toInt() and 0xFF
    val g = (green * 255f + 0.5f).toInt() and 0xFF
    val b = (blue * 255f + 0.5f).toInt() and 0xFF
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}
