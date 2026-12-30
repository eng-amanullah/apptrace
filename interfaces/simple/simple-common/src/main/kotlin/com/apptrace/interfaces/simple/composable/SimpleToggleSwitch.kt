package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Compact pill toggle switch matching the Stitch AppTrace Simple aesthetic.
 */
@Composable
fun SimpleToggleSwitch(
    checked: Boolean,
    contentDescription: String,
    palette: AppTracePalette,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor = if (checked) palette.primary else palette.surfaceContainerHigh
    val thumbColor = when {
        checked -> palette.onPrimary
        palette.isDark -> palette.onSurfaceVariant
        else -> palette.surfaceContainerLowest
    }
    val alignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        contentAlignment = alignment,
        modifier = modifier
            .width(width = 48.dp)
            .height(height = 28.dp)
            .clip(shape = CircleShape)
            .background(color = trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics { this.contentDescription = contentDescription }
            .padding(all = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(size = 20.dp)
                .clip(shape = CircleShape)
                .background(color = thumbColor),
        )
    }
}

@Preview(name = "SimpleToggleSwitch — Light", showBackground = true, backgroundColor = 0xFFF8FAF9)
@Composable
private fun SimpleToggleSwitchLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleToggleSwitch(
            checked = true,
            contentDescription = "Toggle",
            palette = LocalAppTracePalette.current,
            onCheckedChange = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "SimpleToggleSwitch — Dark", showBackground = true, backgroundColor = 0xFF111414)
@Composable
private fun SimpleToggleSwitchDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleToggleSwitch(
            checked = false,
            contentDescription = "Toggle",
            palette = LocalAppTracePalette.current,
            onCheckedChange = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
