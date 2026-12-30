package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact `28.dp` icon toggle button used inside screen status/summary strips
 * (Activity Feed, Mocks, Saved cURL, Logcat, Leaks, Lifecycle, and Recompositions).
 */
@Composable
fun CommonStripIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeTint: Color = palette.primary,
    inactiveTint: Color = palette.onSurfaceVariant,
    activeBackground: Color = palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
) {
    val iconTint = when {
        !enabled -> inactiveTint.copy(alpha = 0.38f)
        active -> activeTint
        else -> inactiveTint
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size = 28.dp)
            .clip(shape = RoundedCornerShape(size = 6.dp))
            .background(color = if (active && enabled) activeBackground else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size = 16.dp),
        )
    }
}

@Preview(name = "CommonStripIconButton — Light", showBackground = true)
@Composable
private fun CommonStripIconButtonLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            CommonStripIconButton(
                icon = Icons.Rounded.Layers,
                contentDescription = "Toggle grouped view",
                active = false,
                palette = palette,
                onClick = {},
            )
            CommonStripIconButton(
                icon = Icons.Rounded.Layers,
                contentDescription = "Toggle grouped view",
                active = true,
                palette = palette,
                onClick = {},
            )
            CommonStripIconButton(
                icon = Icons.Rounded.Layers,
                contentDescription = "Toggle grouped view disabled",
                active = false,
                enabled = false,
                palette = palette,
                onClick = {},
            )
        }
    }
}

@Preview(name = "CommonStripIconButton — Dark", showBackground = true)
@Composable
private fun CommonStripIconButtonDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            CommonStripIconButton(
                icon = Icons.Rounded.Layers,
                contentDescription = "Toggle grouped view",
                active = false,
                palette = palette,
                onClick = {},
            )
            CommonStripIconButton(
                icon = Icons.Rounded.Layers,
                contentDescription = "Toggle grouped view",
                active = true,
                palette = palette,
                onClick = {},
            )
            CommonStripIconButton(
                icon = Icons.Rounded.Layers,
                contentDescription = "Toggle grouped view disabled",
                active = false,
                enabled = false,
                palette = palette,
                onClick = {},
            )
        }
    }
}
