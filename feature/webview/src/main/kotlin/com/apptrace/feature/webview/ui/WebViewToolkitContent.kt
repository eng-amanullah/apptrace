package com.apptrace.feature.webview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.composable.WebViewDashboardTab
import com.apptrace.feature.webview.composable.WebViewDiscoveryTab
import com.apptrace.feature.webview.composable.WebViewInspectorTabContent
import com.apptrace.feature.webview.composable.WebViewMockRuleEditorSheet
import com.apptrace.feature.webview.composable.WebViewMocksTab
import com.apptrace.feature.webview.composable.WebViewSandboxSheet
import com.apptrace.feature.webview.composable.WebViewSessionDetailSheet
import com.apptrace.feature.webview.composable.WebViewToolsTab
import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import kotlinx.coroutines.launch

/**
 * Stateless UI shell for AppTrace WebView Toolkit, cleanly separated from ViewModel state.
 * Supports swiping / sliding to change top tabs via [HorizontalPager].
 */
@Composable
fun WebViewToolkitContent(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mainTabs = WebViewMainTab.entries
    val tabs = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_dashboard)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_discovery), count = state.sessions.size),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_inspector)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_mocks), count = state.mockRules.size),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_tools)),
    )

    val pagerState = rememberPagerState(
        initialPage = state.selectedMainTab.ordinal,
        pageCount = { mainTabs.size },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.selectedMainTab) {
        if (pagerState.currentPage != state.selectedMainTab.ordinal) {
            pagerState.animateScrollToPage(state.selectedMainTab.ordinal)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val target = mainTabs[pagerState.currentPage]
        if (state.selectedMainTab != target) {
            onEvent(WebViewToolkitEvent.SelectMainTab(target))
        }
    }

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_wv_title),
        palette = palette,
        showTopBar = false,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background)
                .padding(paddingValues = innerPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(
                        id = if (state.captureEnabled) R.string.apptrace_wv_capture_active else R.string.apptrace_wv_capture_paused,
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.captureEnabled) palette.success else palette.warning,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onEvent(WebViewToolkitEvent.ToggleCapture) }) {
                        Icon(
                            imageVector = if (state.captureEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                id = if (state.captureEnabled) R.string.apptrace_wv_pause else R.string.apptrace_wv_resume,
                            ),
                            tint = palette.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onEvent(WebViewToolkitEvent.ExportSnapshot) }) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(id = R.string.apptrace_wv_export),
                            tint = palette.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onEvent(WebViewToolkitEvent.ClearTelemetry) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(id = R.string.apptrace_wv_clear_all),
                            tint = palette.onSurfaceVariant,
                        )
                    }
                }
            }
            CommonTabBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { idx ->
                    scope.launch { pagerState.animateScrollToPage(idx) }
                },
            )
            if (!state.statusBanner.isNullOrBlank()) {
                Surface(
                    color = palette.primaryTint,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = state.statusBanner,
                            fontSize = 11.sp,
                            color = palette.primary,
                            modifier = Modifier.weight(weight = 1f),
                        )
                        Text(
                            text = "OK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
            HorizontalPager(
                state = pagerState,
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { pageIdx ->
                when (mainTabs[pageIdx]) {
                    WebViewMainTab.DASHBOARD -> WebViewDashboardTab(state = state, palette = palette, onEvent = onEvent)
                    WebViewMainTab.DISCOVERY -> WebViewDiscoveryTab(state = state, palette = palette, onEvent = onEvent)
                    WebViewMainTab.INSPECTOR -> WebViewInspectorTabContent(state = state, palette = palette, onEvent = onEvent)
                    WebViewMainTab.MOCKS -> WebViewMocksTab(state = state, palette = palette, onEvent = onEvent)
                    WebViewMainTab.TOOLS -> WebViewToolsTab(state = state, palette = palette, onEvent = onEvent)
                }
            }
        }
    }

    if (state.showSessionDetail) {
        state.selectedSession?.let { session ->
            WebViewSessionDetailSheet(
                session = session,
                palette = palette,
                onEvent = onEvent,
                onDismiss = { onEvent(WebViewToolkitEvent.DismissSessionDetails) },
            )
        }
    }
    if (state.showMockEditor) {
        WebViewMockRuleEditorSheet(
            palette = palette,
            onEvent = onEvent,
            onDismiss = { onEvent(WebViewToolkitEvent.HideMockEditor) },
        )
    }
    if (state.showSandboxSheet) {
        WebViewSandboxSheet(
            url = state.sandboxUrl,
            palette = palette,
            onEvent = onEvent,
            onDismiss = { onEvent(WebViewToolkitEvent.CloseSandbox) },
        )
    }
}

@Preview(name = "WebViewToolkitContent — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun WebViewToolkitContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewToolkitContent(
            state = WebViewToolkitState(isMockStudioInstalled = true),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewToolkitContent — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun WebViewToolkitContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewToolkitContent(
            state = WebViewToolkitState(selectedMainTab = WebViewMainTab.INSPECTOR),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
