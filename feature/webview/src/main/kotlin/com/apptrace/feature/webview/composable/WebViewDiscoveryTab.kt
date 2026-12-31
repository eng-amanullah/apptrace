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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSession

/**
 * Discovery & Registration tab listing managed, registered, and discovered WebViews.
 */
@Composable
fun WebViewDiscoveryTab(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "wv_disc_note") {
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_wv_discovery_note),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = palette.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        CommonButton(
                            text = stringResource(id = R.string.apptrace_wv_scan_hierarchy),
                            icon = Icons.Rounded.Radar,
                            palette = palette,
                            onClick = { onEvent(WebViewToolkitEvent.ScanHierarchy) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (state.sessions.isEmpty()) {
            item(key = "wv_disc_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Public,
                    title = stringResource(id = R.string.apptrace_wv_no_sessions_title),
                    subtitle = stringResource(id = R.string.apptrace_wv_no_sessions_subtitle),
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = state.sessions,
                key = { index, item -> "${item.id}_$index" },
            ) { _, session ->
                WebViewSessionCard(
                    session = session,
                    selected = session.id == state.selectedSession?.id,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.SelectSession(session.id, openDetails = true)) },
                )
            }
        }
    }
}

@Preview(name = "WebViewDiscoveryTab — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewDiscoveryTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewDiscoveryTab(
            state = WebViewToolkitState(
                sessions = listOf(
                    WebViewSession(
                        id = "wv_1",
                        label = "Discovered WebView 1",
                        mode = WebViewRegistrationMode.DISCOVERED,
                        currentUrl = "https://example.com",
                    ),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewDiscoveryTab — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewDiscoveryTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewDiscoveryTab(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
