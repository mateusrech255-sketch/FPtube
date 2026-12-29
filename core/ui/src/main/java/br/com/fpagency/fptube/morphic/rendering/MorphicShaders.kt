package br.com.fpagency.fptube.morphic.rendering

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Static AGSL surface shader for FP Morphic digital matter (API 33+).
 *
 * Performance-first principles:
 * - Zero continuous time loops on static surfaces.
 * - Compiled once lazily and reused across frames; only size/color uniforms change on resize/state.
 * - Subtle directional sheen and mineral grain without blur or neon excess.
 * - Color uniforms passed via `setColorUniform` carry the mandatory `layout(color)` AGSL qualifier.
 */
object MorphicShaders {

    private const val DIGITAL_MATTER_AGSL = """
        uniform float2 uSize;
        layout(color) uniform half4 uBaseColor;
        layout(color) uniform half4 uEndColor;
        uniform float4 uRimColor;
        uniform float uGrain;
        uniform float uSheen;

        float hash12(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            float2 safeSize = max(uSize, float2(1.0, 1.0));
            float2 uv = clamp(fragCoord / safeSize, float2(0.0), float2(1.0));

            // Oblique directional interpolation (135 deg)
            float diag = clamp((uv.x * 0.42 + uv.y * 0.58), 0.0, 1.0);
            half4 col = mix(uBaseColor, uEndColor, half(diag));

            // Subtle upper-left specular sheen anchored to matter geometry
            float sheenBand = pow(clamp(1.0 - (uv.x * 0.55 + uv.y * 1.15), 0.0, 1.0), 2.4);
            col.rgb = clamp(col.rgb + half3(uRimColor.rgb) * half(sheenBand * uSheen * uRimColor.a), half3(0.0), half3(1.0));

            // Mineral micro-texture (deterministic spatial grain, zero animation)
            float n = (hash12(floor(fragCoord)) - 0.5) * uGrain;
            col.rgb = clamp(col.rgb + half(n), half3(0.0), half3(1.0));

            return col;
        }
    """

    @Volatile
    private var cachedSurfaceShaderAvailable: Boolean? = null

    fun isAgslSupported(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        cachedSurfaceShaderAvailable?.let { return it }
        val ok = runCatching {
            val shader = createDigitalMatterShader()
            shader.setFloatUniform("uSize", 100f, 100f)
            shader.setColorUniform("uBaseColor", 0xFF111318.toInt())
            shader.setColorUniform("uEndColor", 0xFF0A0C10.toInt())
            shader.setFloatUniform("uRimColor", 1f, 1f, 1f, 0.2f)
            shader.setFloatUniform("uGrain", 0.012f)
            shader.setFloatUniform("uSheen", 0.1f)
            true
        }.getOrDefault(false)
        cachedSurfaceShaderAvailable = ok
        return ok
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createDigitalMatterShader(): RuntimeShader = RuntimeShader(DIGITAL_MATTER_AGSL)
}
