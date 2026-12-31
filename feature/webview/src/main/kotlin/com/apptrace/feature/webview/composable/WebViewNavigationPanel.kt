package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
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
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewNavigationEvent

/**
 * Inspector Navigation History panel listing lifecycle transitions for the selected WebView.
 */
@Composable
fun WebViewNavigationPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val sessionId = state.selectedSession?.id
    val events = if (sessionId != null) {
        state.navigationEvents.filter { it.sessionId == sessionId }
    } else {
        state.navigationEvents
    }
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (events.isEmpty()) {
            item(key = "wv_nav_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.History,
                    title = stringResource(id = R.string.apptrace_wv_insp_nav),
                    subtitle = stringResource(id = R.string.apptrace_wv_empty_nav),
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = events,
                key = { index, item -> "${item.id}_$index" },
            ) { _, item ->
                CommonCard(palette = palette) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 10.dp),
                    ) {
                        Text(
                            text = "${item.eventType}${item.durationMs?.let { " · ${it}ms" }.orEmpty()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = palette.primary,
                        )
                        Text(
                            text = item.url,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.statusNote.isNotBlank()) {
                            Text(
                                text = item.statusNote,
                                fontSize = 10.sp,
                                color = palette.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewNavigationPanel — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewNavigationPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewNavigationPanel(
            state = WebViewToolkitState(
                navigationEvents = listOf(
                    WebViewNavigationEvent("nv1", "wv_1", "PAGE_FINISHED", "https://example.com", durationMs = 420),
                ),
            ),
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "WebViewNavigationPanel — Dark", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewNavigationPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewNavigationPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
        )
    }
}
