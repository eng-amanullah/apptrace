package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
 * Inspector Storage panel displaying Cookies, localStorage, and sessionStorage entries.
 */
@Composable
fun WebViewStoragePanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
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
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (state.storageEntries.isEmpty()) {
                item(key = "wv_storage_empty") {
                    CommonEmptyState(
                        icon = Icons.Rounded.Storage,
                        title = stringResource(id = R.string.apptrace_wv_insp_storage),
                        subtitle = stringResource(id = R.string.apptrace_wv_empty_storage),
                        palette = palette,
                    )
                }
            } else {
                itemsIndexed(
                    items = state.storageEntries,
                    key = { index, item -> "${item.id}_$index" },
                ) { _, entry ->
                    CommonCard(palette = palette) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.padding(all = 10.dp),
                        ) {
                            CommonBadge(
                                text = entry.type.name,
                                contentColor = palette.primary,
                                containerColor = palette.surfaceContainerLow,
                                borderColor = palette.primary.copy(alpha = 0.25f),
                                fontSize = 9.sp,
                            )
                            Text(
                                text = entry.key,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                            )
                            Text(
                                text = entry.value,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewStoragePanel — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewStoragePanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewStoragePanel(
            state = WebViewToolkitState(
                storageEntries = listOf(
                    WebViewStorageEntry("s1", "wv_1", WebViewStorageType.COOKIE, "session_id", "abc123"),
                    WebViewStorageEntry("s2", "wv_1", WebViewStorageType.LOCAL_STORAGE, "theme", "light"),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewStoragePanel — Dark", showBackground = true, widthDp = 390, heightDp = 500)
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
