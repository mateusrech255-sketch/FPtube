package br.com.fpagency.fptube.morphic.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.interaction.morphicTouch
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.materials.morphicMaterial
import br.com.fpagency.fptube.morphic.theme.MorphicTheme

@Composable
fun MorphicSurface(
    modifier: Modifier = Modifier,
    material: MorphicMaterialType = MorphicMaterialType.CORE,
    shape: Shape = MorphicTheme.shapes.mdShape,
    accentColor: Color? = null,
    isSelected: Boolean = false,
    isActiveState: Boolean = false,
    borderOverrideColor: Color? = null,
    contentColor: Color = MorphicTheme.colors.onSurface,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = MorphicTheme.colors
    val tier = MorphicTheme.quality
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier = modifier.morphicMaterial(
                type = material,
                shape = shape,
                palette = palette,
                qualityTier = tier,
                accentColor = accentColor,
                isSelected = isSelected,
                isActiveState = isActiveState,
                borderOverrideColor = borderOverrideColor
            ),
            content = content
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MorphicCard(
    modifier: Modifier = Modifier,
    material: MorphicMaterialType = MorphicMaterialType.SATIN,
    baseCornerRadius: Dp = MorphicTheme.shapes.md,
    accentColor: Color? = null,
    isSelected: Boolean = false,
    isActiveState: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = MorphicTheme.colors
    val tier = MorphicTheme.quality
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics

    val targetRadius = if (isSelected) baseCornerRadius + MorphicTheme.shapes.xs * 0.5f else baseCornerRadius
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = motion.microSpec(),
        label = "morphic_card_radius"
    )
    val shape = RoundedCornerShape(animatedRadius)
    val interactive = onClick != null || onLongClick != null

    val touchModifier = if (interactive) {
        Modifier.morphicTouch(
            enabled = true,
            pressScale = MorphicTheme.interaction.softPressScale,
            illuminationColor = accentColor ?: palette.primary,
            illuminateOnPress = tier.supportsDirectionalSheen,
            reduceMotion = motion.effectiveReduceMotion
        )
    } else {
        Modifier
    }

    val clickModifier = when {
        onLongClick != null -> Modifier.combinedClickable(
            role = Role.Button,
            onClick = {
                haptics?.perform(MorphicHapticKind.TAP)
                onClick?.invoke()
            },
            onLongClick = {
                haptics?.perform(MorphicHapticKind.LONG_PRESS)
                onLongClick()
            }
        )
        onClick != null -> Modifier.clickable(role = Role.Button) {
            haptics?.perform(MorphicHapticKind.TAP)
            onClick()
        }
        else -> Modifier
    }

    CompositionLocalProvider(LocalContentColor provides palette.onSurface) {
        Column(
            modifier = modifier
                .then(touchModifier)
                .morphicMaterial(
                    type = material,
                    shape = shape,
                    palette = palette,
                    qualityTier = tier,
                    accentColor = accentColor,
                    isSelected = isSelected,
                    isActiveState = isActiveState,
                    borderOverrideColor = if (isSelected) (accentColor ?: palette.primary) else null
                )
                .then(clickModifier),
            content = content
        )
    }
}
