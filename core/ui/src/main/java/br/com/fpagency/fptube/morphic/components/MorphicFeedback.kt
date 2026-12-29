package br.com.fpagency.fptube.morphic.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.interaction.morphicTouch
import br.com.fpagency.fptube.morphic.performance.MorphicQualityTier
import br.com.fpagency.fptube.morphic.theme.MorphicTheme

/**
 * Draw-phase deferred progress filament. Passing a lambda (`progressProvider`) prevents
 * parent recompositions on every progress emission from the download engine or player timeline.
 */
@Composable
fun MorphicProgress(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MorphicTheme.colors.primary,
    trackColor: Color = color.copy(alpha = 0.16f),
    height: Dp = 5.dp,
    indeterminate: Boolean = false
) {
    val motion = MorphicTheme.motion
    val animateIndeterminate = indeterminate && !motion.effectiveReduceMotion

    val sweepOffset: (() -> Float)? = if (animateIndeterminate) {
        val transition = rememberInfiniteTransition(label = "morphic_indeterminate")
        val progress = transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "morphic_sweep"
        )
        ({ progress.value })
    } else null

    val semanticsModifier = if (indeterminate) {
        Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
    } else {
        Modifier.semantics {
            val clamped = progressProvider().coerceIn(0f, 1f)
            progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(semanticsModifier)
            .drawWithCache {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                val sheenBrush = Brush.horizontalGradient(
                    colors = listOf(color.copy(alpha = 0.85f), color)
                )
                onDrawBehind {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = radius
                    )
                    if (indeterminate) {
                        val startFrac = sweepOffset?.invoke() ?: 0.25f
                        val segWidth = size.width * 0.35f
                        val left = (startFrac * size.width).coerceAtLeast(0f)
                        val right = ((startFrac * size.width) + segWidth).coerceAtMost(size.width)
                        val width = (right - left).coerceAtLeast(0f)
                        if (width > 1f) {
                            drawRoundRect(
                                brush = sheenBrush,
                                topLeft = Offset(left, 0f),
                                size = Size(width, size.height),
                                cornerRadius = radius
                            )
                        }
                    } else {
                        val frac = progressProvider().coerceIn(0f, 1f)
                        val fillWidth = size.width * frac
                        if (fillWidth > 1f) {
                            drawRoundRect(
                                brush = sheenBrush,
                                size = Size(fillWidth, size.height),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
    )
}

@Composable
fun MorphicSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 72.dp
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val tier = MorphicTheme.quality
    val shouldAnimate = !motion.effectiveReduceMotion && tier != MorphicQualityTier.ESSENTIAL

    val alphaState: () -> Float = if (shouldAnimate) {
        val infiniteTransition = rememberInfiniteTransition(label = "morphic_skeleton")
        val anim = infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 950, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "morphic_skeleton_alpha"
        )
        ({ anim.value })
    } else {
        ({ 0.5f })
    }

    val base = palette.surfaceElevated
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(MorphicTheme.shapes.mdShape)
            .drawBehind {
                drawRect(color = base.copy(alpha = alphaState()))
            }
    )
}

@Composable
fun MorphicSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 14.dp)
                .clip(CircleShape)
                .background(palette.primary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            style = MorphicTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            ),
            color = palette.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MorphicSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val palette = MorphicTheme.colors
    val haptics = MorphicTheme.haptics
    val motion = MorphicTheme.motion
    val shape = MorphicTheme.shapes.smShape

    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(
                if (onClick != null) {
                    Modifier
                        .morphicTouch(
                            pressScale = 0.985f,
                            illuminationColor = palette.primary,
                            reduceMotion = motion.effectiveReduceMotion
                        )
                        .clip(shape)
                        .clickable(role = Role.Button) {
                            haptics?.perform(MorphicHapticKind.TAP)
                            onClick()
                        }
                } else Modifier.clip(shape)
            )
            .padding(vertical = 11.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(MorphicTheme.shapes.xsShape)
                    .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.55f else 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MorphicTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.onSurface
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MorphicTheme.typography.bodyMedium,
                    color = palette.onSurfaceMuted,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailingContent()
        }
    }
}

@Composable
fun MorphicEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val palette = MorphicTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 28.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(MorphicTheme.shapes.lgShape)
                .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.45f else 0.75f))
                .border(1.dp, palette.rimSpecular, MorphicTheme.shapes.lgShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = palette.primary
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MorphicTheme.typography.titleLarge,
            color = palette.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = description,
            style = MorphicTheme.typography.bodyMedium,
            color = palette.onSurfaceMuted,
            textAlign = TextAlign.Center
        )
        if (!actionText.isNullOrBlank() && onActionClick != null) {
            Spacer(modifier = Modifier.height(16.dp))
            MorphicButton(
                text = actionText,
                onClick = onActionClick,
                fillMaxWidth = false,
                style = MorphicButtonStyle.TONAL
            )
        }
    }
}

@Composable
fun MorphicErrorState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null
) {
    val palette = MorphicTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(MorphicTheme.shapes.lgShape)
                .background(palette.statusError.copy(alpha = if (palette.isDark) 0.16f else 0.1f))
                .border(1.dp, palette.statusError.copy(alpha = 0.4f), MorphicTheme.shapes.lgShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = palette.statusError
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MorphicTheme.typography.titleMedium,
            color = palette.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = description,
            style = MorphicTheme.typography.bodyMedium,
            color = palette.onSurfaceMuted,
            textAlign = TextAlign.Center
        )
        if (!retryLabel.isNullOrBlank() && onRetry != null) {
            Spacer(modifier = Modifier.height(14.dp))
            MorphicCompactButton(text = retryLabel, onClick = onRetry, isDestructive = true)
        }
    }
}

@Composable
fun MorphicDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val palette = MorphicTheme.colors
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = palette.surfaceSatin,
        titleContentColor = palette.onSurface,
        textContentColor = palette.onSurfaceMuted,
        shape = MorphicTheme.shapes.xlShape,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MorphicBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = MorphicTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = palette.surfaceCore,
        contentColor = palette.onSurface,
        shape = MorphicTheme.shapes.xlShape,
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                modifier = Modifier.statusBarsPadding(),
                color = palette.outlineStrong
            )
        },
        content = content
    )
}
