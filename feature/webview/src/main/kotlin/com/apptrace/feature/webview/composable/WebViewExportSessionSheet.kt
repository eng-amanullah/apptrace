package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Stitch Screen 25 export bottom sheet providing HAR Trace, Console JSON, and cURL Bundle actions.
 */
@Composable
fun WebViewExportSessionSheet(
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    onExportHar: () -> Unit,
    onExportConsoleJson: () -> Unit,
    onExportCurlBundle: () -> Unit,
) {
    CommonBottomSheet(
        title = "Export & Share Session",
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonOutlinedButton(
                    text = "HAR Trace",
                    palette = palette,
                    onClick = {
                        onExportHar()
                        onDismissRequest()
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonOutlinedButton(
                    text = "Console JSON",
                    palette = palette,
                    onClick = {
                        onExportConsoleJson()
                        onDismissRequest()
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonOutlinedButton(
                    text = "cURL Bundle",
                    palette = palette,
                    onClick = {
                        onExportCurlBundle()
                        onDismissRequest()
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }
    }
}

@Preview(name = "WebViewExportSessionSheet — Light", showBackground = true, widthDp = 390, heightDp = 220)
@Composable
private fun WebViewExportSessionSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewExportSessionSheet(
            palette = LocalAppTracePalette.current,
            onDismissRequest = {},
            onExportHar = {},
            onExportConsoleJson = {},
            onExportCurlBundle = {},
        )
    }
}
