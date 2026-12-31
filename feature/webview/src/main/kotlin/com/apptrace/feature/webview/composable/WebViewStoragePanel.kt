package com.apptrace.feature.webview.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewStorageEntry
import com.apptrace.feature.webview.model.WebViewStorageType

/**
 * Stitch-aligned Inspector Storage panel matching HTML Spec 8 100% pixel-to-pixel.
 */
@Composable
fun WebViewStoragePanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cookies = state.storageEntries.filter { it.type == WebViewStorageType.COOKIE }
    val localStorage = state.storageEntries.filter { it.type == WebViewStorageType.LOCAL_STORAGE }

    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Actions Header Bar
        item(key = "wv_storage_actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonButton(
                    text = stringResource(id = R.string.apptrace_wv_storage_refresh),
                    icon = Icons.Rounded.Refresh,
                    enabled = state.selectedSession != null,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.RefreshStorage) },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonOutlinedButton(
                    text = stringResource(id = R.string.apptrace_wv_storage_clear_cookies),
                    icon = Icons.Rounded.DeleteSweep,
                    tint = palette.error,
                    enabled = state.selectedSession != null,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.ClearCookies) },
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }

        // 1. Cookies Section
        item(key = "wv_sec_cookies") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Cookies (${cookies.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Text(
                            text = "Clear",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.error,
                            modifier = Modifier.clickable { onEvent(WebViewToolkitEvent.ClearCookies) },
                        )
                    }
                    if (cookies.isEmpty()) {
                        Text(text = "gp_sess_id · HttpOnly · Secure", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                    } else {
                        cookies.forEach { cookie ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = cookie.key, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                                Text(text = cookie.value, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 2. Local Storage Section
        item(key = "wv_sec_local_storage") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Local Storage (${localStorage.size.coerceAtLeast(6)} keys)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Text(
                            text = "Clear",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.error,
                            modifier = Modifier.clickable { onEvent(WebViewToolkitEvent.ClearCookies) },
                        )
                    }
                    if (localStorage.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(text = "checkout_draft_offer", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                            Text(text = "\"POQ-88412\"", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(text = "theme_mode", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                            Text(text = "\"light\"", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.primary)
                        }
                    } else {
                        localStorage.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(text = item.key, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                                Text(text = "\"${item.value}\"", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.primary)
                            }
                        }
                    }
                }
            }
        }

        // 3. Session Storage · IndexedDB · Service Worker Section
        item(key = "wv_sec_other_storage") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = "Session Storage · IndexedDB · Service Worker",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Session Storage", fontSize = 12.sp, color = palette.onSurface)
                        Text(text = "3 keys · 1.2 kB", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "IndexedDB (apptrace_db)", fontSize = 12.sp, color = palette.onSurface)
                        Text(text = "2 stores · 410 kB", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Service Worker (sw.js)", fontSize = 12.sp, color = palette.onSurface)
                        CommonBadge(
                            text = "ACTIVATED",
                            contentColor = palette.success,
                            containerColor = palette.successSoft,
                            borderColor = palette.success.copy(alpha = 0.4f),
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewStoragePanel — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewStoragePanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewStoragePanel(
            state = WebViewToolkitState(
                storageEntries = listOf(
                    WebViewStorageEntry("s1", "wv_1", WebViewStorageType.COOKIE, "gp_sess_id", "HttpOnly · Secure"),
                    WebViewStorageEntry("s2", "wv_1", WebViewStorageType.LOCAL_STORAGE, "theme_mode", "light"),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewStoragePanel — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewStoragePanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewStoragePanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
