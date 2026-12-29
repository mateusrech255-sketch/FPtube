package br.com.fpagency.fptube.morphic.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.interaction.morphicTouch
import br.com.fpagency.fptube.morphic.theme.MorphicTheme

enum class MorphicButtonStyle {
    PRIMARY,
    SECONDARY,
    TONAL,
    DESTRUCTIVE
}

@Composable
fun MorphicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: MorphicButtonStyle = MorphicButtonStyle.PRIMARY,
    leadingIcon: ImageVector? = null,
    containerColorOverride: Color? = null,
    contentColorOverride: Color? = null,
    fillMaxWidth: Boolean = true
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics
    val shapes = MorphicTheme.shapes

    val bgColor = containerColorOverride ?: when (style) {
        MorphicButtonStyle.PRIMARY -> palette.primary
        MorphicButtonStyle.SECONDARY -> palette.surfaceElevated
        MorphicButtonStyle.TONAL -> palette.primaryContainer
        MorphicButtonStyle.DESTRUCTIVE -> palette.statusError
    }
    val fgColor = contentColorOverride ?: when (style) {
        MorphicButtonStyle.PRIMARY -> palette.onPrimary
        MorphicButtonStyle.SECONDARY -> palette.onSurface
        MorphicButtonStyle.TONAL -> palette.onPrimaryContainer
        MorphicButtonStyle.DESTRUCTIVE -> Color.White
    }

    val widthMod = if (fillMaxWidth) modifier.fillMaxWidth() else modifier
    val shape = shapes.lgShape

    Button(
        onClick = {
            haptics?.perform(
                if (style == MorphicButtonStyle.PRIMARY) MorphicHapticKind.CONFIRM else MorphicHapticKind.TAP
            )
            onClick()
        },
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            contentColor = fgColor,
            disabledContainerColor = bgColor.copy(alpha = 0.35f),
            disabledContentColor = fgColor.copy(alpha = 0.6f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = widthMod
            .heightIn(min = 52.dp)
            .morphicTouch(
                enabled = enabled,
                pressScale = MorphicTheme.interaction.pressScale,
                illuminationColor = if (style == MorphicButtonStyle.SECONDARY) palette.primary else Color.White,
                reduceMotion = motion.effectiveReduceMotion
            )
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MorphicTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MorphicCompactButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSecondary: Boolean = false,
    isDestructive: Boolean = false,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics
    val shape = MorphicTheme.shapes.smShape

    val bg = when {
        isDestructive -> palette.statusError.copy(alpha = if (palette.isDark) 0.2f else 0.12f)
        isSecondary -> palette.surfaceElevated
        else -> palette.primary
    }
    val fg = when {
        isDestructive -> palette.statusError
        isSecondary -> palette.onSurface
        else -> palette.onPrimary
    }
    val borderColor = when {
        isDestructive -> palette.statusError.copy(alpha = 0.4f)
        isSecondary -> palette.outline
        else -> palette.rimSpecular
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .morphicTouch(
                enabled = enabled,
                pressScale = 0.95f,
                illuminationColor = fg,
                reduceMotion = motion.effectiveReduceMotion
            )
            .clip(shape)
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .border(width = 0.85.dp, color = borderColor, shape = shape)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics?.perform(MorphicHapticKind.TAP)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .alpha(if (enabled) 1f else MorphicTheme.interaction.disabledAlpha),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    style = MorphicTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MorphicIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MorphicTheme.colors.onSurfaceMuted,
    containerColor: Color = Color.Transparent,
    showBorder: Boolean = false
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics

    IconButton(
        onClick = {
            haptics?.perform(MorphicHapticKind.TICK)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .morphicTouch(
                enabled = enabled,
                pressScale = 0.92f,
                illuminationColor = tint,
                reduceMotion = motion.effectiveReduceMotion
            )
            .then(
                if (containerColor != Color.Transparent) {
                    Modifier
                        .clip(CircleShape)
                        .background(containerColor)
                } else Modifier
            )
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = 0.85.dp,
                        brush = Brush.linearGradient(listOf(palette.rimSpecular, palette.outline)),
                        shape = CircleShape
                    )
                } else Modifier
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = MorphicTheme.interaction.disabledAlpha),
            modifier = Modifier.size(20.dp)
        )
    }
}
