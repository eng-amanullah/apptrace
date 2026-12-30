package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Square rounded tile used inside the Tools screen's 2x2 Developer tools grid.
 */
@Composable
fun SimpleDeveloperToolTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconBg: Color,
    iconTint: Color,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 40.dp)
                    .clip(shape = CircleShape)
                    .background(color = iconBg),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(name = "SimpleDeveloperToolTile — Light", showBackground = true, widthDp = 180)
@Composable
private fun SimpleDeveloperToolTileLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        val palette = LocalAppTracePalette.current
        SimpleDeveloperToolTile(
            icon = Icons.Rounded.Terminal,
            title = "Run cURL",
            subtitle = "Send HTTP",
            iconBg = palette.primaryTint,
            iconTint = palette.onPrimaryTint,
            palette = palette,
            onClick = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "SimpleDeveloperToolTile — Dark", showBackground = true, widthDp = 180)
@Composable
private fun SimpleDeveloperToolTileDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        val palette = LocalAppTracePalette.current
        SimpleDeveloperToolTile(
            icon = Icons.Rounded.Terminal,
            title = "Run cURL",
            subtitle = "Send HTTP",
            iconBg = palette.primaryTint,
            iconTint = palette.onPrimaryTint,
            palette = palette,
            onClick = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
