package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Uppercase compact section header matching AppTrace Device Studio styling.
 */
@Composable
fun WebViewSectionHeader(
    title: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = palette.onSurfaceVariant,
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Preview(name = "WebViewSectionHeader — Light", showBackground = true, widthDp = 360)
@Composable
private fun WebViewSectionHeaderLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewSectionHeader(
            title = "ACTIVE SESSIONS",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

@Preview(name = "WebViewSectionHeader — Dark", showBackground = true, widthDp = 360)
@Composable
private fun WebViewSectionHeaderDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewSectionHeader(
            title = "ACTIVE SESSIONS",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}
