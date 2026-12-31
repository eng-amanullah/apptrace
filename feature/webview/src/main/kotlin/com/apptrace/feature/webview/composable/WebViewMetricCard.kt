package com.apptrace.feature.webview.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact KPI summary tile used on the WebView Toolkit Dashboard.
 */
@Composable
fun WebViewMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(size = 16.dp),
                )
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = palette.onSurface,
            )
        }
    }
}

@Preview(name = "WebViewMetricCard — Light", showBackground = true, widthDp = 180)
@Composable
private fun WebViewMetricCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val p = LocalAppTracePalette.current
        WebViewMetricCard(
            label = "Active Sessions",
            value = "3",
            icon = Icons.Rounded.Public,
            tint = p.primary,
            palette = p,
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "WebViewMetricCard — Dark", showBackground = true, widthDp = 180)
@Composable
private fun WebViewMetricCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val p = LocalAppTracePalette.current
        WebViewMetricCard(
            label = "Active Sessions",
            value = "3",
            icon = Icons.Rounded.Public,
            tint = p.primary,
            palette = p,
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
