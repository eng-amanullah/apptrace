package com.apptrace.feature.webview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.webview.composable.WebViewDashboardTab
import com.apptrace.feature.webview.composable.WebViewDiscoveryTab
import com.apptrace.feature.webview.composable.WebViewInspectorTabContent
import com.apptrace.feature.webview.composable.WebViewMockRuleEditorSheet
import com.apptrace.feature.webview.composable.WebViewSandboxSheet
import com.apptrace.feature.webview.composable.WebViewSessionDetailSheet
import com.apptrace.feature.webview.composable.WebViewToolsTab
import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState

@Composable
private fun WebViewBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.primary else palette.onSurfaceVariant,
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) palette.primary else palette.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Stateless UI shell for AppTrace WebView Toolkit with EXACTLY 4 primary bottom navigation tabs
 * (Dashboard, Discovery, Inspector, Tools) matching Stitch HTML specification 100% pixel-to-pixel.
 */
@Composable
fun WebViewToolkitContent(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
    searchQuery: String = "",
    onIntent: (InspectorIntent) -> Unit = {},
) {
    var showClearTelemetryConfirm by remember { mutableStateOf(false) }

    val filteredSessions = remember(state.sessions, searchQuery) {
        if (searchQuery.isBlank()) state.sessions
        else state.sessions.filter {
            it.label.containsIgnoreCase(searchQuery) || it.currentUrl.containsIgnoreCase(searchQuery) || it.title.containsIgnoreCase(searchQuery)
        }
    }
    val filteredConsole = remember(state.consoleEntries, searchQuery) {
        if (searchQuery.isBlank()) state.consoleEntries
        else state.consoleEntries.filter { it.message.containsIgnoreCase(searchQuery) }
    }
    val filteredNetwork = remember(state.networkEvents, searchQuery) {
        if (searchQuery.isBlank()) state.networkEvents
        else state.networkEvents.filter { it.url.containsIgnoreCase(searchQuery) || it.method.containsIgnoreCase(searchQuery) }
    }
    val filteredRules = remember(state.mockRules, searchQuery) {
        if (searchQuery.isBlank()) state.mockRules
        else state.mockRules.filter { it.pathPattern.containsIgnoreCase(searchQuery) || it.method.containsIgnoreCase(searchQuery) }
    }

    val filteredState = state.copy(
        sessions = filteredSessions,
        consoleEntries = filteredConsole,
        networkEvents = filteredNetwork,
        mockRules = filteredRules,
    )

    val mainTabs = WebViewMainTab.entries

    val pagerState = rememberPagerState(
        initialPage = mainTabs.indexOf(state.selectedMainTab).coerceAtLeast(0),
        pageCount = { mainTabs.size },
    )

    LaunchedEffect(state.selectedMainTab) {
        val targetIdx = mainTabs.indexOf(state.selectedMainTab)
        if (targetIdx >= 0 && pagerState.currentPage != targetIdx) {
            pagerState.animateScrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (mainTabs.isNotEmpty()) {
            val target = mainTabs[pagerState.currentPage]
            if (state.selectedMainTab != target) {
                onEvent(WebViewToolkitEvent.SelectMainTab(target))
            }
        }
    }

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_wv_title),
        palette = palette,
        showTopBar = false,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surface)
                    .windowInsetsPadding(insets = WindowInsets.navigationBars.union(insets = WindowInsets.ime)),
            ) {
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth()) {
                    mainTabs.forEach { tab ->
                        val label = when (tab) {
                            WebViewMainTab.DASHBOARD -> stringResource(id = R.string.apptrace_wv_tab_dashboard)
                            WebViewMainTab.DISCOVERY -> stringResource(id = R.string.apptrace_wv_tab_discovery)
                            WebViewMainTab.INSPECTOR -> stringResource(id = R.string.apptrace_wv_tab_inspector)
                            WebViewMainTab.TOOLS -> stringResource(id = R.string.apptrace_wv_tab_tools)
                        }
                        val icon = when (tab) {
                            WebViewMainTab.DASHBOARD -> Icons.Rounded.Dashboard
                            WebViewMainTab.DISCOVERY -> Icons.Rounded.Radar
                            WebViewMainTab.INSPECTOR -> Icons.Rounded.Web
                            WebViewMainTab.TOOLS -> Icons.Rounded.Build
                        }
                        WebViewBottomNavItem(
                            label = label,
                            icon = icon,
                            selected = state.selectedMainTab == tab,
                            palette = palette,
                            onClick = { onEvent(WebViewToolkitEvent.SelectMainTab(tab)) },
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background)
                .padding(paddingValues = innerPadding),
        ) {
            if (!filteredState.statusBanner.isNullOrBlank()) {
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
                            text = filteredState.statusBanner,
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
                userScrollEnabled = false,
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { pageIdx ->
                when (mainTabs[pageIdx]) {
                    WebViewMainTab.DASHBOARD -> WebViewDashboardTab(state = filteredState, palette = palette, onEvent = onEvent)
                    WebViewMainTab.DISCOVERY -> WebViewDiscoveryTab(state = filteredState, palette = palette, onEvent = onEvent)
                    WebViewMainTab.INSPECTOR -> WebViewInspectorTabContent(state = filteredState, palette = palette, onEvent = onEvent)
                    WebViewMainTab.TOOLS -> WebViewToolsTab(state = filteredState, palette = palette, onEvent = onEvent, onIntent = onIntent)
                }
            }
        }
    }

    if (showClearTelemetryConfirm) {
        DeleteConfirmBottomSheet(
            title = "Clear Telemetry Data?",
            message = "This will clear recorded console logs, network events, DOM snapshots, and security findings.",
            palette = palette,
            confirmLabel = "Clear Telemetry",
            onConfirm = {
                showClearTelemetryConfirm = false
                onEvent(WebViewToolkitEvent.ClearTelemetry)
            },
            onDismissRequest = { showClearTelemetryConfirm = false },
        )
    }
    if (filteredState.showSessionDetail) {
        filteredState.selectedSession?.let { session ->
            WebViewSessionDetailSheet(
                session = session,
                palette = palette,
                onEvent = onEvent,
                onDismiss = { onEvent(WebViewToolkitEvent.DismissSessionDetails) },
            )
        }
    }
    if (filteredState.showMockEditor) {
        WebViewMockRuleEditorSheet(
            palette = palette,
            onEvent = onEvent,
            onDismiss = { onEvent(WebViewToolkitEvent.HideMockEditor) },
        )
    }
    if (filteredState.showSandboxSheet) {
        WebViewSandboxSheet(
            url = filteredState.sandboxUrl,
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
