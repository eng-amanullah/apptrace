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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolSection
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSession

/**
 * Stitch-aligned WebView Toolkit Dashboard displaying live KPIs, quick actions,
 * optional Mock Website Studio entry card, and recent sessions.
 */
@Composable
fun WebViewDashboardTab(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "wv_dash_kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    WebViewMetricCard(
                        label = stringResource(id = R.string.apptrace_wv_active_sessions),
                        value = state.sessions.count { it.isActive }.toString(),
                        icon = Icons.Rounded.Public,
                        tint = palette.primary,
                        palette = palette,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    WebViewMetricCard(
                        label = stringResource(id = R.string.apptrace_wv_console_errors),
                        value = state.consoleErrorCount.toString(),
                        icon = Icons.Rounded.BugReport,
                        tint = palette.error,
                        palette = palette,
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    WebViewMetricCard(
                        label = stringResource(id = R.string.apptrace_wv_network_requests),
                        value = state.networkEvents.size.toString(),
                        icon = Icons.Rounded.Http,
                        tint = palette.info,
                        palette = palette,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    WebViewMetricCard(
                        label = stringResource(id = R.string.apptrace_wv_mocked_hits),
                        value = state.mockHistory.size.toString(),
                        icon = Icons.Rounded.Tune,
                        tint = palette.success,
                        palette = palette,
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
            }
        }

        item(key = "wv_dash_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                WebViewSectionHeader(
                    title = stringResource(id = R.string.apptrace_wv_quick_actions),
                    palette = palette,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    CommonButton(
                        text = stringResource(id = R.string.apptrace_wv_scan_hierarchy),
                        icon = Icons.Rounded.Radar,
                        palette = palette,
                        onClick = { onEvent(WebViewToolkitEvent.ScanHierarchy) },
                        modifier = Modifier.weight(weight = 1f),
                    )
                    CommonOutlinedButton(
                        text = stringResource(id = R.string.apptrace_wv_create_sandbox),
                        icon = Icons.Rounded.PlayArrow,
                        palette = palette,
                        onClick = { onEvent(WebViewToolkitEvent.OpenSandbox) },
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    CommonOutlinedButton(
                        text = stringResource(id = R.string.apptrace_wv_compatibility),
                        icon = Icons.Rounded.Layers,
                        palette = palette,
                        onClick = {
                            onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.COMPATIBILITY))
                            onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.TOOLS))
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                    CommonOutlinedButton(
                        text = stringResource(id = R.string.apptrace_wv_automation),
                        icon = Icons.Rounded.Security,
                        palette = palette,
                        onClick = {
                            onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.AUTOMATION))
                            onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.TOOLS))
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
            }
        }

        item(key = "wv_dash_studio_card") {
            CommonCard(
                title = stringResource(id = R.string.apptrace_wv_mock_studio_card_title),
                palette = palette,
                trailing = {
                    CommonBadge(
                        text = if (state.isMockStudioInstalled) "OPTIONAL · READY" else "NOT INSTALLED",
                        contentColor = if (state.isMockStudioInstalled) palette.success else palette.onSurfaceVariant,
                        containerColor = if (state.isMockStudioInstalled) palette.successSoft else palette.surfaceContainer,
                        borderColor = (if (state.isMockStudioInstalled) palette.success else palette.outlineVariant).copy(alpha = 0.4f),
                        fontSize = 9.sp,
                    )
                },
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(
                            id = if (state.isMockStudioInstalled) {
                                R.string.apptrace_wv_mock_studio_available
                            } else {
                                R.string.apptrace_wv_mock_studio_unavailable
                            },
                        ),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = palette.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CommonButton(
                            text = stringResource(id = R.string.apptrace_wv_open_mock_studio),
                            icon = Icons.Rounded.Web,
                            enabled = state.isMockStudioInstalled,
                            palette = palette,
                            onClick = { onEvent(WebViewToolkitEvent.OpenMockStudio) },
                        )
                    }
                }
            }
        }

        item(key = "wv_dash_recent_header") {
            WebViewSectionHeader(
                title = stringResource(id = R.string.apptrace_wv_recent_sessions),
                palette = palette,
                trailing = {
                    Text(
                        text = "${state.sessions.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                },
            )
        }

        if (state.sessions.isEmpty()) {
            item(key = "wv_dash_empty") {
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

@Preview(name = "WebViewDashboardTab — Light", showBackground = true, widthDp = 390, heightDp = 720)
@Composable
private fun WebViewDashboardTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewDashboardTab(
            state = WebViewToolkitState(
                isMockStudioInstalled = true,
                sessions = listOf(
                    WebViewSession(
                        id = "wv_1",
                        label = "Sample Checkout",
                        mode = WebViewRegistrationMode.MANAGED,
                        currentUrl = "https://example.com/checkout",
                        webViewVersion = "131.0.6778",
                    ),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewDashboardTab — Dark", showBackground = true, widthDp = 390, heightDp = 720)
@Composable
private fun WebViewDashboardTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewDashboardTab(
            state = WebViewToolkitState(isMockStudioInstalled = false),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
