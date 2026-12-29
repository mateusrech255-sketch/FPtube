package br.com.fpagency.fptube.core.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.fpagency.fptube.morphic.components.MorphicButton
import br.com.fpagency.fptube.morphic.components.MorphicButtonStyle
import br.com.fpagency.fptube.morphic.components.MorphicCard
import br.com.fpagency.fptube.morphic.components.MorphicEmptyState
import br.com.fpagency.fptube.morphic.components.MorphicSectionHeader
import br.com.fpagency.fptube.morphic.components.MorphicSettingRow
import br.com.fpagency.fptube.morphic.components.MorphicSlider
import br.com.fpagency.fptube.morphic.components.MorphicTextField
import br.com.fpagency.fptube.morphic.theme.MorphicTheme

/**
 * Compatibility facade delegating legacy FPtube component APIs to FP Morphic primitives.
 */
@Composable
fun FPTubePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MorphicTheme.colors.primary,
    contentColor: Color = MorphicTheme.colors.onPrimary
) {
    MorphicButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = MorphicButtonStyle.PRIMARY,
        containerColorOverride = containerColor,
        contentColorOverride = contentColor
    )
}

@Composable
fun FPTubeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true
) {
    MorphicTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine
    )
}

@Composable
fun FPTubeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    MorphicCard(
        modifier = modifier,
        onClick = onClick,
        content = content
    )
}

@Composable
fun FPTubeSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    MorphicSectionHeader(title = title, modifier = modifier)
}

@Composable
fun FPTubeEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    MorphicEmptyState(
        icon = icon,
        title = title,
        description = description,
        modifier = modifier
    )
}

@Composable
fun FPTubeSettingItem(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    MorphicSettingRow(
        title = title,
        modifier = modifier,
        description = description,
        icon = icon,
        onClick = onClick,
        trailingContent = trailingContent
    )
}

@Composable
fun FPTubeSliderItem(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    valueDisplay: String,
    modifier: Modifier = Modifier
) {
    MorphicSlider(
        title = title,
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        valueDisplay = valueDisplay,
        modifier = modifier
    )
}
