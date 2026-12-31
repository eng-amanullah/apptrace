package com.apptrace.feature.inspector.devtools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.launch

/**
 * Composite [DeviceStudioPlugin] unifying **Lifecycle** and **Compose** under one Screens tab.
 */
internal class ScreensStudioPlugin(
    private val lifecyclePlugin: DeviceStudioPlugin,
    private val recompositionPlugin: DeviceStudioPlugin,
) : DeviceStudioPlugin {
    private var activeChild: DeviceStudioPlugin? = null
    private var activeChildVisitId: String? = null

    override fun onVisitStarted(visitId: String) {
        startChild(lifecyclePlugin)
    }

    override fun onVisitEnded(visitId: String): Map<String, String> {
        finishChild()
        return emptyMap()
    }

    private fun startChild(plugin: DeviceStudioPlugin) {
        if (activeChild?.key == plugin.key) return
        finishChild()
        val visit = DeviceStudioVisitManager.begin(plugin.key)
        activeChild = plugin
        activeChildVisitId = visit.visitId
        plugin.onVisitStarted(visit.visitId)
    }

    private fun finishChild() {
        val plugin = activeChild ?: return
        val visitId = activeChildVisitId ?: return
        val summary = plugin.onVisitEnded(visitId)
        DeviceStudioVisitManager.finish(plugin.key, visitId, summary)
        activeChild = null
        activeChildVisitId = null
    }
    override val key: String = KEY
    override val label: String = "Screens"
    override val description: String = "Lifecycle timeline and Compose recompositions."
    override val icon: ImageVector = Icons.Rounded.Layers
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    override fun onClose() = Unit

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        ContentInternal(
            palette = palette,
            searchVisible = false,
            clearTrigger = 0,
            searchToggleCount = null,
            searchQuery = "",
            onSearchQueryChanged = {},
            onSearchVisibilityChanged = {},
            onIntent = onIntent,
        )
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        ContentInternal(
            palette = palette,
            searchVisible = searchVisible,
            clearTrigger = clearTrigger,
            searchToggleCount = null,
            searchQuery = "",
            onSearchQueryChanged = {},
            onSearchVisibilityChanged = {},
            onIntent = onIntent,
        )
    }

    @Composable
    override fun ContentWithSearchToggle(
        palette: AppTracePalette,
        searchToggleCount: Int,
        searchVisible: Boolean,
        searchQuery: String,
        onSearchQueryChanged: (String) -> Unit,
        clearTrigger: Int,
        onSearchVisibilityChanged: (Boolean) -> Unit,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        ContentInternal(
            palette = palette,
            searchVisible = searchVisible,
            clearTrigger = clearTrigger,
            searchToggleCount = searchToggleCount,
            searchQuery = searchQuery,
            onSearchQueryChanged = onSearchQueryChanged,
            onSearchVisibilityChanged = onSearchVisibilityChanged,
            onIntent = onIntent,
        )
    }

    @Composable
    private fun ContentInternal(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        searchToggleCount: Int?,
        searchQuery: String,
        onSearchQueryChanged: (String) -> Unit,
        onSearchVisibilityChanged: (Boolean) -> Unit,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
        val scope = rememberCoroutineScope()
        val searchByTab = rememberSaveable(saver = SaveableBooleanMap.saver) {
            mutableStateMapOf<String, Boolean>()
        }
        var handledToggleCount by remember { mutableIntStateOf(searchToggleCount ?: 0) }
        var clearTriggerState by remember {
            mutableStateOf(value = ScreensClearTriggerState(handledTrigger = clearTrigger))
        }
        val tabs = listOf(
            CommonTabItem(label = stringResource(id = R.string.apptrace_studio_tab_lifecycle)),
            CommonTabItem(label = stringResource(id = R.string.apptrace_studio_tab_compose)),
        )

        fun tabKey(page: Int): String = if (page == 0) "lifecycle" else "compose"

        LaunchedEffect(searchToggleCount) {
            val count = searchToggleCount ?: return@LaunchedEffect
            if (count != handledToggleCount) {
                handledToggleCount = count
                val key = tabKey(pagerState.currentPage)
                val next = !(searchByTab[key] ?: false)
                searchByTab[key] = next
                onSearchVisibilityChanged(next)
            }
        }
        LaunchedEffect(clearTrigger) {
            clearTriggerState = clearTriggerState.onClearTrigger(
                incoming = clearTrigger,
                currentPage = pagerState.currentPage,
            )
        }
        LaunchedEffect(pagerState.currentPage) {
            val plugin = if (pagerState.currentPage == 0) lifecyclePlugin else recompositionPlugin
            startChild(plugin)
            if (searchToggleCount != null) {
                onSearchVisibilityChanged(searchByTab[tabKey(pagerState.currentPage)] ?: false)
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            CommonTabBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { index ->
                    scope.launch { pagerState.animateScrollToPage(page = index) }
                },
            )
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { page ->
                val plugin = if (page == 0) lifecyclePlugin else recompositionPlugin
                val pageSearchVisible = if (searchToggleCount == null) {
                    searchVisible
                } else {
                    searchByTab[tabKey(page)] ?: false
                }
                val pageClearTrigger = if (page == 0) {
                    clearTriggerState.lifecycleTrigger
                } else {
                    clearTriggerState.recompositionTrigger
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    plugin.ContentWithSearchQuery(
                        palette = palette,
                        searchVisible = pageSearchVisible,
                        searchQuery = searchQuery,
                        onSearchQueryChanged = onSearchQueryChanged,
                        clearTrigger = pageClearTrigger,
                        onIntent = onIntent,
                    )
                }
            }
        }
    }

    companion object {
        const val KEY = "screens"
    }
}

/**
 * Routes shared Device Studio clear events to only the currently selected Screens tab.
 */
internal data class ScreensClearTriggerState(
    val handledTrigger: Int = 0,
    val lifecycleTrigger: Int = 0,
    val recompositionTrigger: Int = 0,
) {
    /**
     * Advances either [lifecycleTrigger] or [recompositionTrigger] when [incoming] increases,
     * leaving the inactive tab untouched.
     */
    fun onClearTrigger(incoming: Int, currentPage: Int): ScreensClearTriggerState = when {
        incoming < handledTrigger -> copy(handledTrigger = incoming)
        incoming == handledTrigger -> this
        currentPage == 0 -> copy(
            handledTrigger = incoming,
            lifecycleTrigger = lifecycleTrigger + 1,
        )
        else -> copy(
            handledTrigger = incoming,
            recompositionTrigger = recompositionTrigger + 1,
        )
    }
}
