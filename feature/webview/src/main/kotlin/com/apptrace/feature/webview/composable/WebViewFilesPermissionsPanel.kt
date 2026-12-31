package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewFileEvent
import com.apptrace.feature.webview.model.WebViewPermissionEvent

/**
 * Displays recorded WebView file chooser, download, and permission request events.
 */
@Composable
fun WebViewFilesPermissionsPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (state.permissionEvents.isEmpty() && state.fileEvents.isEmpty()) {
            item(key = "wv_files_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = stringResource(id = R.string.apptrace_wv_files_permissions),
                    subtitle = stringResource(id = R.string.apptrace_wv_files_empty),
                    palette = palette,
                )
            }
        }
        itemsIndexed(
            items = state.permissionEvents,
            key = { index, item -> "perm_${item.id}_$index" },
        ) { _, perm ->
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.padding(all = 10.dp),
                ) {
                    Text(
                        text = "PERMISSION · ${perm.decision}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = palette.warning,
                    )
                    Text(
                        text = "${perm.origin}\n${perm.resources.joinToString()}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }
        itemsIndexed(
            items = state.fileEvents,
            key = { index, item -> "file_${item.id}_$index" },
        ) { _, file ->
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.padding(all = 10.dp),
                ) {
                    Text(
                        text = "${file.kind} · ${file.status}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = palette.info,
                    )
                    Text(
                        text = file.detail,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurface,
                    )
                }
            }
        }
    }
}

@Preview(name = "WebViewFilesPermissionsPanel — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewFilesPermissionsPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewFilesPermissionsPanel(
            state = WebViewToolkitState(
                permissionEvents = listOf(WebViewPermissionEvent("p1", "wv_1", "https://example.com", listOf("VIDEO_CAPTURE"), "DENIED_BY_DEFAULT")),
                fileEvents = listOf(WebViewFileEvent("f1", "wv_1", "DOWNLOAD", "https://example.com/report.pdf (24KB)", "application/pdf")),
            ),
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "WebViewFilesPermissionsPanel — Dark", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewFilesPermissionsPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewFilesPermissionsPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
        )
    }
}
