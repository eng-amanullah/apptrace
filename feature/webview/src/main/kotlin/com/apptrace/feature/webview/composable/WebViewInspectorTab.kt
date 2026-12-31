package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewInspectorTab
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import kotlinx.coroutines.launch

/**
 * Multi-tab WebView Inspector hosting Overview, Console, Network, Elements,
 * Storage, Security, Performance, and Navigation sub-panels with top tab sliding / swiping support.
 */
@Composable
fun WebViewInspectorTabContent(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val subTabs = WebViewInspectorTab.entries
    val tabItems = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_overview)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_console), count = state.consoleEntries.size),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_network), count = state.networkEvents.size),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_elements)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_storage)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_security)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_perf)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_insp_nav)),
    )

    val pagerState = rememberPagerState(
        initialPage = subTabs.indexOf(state.selectedInspectorTab).coerceAtLeast(0),
        pageCount = { subTabs.size },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.selectedInspectorTab) {
        val targetIdx = subTabs.indexOf(state.selectedInspectorTab)
        if (targetIdx >= 0 && pagerState.currentPage != targetIdx) {
            pagerState.animateScrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (subTabs.isNotEmpty()) {
            val target = subTabs[pagerState.currentPage]
            if (state.selectedInspectorTab != target) {
                onEvent(WebViewToolkitEvent.SelectInspectorTab(target))
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        CommonTabBar(
            tabs = tabItems,
            selectedIndex = pagerState.currentPage,
            palette = palette,
            onTabSelected = { idx ->
                scope.launch {
                    pagerState.animateScrollToPage(idx)
                }
            },
        )
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxSize(),
        ) { pageIdx ->
            when (subTabs[pageIdx]) {
                WebViewInspectorTab.OVERVIEW -> {
                    val session = state.selectedSession
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(state = rememberScrollState())
                            .padding(all = 12.dp),
                    ) {
                        if (session == null) {
                            Text(
                                text = stringResource(id = R.string.apptrace_wv_no_sessions_subtitle),
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                        } else {
                            CommonCard(title = session.label, palette = palette) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(all = 12.dp),
                                ) {
                                    Text(text = "URL: ${session.currentUrl}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                                    Text(text = "Title: ${session.title.ifBlank { "—" }}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                                    Text(text = "Mode: ${session.mode.name} · Attached: ${session.isAttached}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                                    Text(text = "JS: ${session.javaScriptEnabled} · DOM Storage: ${session.domStorageEnabled}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                                    Text(text = "FileAccess: ${session.allowFileAccess} · ContentAccess: ${session.allowContentAccess}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                                    Text(text = "Provider: ${session.webViewPackage} ${session.webViewVersion}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                WebViewInspectorTab.CONSOLE -> WebViewConsolePanel(state, palette, onEvent)
                WebViewInspectorTab.NETWORK -> WebViewNetworkPanel(state, palette, onEvent)
                WebViewInspectorTab.ELEMENTS -> WebViewElementsPanel(state, palette, onEvent)
                WebViewInspectorTab.STORAGE -> WebViewStoragePanel(state, palette, onEvent)
                WebViewInspectorTab.SECURITY -> WebViewSecurityPanel(state, palette, onEvent)
                WebViewInspectorTab.PERF -> WebViewPerformancePanel(state, palette, onEvent)
                WebViewInspectorTab.NAVIGATION -> WebViewNavigationPanel(state, palette)
            }
        }
    }
}

@Preview(name = "WebViewInspectorTabContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewInspectorTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewInspectorTabContent(
            state = WebViewToolkitState(selectedInspectorTab = WebViewInspectorTab.CONSOLE),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewInspectorTabContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewInspectorTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewInspectorTabContent(
            state = WebViewToolkitState(selectedInspectorTab = WebViewInspectorTab.SECURITY),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
