package com.apptrace.feature.curl.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Preview(name = "CurlScreen — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun CurlScreenPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlScreen(palette = LocalAppTracePalette.current)
    }
}
