package com.apptrace.feature.mockstudio.ui

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.mockstudio.composable.MockStudioBuilderTab
import com.apptrace.feature.mockstudio.composable.MockStudioCreateTab
import com.apptrace.feature.mockstudio.composable.MockStudioProjectsTab
import com.apptrace.feature.mockstudio.contract.MockStudioEvent
import com.apptrace.feature.mockstudio.contract.MockStudioState
import com.apptrace.feature.mockstudio.contract.MockStudioTab
import com.apptrace.feature.mockstudio.engine.MockSiteLocalRuntime
import com.apptrace.feature.mockstudio.model.MockSiteProject
import com.apptrace.feature.mockstudio.model.MockSiteSourceType
import kotlinx.coroutines.launch

@Composable
private fun localizedStudioTabTitle(tab: MockStudioTab): String = when (tab) {
    MockStudioTab.PROJECTS -> stringResource(id = R.string.apptrace_mock_studio_home)
    MockStudioTab.CREATE -> stringResource(id = R.string.apptrace_mock_studio_create)
    MockStudioTab.BUILDER -> stringResource(id = R.string.apptrace_mock_studio_builder)
    MockStudioTab.PAGES -> stringResource(id = R.string.apptrace_mock_studio_pages)
    MockStudioTab.APIS -> stringResource(id = R.string.apptrace_mock_studio_apis)
    MockStudioTab.SCENARIOS -> stringResource(id = R.string.apptrace_mock_studio_scenarios)
    MockStudioTab.PREVIEW -> stringResource(id = R.string.apptrace_mock_studio_preview)
    MockStudioTab.SETTINGS -> stringResource(id = R.string.apptrace_mock_studio_settings)
}

/**
 * Pure stateless content layout for Mock Website Studio.
 * Set [showTopBar] to false when embedded inside WebStudioScreen to eliminate duplicate stacked top bars.
 */
@Composable
fun MockStudioContent(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
    modifier: Modifier = Modifier,
    searchQuery: String = "",
    showTopBar: Boolean = false,
) {
    val tabs = MockStudioTab.entries
    val tabItems = tabs.map { CommonTabItem(label = localizedStudioTabTitle(it)) }
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = state.selectedTab.ordinal,
        pageCount = { tabs.size },
    )
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    androidx.compose.runtime.LaunchedEffect(state.selectedTab) {
        if (pagerState.currentPage != state.selectedTab.ordinal) {
            pagerState.animateScrollToPage(state.selectedTab.ordinal)
        }
    }

    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        val target = tabs[pagerState.currentPage]
        if (state.selectedTab != target) {
            onEvent(MockStudioEvent.SelectTab(target))
        }
    }

    val filteredProjects = if (searchQuery.isBlank()) state.projects else state.projects.filter {
        it.name.containsIgnoreCase(other = searchQuery)
    }
    val filteredState = state.copy(projects = filteredProjects)

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_mock_studio_title),
        subtitle = state.selectedProject?.name ?: stringResource(id = R.string.apptrace_mock_studio_subtitle),
        palette = palette,
        showTopBar = showTopBar,
        headerBottomContent = {
            CommonTabBar(
                tabs = tabItems,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { idx ->
                    scope.launch {
                        pagerState.animateScrollToPage(idx)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) {
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxSize(),
            ) { pageIdx ->
                when (tabs[pageIdx]) {
                    MockStudioTab.PROJECTS -> MockStudioProjectsTab(state = filteredState, palette = palette, onEvent = onEvent)
                    MockStudioTab.CREATE -> MockStudioCreateTab(state = filteredState, palette = palette, onEvent = onEvent)
                    MockStudioTab.BUILDER -> MockStudioBuilderTab(state = filteredState, palette = palette, onEvent = onEvent)
                    MockStudioTab.PAGES -> MockStudioPagesTab(state = filteredState, palette = palette, onEvent = onEvent)
                    MockStudioTab.APIS -> MockStudioApisTab(state = filteredState, palette = palette, onEvent = onEvent)
                    MockStudioTab.SCENARIOS -> MockStudioScenariosTab(state = filteredState, palette = palette, onEvent = onEvent)
                    MockStudioTab.PREVIEW -> MockStudioPreviewTab(state = filteredState, palette = palette)
                    MockStudioTab.SETTINGS -> MockStudioSettingsTab(state = filteredState, palette = palette, onEvent = onEvent)
                }
            }
        }
    }
}

@Composable
private fun MockStudioPagesTab(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
) {
    val project = state.selectedProject
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "ms_pages_header") {
            CommonButton(
                text = stringResource(id = R.string.apptrace_mock_studio_add_page),
                icon = Icons.Rounded.Add,
                enabled = project != null,
                palette = palette,
                onClick = { onEvent(MockStudioEvent.AddPage) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (project == null || project.pages.isEmpty()) {
            item(key = "ms_pages_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Web,
                    title = stringResource(id = R.string.apptrace_mock_studio_no_pages),
                    subtitle = "Create a visual project or add pages to get started.",
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = project.pages,
                key = { index, page -> "${page.id}_$index" },
            ) { _, page ->
                CommonCard(
                    title = "${page.title} (${page.routePath})",
                    palette = palette,
                    trailing = {
                        if (page.id == state.selectedPageId) {
                            CommonBadge(
                                text = stringResource(id = R.string.apptrace_mock_studio_active),
                                contentColor = palette.primary,
                                containerColor = palette.surfaceContainerLow,
                                borderColor = palette.primary.copy(alpha = 0.25f),
                                fontSize = 9.sp,
                            )
                        }
                    },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Text(
                            text = "${page.components.size} components configured",
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                        CommonOutlinedButton(
                            text = "Edit Page in Builder",
                            palette = palette,
                            onClick = {
                                onEvent(MockStudioEvent.SelectPage(page.id))
                                onEvent(MockStudioEvent.SelectTab(MockStudioTab.BUILDER))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockStudioApisTab(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "ms_apis_note") {
            Text(
                text = "Shared App Trace Mock Rules integrated with Mock Website Studio requests.",
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
        if (state.sharedMockRules.isEmpty()) {
            item(key = "ms_apis_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Code,
                    title = "No Mock Rules Configured",
                    subtitle = "Add mock rules in App Trace Mocks tab or WebView Toolkit to target site requests.",
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = state.sharedMockRules,
                key = { index, rule -> "${rule.id}_$index" },
            ) { _, rule ->
                CommonCard(
                    title = "${rule.method} ${rule.pathPattern}",
                    palette = palette,
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Text(
                            text = "Status ${rule.statusCode} · ${if (rule.enabled) "Active" else "Disabled"}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                        CommonOutlinedButton(
                            text = if (rule.enabled) "Disable" else "Enable",
                            palette = palette,
                            onClick = { onEvent(MockStudioEvent.ToggleSharedMockRule(rule.id)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockStudioScenariosTab(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
) {
    val project = state.selectedProject
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "ms_scenarios_header") {
            CommonButton(
                text = stringResource(id = R.string.apptrace_mock_studio_add_scenario),
                icon = Icons.Rounded.Add,
                enabled = project != null,
                palette = palette,
                onClick = { onEvent(MockStudioEvent.AddScenario) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (project == null || project.scenarios.isEmpty()) {
            item(key = "ms_scenarios_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.PlayArrow,
                    title = stringResource(id = R.string.apptrace_mock_studio_no_scenarios),
                    subtitle = "Add error or latency scenarios to test frontend fallback states.",
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = project.scenarios,
                key = { index, scenario -> "${scenario.id}_$index" },
            ) { _, scenario ->
                CommonCard(
                    title = scenario.name,
                    palette = palette,
                    trailing = {
                        if (scenario.active) {
                            CommonBadge(
                                text = stringResource(id = R.string.apptrace_mock_studio_active),
                                contentColor = palette.primary,
                                containerColor = palette.surfaceContainerLow,
                                borderColor = palette.primary.copy(alpha = 0.25f),
                                fontSize = 9.sp,
                            )
                        }
                    },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Text(text = scenario.description, fontSize = 11.sp, color = palette.onSurfaceVariant)
                        Text(
                            text = "Status: ${scenario.defaultStatusCode} · Delay: ${scenario.delayMs}ms",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                        CommonOutlinedButton(
                            text = if (scenario.active) "Active" else "Activate",
                            enabled = !scenario.active,
                            palette = palette,
                            onClick = { onEvent(MockStudioEvent.ToggleScenario(scenario.id)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockStudioPreviewTab(
    state: MockStudioState,
    palette: AppTracePalette,
) {
    val project = state.selectedProject
    val projectDir = state.selectedProjectDir
    if (project == null || projectDir == null) {
        CommonEmptyState(
            icon = Icons.Rounded.Web,
            title = stringResource(id = R.string.apptrace_mock_studio_empty_title),
            subtitle = stringResource(id = R.string.apptrace_mock_studio_empty_subtitle),
            palette = palette,
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = "${project.name} (${project.entryFile})",
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = palette.onSurface,
            )
            CommonBadge(
                text = "Virtual Origin",
                contentColor = palette.primary,
                containerColor = palette.surfaceContainerLow,
                borderColor = palette.primary.copy(alpha = 0.25f),
                fontSize = 9.sp,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    val assetLoader = MockSiteLocalRuntime.createAssetLoader(project, projectDir)
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): WebResourceResponse? {
                            val uri = request?.url ?: return null
                            if (project.blockExternalNetwork && MockSiteLocalRuntime.isExternalRequest(uri)) {
                                return MockSiteLocalRuntime.offlineBlockedResponse()
                            }
                            return assetLoader.shouldInterceptRequest(uri)
                        }
                    }
                    loadUrl(MockSiteLocalRuntime.virtualStartUrl(project))
                }
            },
            update = { webView ->
                webView.loadUrl(MockSiteLocalRuntime.virtualStartUrl(project))
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MockStudioSettingsTab(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
) {
    val project = state.selectedProject
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "ms_settings_info") {
            CommonCard(title = "Origin & Security Settings", palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_mock_studio_origin_note),
                        fontSize = 11.sp,
                        color = palette.onSurfaceVariant,
                    )
                    if (project != null) {
                        CommonOutlinedButton(
                            text = if (project.spaFallbackEnabled) "SPA Fallback: ON" else "SPA Fallback: OFF",
                            palette = palette,
                            onClick = { onEvent(MockStudioEvent.ToggleSpaFallback(!project.spaFallbackEnabled)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        CommonOutlinedButton(
                            text = if (project.blockExternalNetwork) "Offline Mode: ON" else "Offline Mode: OFF",
                            palette = palette,
                            onClick = { onEvent(MockStudioEvent.ToggleOfflineMode(!project.blockExternalNetwork)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        item(key = "ms_settings_reset") {
            CommonCard(title = "Studio Actions", palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    CommonButton(
                        text = stringResource(id = R.string.apptrace_mock_studio_reset),
                        icon = Icons.Rounded.Delete,
                        palette = palette.copy(primary = palette.error, onPrimary = palette.error),
                        onClick = { onEvent(MockStudioEvent.ResetStudio) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Preview(name = "MockStudioContent — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun MockStudioContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockStudioContent(
            state = MockStudioState(
                projects = listOf(MockSiteProject("s1", "Demo Site", MockSiteSourceType.VISUAL_BUILDER)),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "MockStudioContent — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun MockStudioContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockStudioContent(
            state = MockStudioState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
