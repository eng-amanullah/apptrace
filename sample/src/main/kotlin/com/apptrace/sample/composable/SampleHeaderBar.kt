package com.apptrace.sample.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Brand-colored top app bar extending edge-to-edge behind the status bar with
 * app title, version subtitle, Run All action button, and theme mode toggle.
 */
@Composable
fun SampleHeaderBar(
    palette: AppTracePalette,
    onRunAll: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = palette.primary,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(insets = WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(weight = 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(size = 6.dp),
                    color = palette.onPrimary.copy(alpha = 0.15f),
                ) {
                    Box(modifier = Modifier.padding(all = 6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = palette.onPrimary,
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = "SDK Test Sample App",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onPrimary,
                    )
                    Text(
                        text = "AppTrace SDK v2.4.0 • 25 Cases",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onPrimary.copy(alpha = 0.85f),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(size = 6.dp),
                    color = palette.onPrimary,
                    modifier = Modifier.clickable { onRunAll() },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(size = 16.dp),
                        )
                        Text(
                            text = "Run All",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "SampleHeaderBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun SampleHeaderBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SampleHeaderBar(
            palette = LocalAppTracePalette.current,
            onRunAll = {},
            onToggleTheme = {},
        )
    }
}

@Preview(name = "SampleHeaderBar — Dark", showBackground = true, widthDp = 390)
@Composable
private fun SampleHeaderBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SampleHeaderBar(
            palette = LocalAppTracePalette.current,
            onRunAll = {},
            onToggleTheme = {},
        )
    }
}
