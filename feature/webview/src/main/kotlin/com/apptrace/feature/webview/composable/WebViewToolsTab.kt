package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.webview.contract.WebViewToolSection
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import kotlinx.coroutines.launch

/**
 * Container tab grouping API Mocks, JS Bridge, Files & Permissions, Automation,
 * Compatibility, and Settings panels with top tab sliding / swiping support.
 * (Mock Site Studio commented out for now).
 */
@Composable
fun WebViewToolsTab(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
    onIntent: (InspectorIntent) -> Unit = {},
) {
    val sections = WebViewToolSection.entries
    val tabs = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_mocks), count = state.mockRules.size),
        // CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_mock_site)), // Commented out for now
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_js_bridge)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_files_permissions)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_automation)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_compat)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_tab_settings)),
    )

    val pagerState = rememberPagerState(
        initialPage = sections.indexOf(state.selectedToolSection).coerceAtLeast(0),
        pageCount = { sections.size },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.selectedToolSection) {
        val targetIdx = sections.indexOf(state.selectedToolSection)
        if (targetIdx >= 0 && pagerState.currentPage != targetIdx) {
            pagerState.animateScrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (sections.isNotEmpty()) {
            val target = sections[pagerState.currentPage]
            if (state.selectedToolSection != target) {
                onEvent(WebViewToolkitEvent.SelectToolSection(target))
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        CommonTabBar(
            tabs = tabs,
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
            when (sections[pageIdx]) {
                WebViewToolSection.MOCKS -> WebViewMocksTab(state = state, palette = palette, onEvent = onEvent)
                WebViewToolSection.JS_BRIDGE -> WebViewJsBridgePanel(state = state, palette = palette)
                WebViewToolSection.FILES_PERMISSIONS -> WebViewFilesPermissionsPanel(state = state, palette = palette)
                WebViewToolSection.AUTOMATION -> WebViewAutomationPanel(state = state, palette = palette, onEvent = onEvent)
                WebViewToolSection.COMPATIBILITY -> WebViewCompatibilityPanel(state = state, palette = palette, onEvent = onEvent)
                WebViewToolSection.SETTINGS -> WebViewSettingsPanel(state = state, palette = palette, onEvent = onEvent)
            }
        }
    }
}

@Preview(name = "WebViewToolsTab — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewToolsTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewToolsTab(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewToolsTab — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewToolsTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewToolsTab(
            state = WebViewToolkitState(selectedToolSection = WebViewToolSection.COMPATIBILITY),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
