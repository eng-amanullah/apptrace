package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewJsBridgeEvent

/**
 * Inspector panel showing origin-validated WebMessage and explicit JS bridge events.
 */
@Composable
fun WebViewJsBridgePanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "wv_bridge_note") {
            CommonCard(palette = palette) {
                Text(
                    text = stringResource(id = R.string.apptrace_wv_bridge_note),
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(all = 10.dp),
                )
            }
        }
        if (state.bridgeEvents.isEmpty()) {
            item(key = "wv_bridge_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Hub,
                    title = stringResource(id = R.string.apptrace_wv_js_bridge),
                    subtitle = stringResource(id = R.string.apptrace_wv_bridge_empty),
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = state.bridgeEvents,
                key = { index, item -> "${item.id}_$index" },
            ) { _, ev ->
                CommonCard(palette = palette) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CommonBadge(
                                text = ev.direction,
                                contentColor = if (ev.allowed) palette.info else palette.error,
                                containerColor = if (ev.allowed) palette.infoSoft else palette.errorSoft,
                                borderColor = (if (ev.allowed) palette.info else palette.error).copy(alpha = 0.4f),
                                fontSize = 9.sp,
                            )
                            Text(
                                text = ev.channelName,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                            )
                        }
                        if (ev.origin.isNotBlank()) {
                            Text(
                                text = "Origin: ${ev.origin}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        if (ev.payloadPreview.isNotBlank()) {
                            Text(
                                text = ev.payloadPreview,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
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

@Preview(name = "WebViewJsBridgePanel — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewJsBridgePanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewJsBridgePanel(
            state = WebViewToolkitState(
                bridgeEvents = listOf(
                    WebViewJsBridgeEvent("b1", "wv_1", "AppBridge", "JS→NATIVE", "https://app.example.com", "{\"action\":\"ready\"}"),
                ),
            ),
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "WebViewJsBridgePanel — Dark", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewJsBridgePanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewJsBridgePanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
        )
    }
}
