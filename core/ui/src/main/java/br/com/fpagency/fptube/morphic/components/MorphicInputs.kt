package br.com.fpagency.fptube.morphic.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.theme.MorphicTheme

@Composable
fun MorphicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val palette = MorphicTheme.colors
    val shapes = MorphicTheme.shapes

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = palette.onSurfaceMuted.copy(alpha = 0.78f),
                style = MorphicTheme.typography.bodyLarge
            )
        },
        modifier = modifier.fillMaxWidth(),
        shape = shapes.mdShape,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        textStyle = MorphicTheme.typography.bodyLarge.copy(color = palette.onSurface),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = palette.outline,
            errorBorderColor = palette.statusError,
            focusedContainerColor = palette.surfaceSatin,
            unfocusedContainerColor = palette.surfaceCarbon,
            cursorColor = palette.primary,
            focusedTextColor = palette.onSurface,
            unfocusedTextColor = palette.onSurface
        )
    )
}

@Composable
fun MorphicSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearContentDescription: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null
) {
    val palette = MorphicTheme.colors
    MorphicTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = placeholder,
        modifier = modifier,
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = palette.primary
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                MorphicIconButton(
                    icon = Icons.Default.Clear,
                    contentDescription = clearContentDescription,
                    onClick = { onQueryChange("") }
                )
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() })
    )
}

@Composable
fun MorphicSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueDisplay: String,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    supportingText: String? = null
) {
    val palette = MorphicTheme.colors
    val haptics = MorphicTheme.haptics

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MorphicTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.onSurface,
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            )
            MorphicBadge(
                text = valueDisplay,
                containerColor = palette.primaryContainer,
                contentColor = palette.onPrimaryContainer,
                useMonospace = true
            )
        }
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MorphicTheme.typography.labelSmall,
                color = palette.onSurfaceMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Slider(
            value = value,
            onValueChange = { next ->
                if (next.toInt() != value.toInt()) {
                    haptics?.perform(MorphicHapticKind.TICK)
                }
                onValueChange(next)
            },
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = palette.outline,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            )
        )
    }
}

@Composable
fun MorphicSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = MorphicTheme.colors
    val haptics = MorphicTheme.haptics

    Switch(
        checked = checked,
        onCheckedChange = {
            haptics?.perform(MorphicHapticKind.TICK)
            onCheckedChange(it)
        },
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.onPrimary,
            checkedTrackColor = palette.primary,
            uncheckedThumbColor = palette.onSurfaceMuted,
            uncheckedTrackColor = palette.surfaceElevated,
            uncheckedBorderColor = palette.outlineStrong
        )
    )
}
