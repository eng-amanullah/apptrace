package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState

/**
 * Dedicated settings panel for AppTrace WebView Toolkit (Capture toggles, cookie/telemetry cleanup,
 * snapshot exporting, and sandbox runners).
 */
@Composable
fun WebViewSettingsPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearCookiesConfirm by remember { mutableStateOf(false) }
    var showClearTelemetryConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "wv_set_capture") {
            CommonCard(title = "Telemetry & Capture", palette = palette) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(weight = 1f)) {
                        Text(
                            text = "Telemetry Capture",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = if (state.captureEnabled) "Actively recording WebView console, network, & DOM events" else "Telemetry capture is currently paused",
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.captureEnabled,
                        onCheckedChange = { onEvent(WebViewToolkitEvent.ToggleCapture) },
                    )
                }
            }
        }

        item(key = "wv_set_export_sandbox") {
            CommonCard(title = "Diagnostics & Testing", palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    CommonOutlinedButton(
                        text = "Copy Diagnostic JSON Snapshot",
                        icon = Icons.Rounded.ContentCopy,
                        palette = palette,
                        onClick = { onEvent(WebViewToolkitEvent.ExportSnapshot) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    CommonOutlinedButton(
                        text = "Open Interactive URL Sandbox",
                        icon = Icons.Rounded.Language,
                        palette = palette,
                        onClick = { onEvent(WebViewToolkitEvent.OpenSandbox) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item(key = "wv_set_cleanup") {
            CommonCard(title = "Cleanup & Maintenance", palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    CommonOutlinedButton(
                        text = "Clear Host Cookies & WebStorage",
                        icon = Icons.Rounded.Cookie,
                        palette = palette,
                        onClick = { showClearCookiesConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    CommonButton(
                        text = "Clear All WebView Telemetry Data",
                        icon = Icons.Rounded.CleaningServices,
                        palette = palette.copy(primary = palette.error, onPrimary = palette.error),
                        onClick = { showClearTelemetryConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showClearCookiesConfirm) {
        DeleteConfirmBottomSheet(
            title = "Clear Cookies & WebStorage?",
            message = "This will permanently purge all host app cookies, session storage, and local storage data for WebViews.",
            palette = palette,
            confirmLabel = "Clear Cookies",
            onConfirm = {
                showClearCookiesConfirm = false
                onEvent(WebViewToolkitEvent.ClearCookies)
            },
            onDismissRequest = { showClearCookiesConfirm = false },
        )
    }

    if (showClearTelemetryConfirm) {
        DeleteConfirmBottomSheet(
            title = "Clear Telemetry Data?",
            message = "This will clear recorded console logs, network events, DOM snapshots, and security findings.",
            palette = palette,
            confirmLabel = "Clear Telemetry",
            onConfirm = {
                showClearTelemetryConfirm = false
                onEvent(WebViewToolkitEvent.ClearTelemetry)
            },
            onDismissRequest = { showClearTelemetryConfirm = false },
        )
    }
}

@Preview(name = "WebViewSettingsPanel — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewSettingsPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewSettingsPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewSettingsPanel — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewSettingsPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewSettingsPanel(
            state = WebViewToolkitState(captureEnabled = false),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
