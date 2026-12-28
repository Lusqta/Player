package com.lucas.auro.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.surface.AuroDsSurface
import com.lucas.auro.designsystem.theme.AuroDs

@Composable
fun AuroDsSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    AuroDsSurface(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(AuroDs.spacing.md)) {
            Text(
                text = title,
                style = AuroDs.typography.title,
                color = AuroDs.colors.textPrimary,
                modifier = Modifier.padding(bottom = AuroDs.spacing.sm)
            )
            content()
        }
    }
}

@Composable
fun AuroDsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false
) {
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = AuroDs.shapes.medium,
            border = BorderStroke(1.dp, AuroDs.colors.border),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = AuroDs.colors.textPrimary
            ),
            modifier = modifier
        ) {
            Text(text = text, style = AuroDs.typography.label)
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = AuroDs.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = AuroDs.colors.primary,
                contentColor = AuroDs.colors.onPrimary
            ),
            modifier = modifier
        ) {
            Text(text = text, style = AuroDs.typography.label)
        }
    }
}

@Composable
fun AuroDsSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = AuroDs.colors.primary,
            activeTrackColor = AuroDs.colors.primary,
            inactiveTrackColor = AuroDs.colors.border
        ),
        modifier = modifier
    )
}
