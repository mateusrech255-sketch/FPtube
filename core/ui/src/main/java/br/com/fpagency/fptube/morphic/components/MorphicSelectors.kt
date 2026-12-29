package br.com.fpagency.fptube.morphic.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.interaction.morphicTouch
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.theme.MorphicTheme

@Composable
fun MorphicBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MorphicTheme.colors.surfaceElevated,
    contentColor: Color = MorphicTheme.colors.onSurfaceMuted,
    borderColor: Color = Color.Transparent,
    useMonospace: Boolean = false
) {
    val shape = MorphicTheme.shapes.xsShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(0.75.dp, borderColor, shape)
                } else Modifier
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = if (useMonospace) {
                MorphicTheme.typography.monoMetric.copy(fontWeight = FontWeight.Bold)
            } else {
                MorphicTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            },
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MorphicChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color = MorphicTheme.colors.primary
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics

    val targetBg = if (selected) accentColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f) else palette.surfaceSatin
    val targetBorder = if (selected) accentColor else palette.outline
    val targetFg = if (selected) (if (palette.isDark) accentColor else palette.primary) else palette.onSurfaceMuted

    val bg by animateColorAsState(targetBg, animationSpec = motion.microSpec(), label = "chip_bg")
    val border by animateColorAsState(targetBorder, animationSpec = motion.microSpec(), label = "chip_border")
    val fg by animateColorAsState(targetFg, animationSpec = motion.microSpec(), label = "chip_fg")
    val shape = MorphicTheme.shapes.adaptiveCorner(MorphicTheme.shapes.sm, active = selected, boost = 6.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .morphicTouch(
                pressScale = 0.96f,
                illuminationColor = accentColor,
                reduceMotion = motion.effectiveReduceMotion
            )
            .clip(shape)
            .background(bg)
            .border(width = if (selected) 1.2.dp else 0.85.dp, color = border, shape = shape)
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton) {
                haptics?.perform(MorphicHapticKind.TICK)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    style = MorphicTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class MorphicSegmentOption(
    val id: String,
    val label: String,
    val icon: ImageVector? = null
)

@Composable
fun MorphicSegmentedSelector(
    options: List<MorphicSegmentOption>,
    selectedId: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics

    MorphicSurface(
        modifier = modifier.fillMaxWidth(),
        material = MorphicMaterialType.CARBON,
        shape = MorphicTheme.shapes.mdShape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option.id == selectedId
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) palette.primary else Color.Transparent,
                    animationSpec = motion.microSpec(),
                    label = "seg_bg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) palette.onPrimary else palette.onSurfaceMuted,
                    animationSpec = motion.microSpec(),
                    label = "seg_fg"
                )
                val itemShape = RoundedCornerShape(12.dp)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .morphicTouch(
                            pressScale = 0.97f,
                            illuminationColor = if (isSelected) Color.White else palette.primary,
                            reduceMotion = motion.effectiveReduceMotion
                        )
                        .clip(itemShape)
                        .background(bgColor)
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) {
                            if (!isSelected) {
                                haptics?.perform(MorphicHapticKind.TICK)
                                onSelected(option.id)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides fgColor) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (option.icon != null) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = option.label,
                                style = MorphicTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MorphicTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = tabs.mapIndexed { index, title ->
        MorphicSegmentOption(id = index.toString(), label = title)
    }
    MorphicSegmentedSelector(
        options = options,
        selectedId = selectedIndex.toString(),
        onSelected = { id -> id.toIntOrNull()?.let(onTabSelected) },
        modifier = modifier
    )
}
