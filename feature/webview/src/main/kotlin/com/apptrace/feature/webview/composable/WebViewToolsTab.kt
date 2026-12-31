package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import com.apptrace.feature.webview.contract.WebViewToolSection
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState

/**
 * Container tab grouping JS Bridge, Files & Permissions, Automation, and Compatibility panels.
 */
@Composable
fun WebViewToolsTab(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_js_bridge)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_files_permissions)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_automation)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_wv_compatibility)),
    )
    Column(modifier = modifier.fillMaxSize()) {
        CommonTabBar(
            tabs = tabs,
            selectedIndex = state.selectedToolSection.ordinal,
            palette = palette,
            onTabSelected = { idx ->
                onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.entries[idx]))
            },
        )
        when (state.selectedToolSection) {
            WebViewToolSection.JS_BRIDGE -> WebViewJsBridgePanel(state = state, palette = palette)
            WebViewToolSection.FILES_PERMISSIONS -> WebViewFilesPermissionsPanel(state = state, palette = palette)
            WebViewToolSection.AUTOMATION -> WebViewAutomationPanel(state = state, palette = palette, onEvent = onEvent)
            WebViewToolSection.COMPATIBILITY -> WebViewCompatibilityPanel(state = state, palette = palette, onEvent = onEvent)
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
