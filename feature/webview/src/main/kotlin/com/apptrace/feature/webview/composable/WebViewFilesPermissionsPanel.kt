package com.apptrace.feature.webview.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewFileEvent
import com.apptrace.feature.webview.model.WebViewPermissionEvent

/**
 * Stitch-aligned File Chooser & Permission testing panel matching HTML Spec 11.
 */
@Composable
fun WebViewFilesPermissionsPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // 1. File Chooser & Downloads Section
        item(key = "wv_file_chooser_sec") {
            CommonCard(title = "File Chooser & Downloads", palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(weight = 1f)) {
                            Text(
                                text = "onShowFileChooser",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Accepts: application/pdf, image/* · Multi-select",
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        CommonBadge(
                            text = "READY",
                            contentColor = palette.success,
                            containerColor = palette.successSoft,
                            borderColor = palette.success.copy(alpha = 0.4f),
                            fontSize = 9.sp,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CommonButton(
                            text = "Test Multi-Upload",
                            palette = palette,
                            onClick = {},
                            modifier = Modifier.weight(weight = 1f),
                        )
                        CommonOutlinedButton(
                            text = "Test Download",
                            palette = palette,
                            onClick = {},
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }
                    Text(
                        text = "Last callback: 2 PDFs (1.4 MB) resolved via ValueCallback",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }

        // 2. Permission Simulation Section
        item(key = "wv_perm_sim_sec") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "WebView Permission Simulation",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        modifier = Modifier.padding(all = 12.dp),
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))

                    // Row 1: Camera & Microphone
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(weight = 1f)) {
                            Text(text = "Camera & Microphone", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                            Text(text = "onPermissionRequest (WebRTC)", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier
                                .background(color = palette.surfaceContainerLow, shape = RoundedCornerShape(percent = 50))
                                .padding(all = 2.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = palette.success,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(text = "Grant", fontSize = 10.sp, color = palette.onPrimary)
                            }
                            Text(
                                text = "Deny",
                                fontSize = 10.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))

                    // Row 2: Geolocation
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(weight = 1f)) {
                            Text(text = "Geolocation", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                            Text(text = "onGeolocationPermissionsShowPrompt", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier
                                .background(color = palette.surfaceContainerLow, shape = RoundedCornerShape(percent = 50))
                                .padding(all = 2.dp),
                        ) {
                            Text(
                                text = "Grant",
                                fontSize = 10.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = palette.error,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(text = "Deny", fontSize = 10.sp, color = palette.onPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Recorded History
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

@Preview(name = "WebViewFilesPermissionsPanel — Light", showBackground = true, widthDp = 390, heightDp = 640)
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

@Preview(name = "WebViewFilesPermissionsPanel — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewFilesPermissionsPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewFilesPermissionsPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
        )
    }
}
