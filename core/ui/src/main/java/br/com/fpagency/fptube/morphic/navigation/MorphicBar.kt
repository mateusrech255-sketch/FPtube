package br.com.fpagency.fptube.morphic.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.interaction.morphicTouch
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.materials.morphicMaterial
import br.com.fpagency.fptube.morphic.theme.MorphicTheme

@Immutable
data class MorphicNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val badgeContentDescription: String? = null
)

/**
 * Proprietary FP Morphic Bar — "Beyond Glass. Beyond Static."
 *
 * Instead of copying a floating translucent pill (Liquid Bar), selection is represented
 * as a continuous deflection ridge carved into the top specular rim of the titanium matter
 * surface itself, moving with spring physics directly in the Draw phase.
 */
@Composable
fun MorphicBar(
    destinations: List<MorphicNavDestination>,
    selectedIndex: Int,
    onSelect: (MorphicNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    activeDownloadProgressProvider: (() -> Float)? = null,
    miniPlayerContent: (@Composable () -> Unit)? = null
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics
    val tier = MorphicTheme.quality
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    val count = destinations.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val activeSlot by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = motion.physicalSpring(),
        label = "morphic_bar_slot"
    )

    AnimatedVisibility(
        visible = !isImeVisible,
        enter = expandVertically(motion.commonSpec()) + fadeIn(motion.microSpec()),
        exit = shrinkVertically(motion.commonSpec()) + fadeOut(motion.microSpec())
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(palette.surfaceTitanium)
                .navigationBarsPadding()
        ) {
            // Optional Morphic MiniPlayer fused into the top plane of the navigation monolith
            if (miniPlayerContent != null) {
                miniPlayerContent()
            }

            // Navigation surface with spring-driven surface rim deflection (Draw-phase only)
            val rimTopColor = palette.rimSpecular
            val primaryColor = palette.primary
            val surfaceBg = palette.surfaceTitanium
            val surfaceEnd = if (palette.isDark) palette.surfaceCarbon else palette.surfaceElevated
            val showRichRidge = tier.supportsDirectionalSheen

            val ridgePath = remember { Path() }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        val bgBrush = Brush.verticalGradient(listOf(surfaceBg, surfaceEnd))
                        val ridgeStroke = Stroke(width = if (palette.isHighContrast) 2.2.dp.toPx() else 1.35.dp.toPx(), cap = StrokeCap.Round)
                        val crestHalfWidth = (size.width / count) * 0.34f
                        val crestHeight = if (showRichRidge) 3.5.dp.toPx() else 1.5.dp.toPx()
                        val filamentHeight = 2.dp.toPx()

                        onDrawBehind {
                            drawRect(brush = bgBrush, size = size)

                            val cellWidth = size.width / count
                            val centerX = (activeSlot + 0.5f) * cellWidth

                            // Deflected specular rim embedded into the bar's own edge
                            ridgePath.rewind()
                            val baselineY = crestHeight
                            val startX = (centerX - crestHalfWidth).coerceAtLeast(0f)
                            val endX = (centerX + crestHalfWidth).coerceAtMost(size.width)
                            ridgePath.moveTo(0f, baselineY)
                            if (startX > 0f) {
                                ridgePath.lineTo(startX, baselineY)
                            }
                            ridgePath.cubicTo(
                                startX + crestHalfWidth * 0.42f, baselineY,
                                centerX - crestHalfWidth * 0.34f, 0.5f,
                                centerX, 0.5f
                            )
                            ridgePath.cubicTo(
                                centerX + crestHalfWidth * 0.34f, 0.5f,
                                endX - crestHalfWidth * 0.42f, baselineY,
                                endX, baselineY
                            )
                            if (endX < size.width) {
                                ridgePath.lineTo(size.width, baselineY)
                            }

                            drawPath(
                                path = ridgePath,
                                color = rimTopColor.copy(alpha = if (palette.isDark) 0.45f else 0.85f),
                                style = ridgeStroke
                            )

                            // Subtle directional active energy line along the crest
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, primaryColor, Color.Transparent),
                                    startX = centerX - crestHalfWidth * 0.82f,
                                    endX = centerX + crestHalfWidth * 0.82f
                                ),
                                start = Offset(centerX - crestHalfWidth * 0.72f, 1.5f),
                                end = Offset(centerX + crestHalfWidth * 0.72f, 1.5f),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )

                            // Ambient aggregate download progress filament on the bottom seam
                            val dlProgress = activeDownloadProgressProvider?.invoke()?.coerceIn(0f, 1f) ?: 0f
                            if (dlProgress > 0f) {
                                drawLine(
                                    color = primaryColor.copy(alpha = 0.2f),
                                    start = Offset(0f, size.height - filamentHeight / 2f),
                                    end = Offset(size.width, size.height - filamentHeight / 2f),
                                    strokeWidth = filamentHeight
                                )
                                drawLine(
                                    color = primaryColor,
                                    start = Offset(0f, size.height - filamentHeight / 2f),
                                    end = Offset(size.width * dlProgress, size.height - filamentHeight / 2f),
                                    strokeWidth = filamentHeight,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                    .height(68.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    val isSelected = index == safeIndex
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) palette.primary else palette.onSurfaceMuted,
                        animationSpec = motion.microSpec(),
                        label = "nav_item_tint"
                    )
                    val liftProgress by animateFloatAsState(
                        targetValue = if (isSelected && !motion.effectiveReduceMotion) 1f else 0f,
                        animationSpec = motion.microSpring(),
                        label = "nav_item_lift"
                    )

                    val interactionSource = remember(dest.route) { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .morphicTouch(
                                pressScale = 0.94f,
                                illuminationColor = palette.primary,
                                reduceMotion = motion.effectiveReduceMotion
                            )
                            .semantics {
                                selected = isSelected
                                dest.badgeContentDescription?.let { desc ->
                                    contentDescription = "${dest.label}. $desc"
                                }
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) {
                                haptics?.perform(MorphicHapticKind.TICK)
                                onSelect(dest)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                translationY = -liftProgress * 2.dp.toPx()
                                val scale = 1f + (liftProgress * 0.06f)
                                scaleX = scale
                                scaleY = scale
                            }
                        ) {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(23.dp)
                            )
                            if (dest.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(start = 14.dp)
                                        .graphicsLayer {
                                            translationX = 8.dp.toPx()
                                            translationY = -4.dp.toPx()
                                        }
                                        .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (dest.badgeCount > 99) "99+" else dest.badgeCount.toString(),
                                        style = MorphicTheme.typography.monoMetric.copy(
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp
                                        ),
                                        color = palette.onPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = dest.label,
                            style = MorphicTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Adaptive vertical Morphic Navigation Rail for MEDIUM/EXPANDED windows
 * (tablets, unfolded foldables, landscape smartphones).
 */
@Composable
fun MorphicNavigationRail(
    destinations: List<MorphicNavDestination>,
    selectedIndex: Int,
    onSelect: (MorphicNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    headerContent: (@Composable () -> Unit)? = null
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics
    val tier = MorphicTheme.quality
    val primaryColor = palette.primary
    val borderColor = palette.outline

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(88.dp)
            .morphicMaterial(
                type = MorphicMaterialType.TITANIUM,
                shape = androidx.compose.ui.graphics.RectangleShape,
                palette = palette,
                qualityTier = tier
            )
            .drawBehind {
                drawLine(
                    color = borderColor,
                    start = Offset(size.width - 1f, 0f),
                    end = Offset(size.width - 1f, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .windowInsetsPadding(WindowInsets.displayCutout)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (headerContent != null) {
            headerContent()
            Spacer(modifier = Modifier.height(8.dp))
        }

        destinations.forEachIndexed { index, dest ->
            val isSelected = index == selectedIndex
            val tint by animateColorAsState(
                targetValue = if (isSelected) palette.primary else palette.onSurfaceMuted,
                animationSpec = motion.microSpec(),
                label = "rail_tint"
            )
            val containerBg by animateColorAsState(
                targetValue = if (isSelected) palette.primaryContainer.copy(alpha = if (palette.isDark) 0.65f else 0.9f) else Color.Transparent,
                animationSpec = motion.microSpec(),
                label = "rail_bg"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 60.dp)
                    .morphicTouch(
                        pressScale = 0.95f,
                        illuminationColor = primaryColor,
                        reduceMotion = motion.effectiveReduceMotion
                    )
                    .clip(MorphicTheme.shapes.mdShape)
                    .background(containerBg)
                    .drawBehind {
                        if (isSelected) {
                            drawLine(
                                color = primaryColor,
                                start = Offset(0f, size.height * 0.22f),
                                end = Offset(0f, size.height * 0.78f),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    .semantics {
                        selected = isSelected
                        dest.badgeContentDescription?.let { desc ->
                            contentDescription = "${dest.label}. $desc"
                        }
                    }
                    .clickable(role = Role.Tab) {
                        haptics?.perform(MorphicHapticKind.TICK)
                        onSelect(dest)
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box {
                    Icon(
                        imageVector = if (isSelected) dest.selectedIcon else dest.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    if (dest.badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .graphicsLayer {
                                    translationX = 8.dp.toPx()
                                    translationY = -4.dp.toPx()
                                }
                                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                .clip(CircleShape)
                                .background(palette.primary)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (dest.badgeCount > 99) "99+" else dest.badgeCount.toString(),
                                style = MorphicTheme.typography.monoMetric.copy(fontSize = 9.sp, lineHeight = 11.sp),
                                color = palette.onPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dest.label,
                    style = MorphicTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
