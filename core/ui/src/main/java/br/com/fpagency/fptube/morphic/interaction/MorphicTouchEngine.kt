package br.com.fpagency.fptube.morphic.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope

/**
 * Tactile response modifier built strictly on `Modifier.Node` (zero `Modifier.composed` overhead,
 * zero recompositions during press or specular illumination animations).
 *
 * Non-consuming pointer observer so parent/child clickables and scroll gestures remain untouched.
 */
fun Modifier.morphicTouch(
    enabled: Boolean = true,
    pressScale: Float = 0.975f,
    illuminationColor: Color = Color.White,
    illuminateOnPress: Boolean = true,
    reduceMotion: Boolean = false
): Modifier = if (!enabled) this else this then MorphicTouchElement(
    pressScale = pressScale,
    illuminationColor = illuminationColor,
    illuminateOnPress = illuminateOnPress,
    reduceMotion = reduceMotion
)

private data class MorphicTouchElement(
    val pressScale: Float,
    val illuminationColor: Color,
    val illuminateOnPress: Boolean,
    val reduceMotion: Boolean
) : ModifierNodeElement<MorphicTouchNode>() {
    override fun create() = MorphicTouchNode(
        pressScale = pressScale,
        illuminationColor = illuminationColor,
        illuminateOnPress = illuminateOnPress,
        reduceMotion = reduceMotion
    )

    override fun update(node: MorphicTouchNode) {
        node.pressScale = pressScale
        node.illuminationColor = illuminationColor
        node.illuminateOnPress = illuminateOnPress
        node.reduceMotion = reduceMotion
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "morphicTouch"
        properties["pressScale"] = pressScale
        properties["illuminateOnPress"] = illuminateOnPress
        properties["reduceMotion"] = reduceMotion
    }
}

private class MorphicTouchNode(
    var pressScale: Float,
    var illuminationColor: Color,
    var illuminateOnPress: Boolean,
    var reduceMotion: Boolean
) : Modifier.Node(), PointerInputModifierNode, LayoutModifierNode, DrawModifierNode {

    private val scaleAnim = Animatable(1f)
    private val glowAnim = Animatable(0f)
    private var touchOffset: Offset = Offset.Zero
    private var scaleJob: Job? = null
    private var glowJob: Job? = null

    override fun onReset() {
        scaleJob?.cancel()
        glowJob?.cancel()
        touchOffset = Offset.Zero
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (pass != PointerEventPass.Initial) return
        val firstChange = pointerEvent.changes.firstOrNull() ?: return

        when (pointerEvent.type) {
            PointerEventType.Press -> {
                touchOffset = firstChange.position
                animatePress(pressed = true)
            }
            PointerEventType.Release, PointerEventType.Exit -> {
                animatePress(pressed = false)
            }
            PointerEventType.Move -> {
                if (firstChange.pressed) {
                    touchOffset = firstChange.position
                    if (illuminateOnPress && glowAnim.value > 0.01f) {
                        invalidateDraw()
                    }
                }
            }
        }
    }

    override fun onCancelPointerInput() {
        animatePress(pressed = false)
    }

    private fun animatePress(pressed: Boolean) {
        if (!isAttached) return
        scaleJob?.cancel()
        glowJob?.cancel()
        val duration = if (reduceMotion) 50 else if (pressed) 90 else 160
        scaleJob = coroutineScope.launch {
            val target = if (pressed && !reduceMotion) pressScale else 1f
            scaleAnim.animateTo(target, animationSpec = tween(duration))
        }
        if (illuminateOnPress) {
            glowJob = coroutineScope.launch {
                val target = if (pressed) 0.14f else 0f
                glowAnim.animateTo(target, animationSpec = tween(if (pressed) 80 else 220))
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val alpha = glowAnim.value
        if (illuminateOnPress && alpha > 0.005f) {
            val radius = (maxOf(size.width, size.height) * 0.65f).coerceAtLeast(48f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        illuminationColor.copy(alpha = alpha),
                        Color.Transparent
                    ),
                    center = touchOffset,
                    radius = radius
                )
            )
        }
    }
}
