package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Compact glanceable metric tile used in the Simple Performance screen's 3-column row.
 */
@Composable
fun SimpleMetricTile(
    label: String,
    value: String,
    unit: String,
    accentColor: Color,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
            )
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = accentColor,
            )
            Text(
                text = unit,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = palette.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "SimpleMetricTile — Light", showBackground = true, widthDp = 120)
@Composable
private fun SimpleMetricTileLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        val palette = LocalAppTracePalette.current
        SimpleMetricTile(
            label = "Frame rate",
            value = "60",
            unit = "fps",
            accentColor = palette.success,
            palette = palette,
            modifier = Modifier.padding(all = 6.dp),
        )
    }
}

@Preview(name = "SimpleMetricTile — Dark", showBackground = true, widthDp = 120)
@Composable
private fun SimpleMetricTileDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        val palette = LocalAppTracePalette.current
        SimpleMetricTile(
            label = "Memory",
            value = "128",
            unit = "MB",
            accentColor = palette.primary,
            palette = palette,
            modifier = Modifier.padding(all = 6.dp),
        )
    }
}
