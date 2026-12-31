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
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Tune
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
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewNetworkEvent

/**
 * Inspector Network panel showing captured `shouldInterceptRequest` and JS-hook calls
 * with honest POST-body limitation notice and one-tap Mock creation.
 */
@Composable
fun WebViewNetworkPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sessionId = state.selectedSession?.id
    val events = if (sessionId != null) {
        state.networkEvents.filter { it.sessionId == sessionId }
    } else {
        state.networkEvents
    }

    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "wv_net_note") {
            CommonCard(palette = palette) {
                Text(
                    text = stringResource(id = R.string.apptrace_wv_network_limitation),
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(all = 10.dp),
                )
            }
        }
        if (events.isEmpty()) {
            item(key = "wv_net_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Http,
                    title = stringResource(id = R.string.apptrace_wv_insp_network),
                    subtitle = stringResource(id = R.string.apptrace_wv_empty_network),
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = events,
                key = { index, item -> "${item.id}_$index" },
            ) { _, req ->
                val methodTint = palette.methodColor(req.method)
                CommonCard(palette = palette) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(all = 10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonBadge(
                                text = req.method,
                                contentColor = methodTint,
                                containerColor = methodTint.copy(alpha = 0.12f),
                                borderColor = methodTint.copy(alpha = 0.35f),
                                fontSize = 10.sp,
                            )
                            if (req.statusCode != null) {
                                CommonBadge(
                                    text = req.statusCode.toString(),
                                    contentColor = if (req.statusCode in 200..299) palette.success else palette.error,
                                    containerColor = palette.surfaceContainer,
                                    borderColor = palette.outlineVariant,
                                    fontSize = 10.sp,
                                )
                            }
                            if (req.isMocked) {
                                CommonBadge(
                                    text = stringResource(id = R.string.apptrace_wv_badge_mocked),
                                    contentColor = palette.info,
                                    containerColor = palette.infoSoft,
                                    borderColor = palette.info.copy(alpha = 0.4f),
                                    fontSize = 9.sp,
                                )
                            }
                            Text(
                                text = req.source,
                                fontSize = 10.sp,
                                color = palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                        Text(
                            text = req.url,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = req.requestBodyNote,
                                fontSize = 10.sp,
                                color = palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(weight = 1f),
                            )
                            CommonOutlinedButton(
                                text = "Mock",
                                icon = Icons.Rounded.Tune,
                                palette = palette,
                                onClick = { onEvent(WebViewToolkitEvent.MockFromNetworkEvent(req.url, req.method)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewNetworkPanel — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewNetworkPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewNetworkPanel(
            state = WebViewToolkitState(
                networkEvents = listOf(
                    WebViewNetworkEvent(
                        id = "n1",
                        sessionId = "wv_1",
                        method = "GET",
                        url = "https://api.example.com/v1/profile",
                        statusCode = 200,
                        isMocked = true,
                    ),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewNetworkPanel — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewNetworkPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewNetworkPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
