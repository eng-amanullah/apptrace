package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Circular icon action button used across AppTrace Simple headers and drawers.
 */
@Composable
fun SimpleCircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    containerColor: Color = palette.surfaceContainerLowest,
    contentColor: Color = palette.onSurface,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.size(size = size),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(size = iconSize),
            )
        }
    }
}

@Preview(name = "SimpleCircularIconButton — Light", showBackground = true, backgroundColor = 0xFFF8FAF9)
@Composable
private fun SimpleCircularIconButtonLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleCircularIconButton(
            icon = Icons.Rounded.Search,
            contentDescription = "Search",
            palette = LocalAppTracePalette.current,
            onClick = {},
        )
    }
}

@Preview(name = "SimpleCircularIconButton — Dark", showBackground = true, backgroundColor = 0xFF111414)
@Composable
private fun SimpleCircularIconButtonDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleCircularIconButton(
            icon = Icons.Rounded.Search,
            contentDescription = "Search",
            palette = LocalAppTracePalette.current,
            onClick = {},
        )
    }
}
