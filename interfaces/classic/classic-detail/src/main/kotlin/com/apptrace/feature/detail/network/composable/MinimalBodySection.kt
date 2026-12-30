package com.apptrace.feature.detail.network.composable

import com.apptrace.core.common.extensions.equalsIgnoreCase

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.buildJsonBodySummaryMeta
import com.apptrace.core.ui.components.isAllJsonContainersExpanded
import com.apptrace.core.ui.components.isLikelyJsonBody
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.components.toggleAllJsonContainersExpansion
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * Orchestrates the Request / Response body area: loading shimmer, empty state,
 * metadata header row, and either [MinimalTreeBodyViewer] or [MinimalRawBodyViewer].
 */
@Composable
internal fun MinimalBodySection(
    label: String,
    rawBody: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onCopy: (text: String) -> Unit,
    onNavigateToTab: ((tabIndex: Int) -> Unit)? = null,
    rawVisibleCharCount: Int = AppTraceConstants.RAW_BODY_INITIAL_VISIBLE_CHARS,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    onLoadingChange: ((isLoading: Boolean) -> Unit)? = null,
    onTreeMatchCountChange: ((count: Int?) -> Unit)? = null,
    onTreePaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    treeLoadMoreTrigger: Int = 0,
    treeExpandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    onViewModeChange: ((isTree: Boolean) -> Unit)? = null,
    isHydratingBody: Boolean = false,
    isLoadingBodies: Boolean = false,
    fillAvailableHeight: Boolean = false,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    bodyListState: LazyListState = rememberLazyListState(),
    showScrollbar: Boolean = true,
    pageLimitsOverride: MutableMap<String, Int>? = null,
    isScrolling: () -> Boolean = { false },
) {
    val isResponse = label.equalsIgnoreCase("Response")
    if (isHydratingBody && rawBody.isNullOrBlank()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            CommonJsonShimmer(palette = palette)
        }
        return
    }
    if (rawBody.isNullOrBlank()) {
        LaunchedEffect(key1 = label, key2 = rawBody) {
            onLoadingChange?.invoke(false)
            onRawPaginationChange?.invoke(0, 0)
            onTreePaginationChange?.invoke(0, 0)
        }
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            MinimalBodyEmptyState(
                isResponse = isResponse,
                palette = palette,
                onNavigateToTab = onNavigateToTab,
            )
        }
        return
    }
    val jsonState = rememberAsyncJsonState(raw = rawBody)
    LaunchedEffect(key1 = jsonState.isLoading) {
        onLoadingChange?.invoke(jsonState.isLoading)
    }
    DisposableEffect(key1 = label) {
        onDispose {
            onLoadingChange?.invoke(false)
            onTreeMatchCountChange?.invoke(null)
        }
    }
    val parsedJson = jsonState.parsed
    val prettyJson = jsonState.pretty
    val displayText = when {
        rawBody.isBlank() -> "[No body]"
        prettyJson != null -> prettyJson
        else -> rawBody
    }
    val bodyKey = rawBody.length
    val summaryMeta = remember(key1 = parsedJson, key2 = bodyKey, key3 = jsonState.isLoading) {
        buildJsonBodySummaryMeta(
            rawBodyLength = bodyKey,
            parsedJson = parsedJson,
            isLoading = jsonState.isLoading,
        )
    }
    val isLikelyJson = remember(key1 = bodyKey, key2 = rawBody.take(n = 32)) {
        isLikelyJsonBody(rawBody = rawBody)
    }
    var viewTree by rememberSaveable(label, bodyKey) {
        mutableStateOf(value = isLikelyJson)
    }
    LaunchedEffect(key1 = viewTree, key2 = parsedJson != null) {
        onViewModeChange?.invoke(viewTree && parsedJson != null)
    }
    val collapsedNodes = rememberSaveable(bodyKey, saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }
    val collapsedSnapshot by remember(key1 = parsedJson, key2 = collapsedNodes) {
        derivedStateOf { collapsedNodes.toMap() }
    }
    @Suppress("ProduceStateDoesNotAssignValue")
    val areAllExpanded by produceState(
        initialValue = false,
        key1 = parsedJson,
        key2 = collapsedSnapshot,
    ) {
        val root = parsedJson
        value = if (root == null) {
            false
        } else {
            withContext(context = Dispatchers.Default) {
                isAllJsonContainersExpanded(element = root, collapsedNodes = collapsedSnapshot)
            }
        }
    }

    val initialTreePaginating = remember(key1 = parsedJson) {
        when (parsedJson) {
            is JsonObject -> parsedJson.size > AppTraceConstants.JSON_TREE_PAGE_SIZE
            is JsonArray -> parsedJson.size > AppTraceConstants.JSON_TREE_PAGE_SIZE
            else -> false
        }
    }
    val initialRawPaginating = remember(key1 = rawBody, key2 = rawVisibleCharCount) {
        (rawBody?.length ?: 0) > rawVisibleCharCount
    }

    var isTreePaginating by remember(key1 = label, key2 = bodyKey, key3 = parsedJson) {
        mutableStateOf(value = initialTreePaginating)
    }
    var isRawPaginating by remember(key1 = label, key2 = bodyKey) {
        mutableStateOf(value = initialRawPaginating)
    }

    val isPaginating = if (viewTree && parsedJson != null) isTreePaginating else isRawPaginating
    val isFetchingOrParsing = isHydratingBody || isLoadingBodies || jsonState.isLoading || isPaginating
    val isFullyLoaded = !isFetchingOrParsing && !rawBody.isNullOrBlank() && parsedJson != null

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        MinimalBodyHeaderRow(
            summaryMeta = summaryMeta,
            showSelectHint = parsedJson != null || (jsonState.isLoading && isLikelyJson),
            showCopyAction = !rawBody.isNullOrBlank() || isHydratingBody,
            copyEnabled = isFullyLoaded,
            showExpandCollapseAction = isLikelyJson || parsedJson != null || isHydratingBody,
            areAllExpanded = areAllExpanded,
            onToggleExpandCollapse = {
                if (parsedJson != null && isFullyLoaded) {
                    toggleAllJsonContainersExpansion(
                        element = parsedJson,
                        collapsedNodes = collapsedNodes,
                    )
                }
            },
            palette = palette,
            onCopyAll = { onCopy(displayText) },
        )

        if (jsonState.isLoading) {
            LaunchedEffect(key1 = label) {
                onRawPaginationChange?.invoke(0, 0)
            }
            CommonJsonShimmer(palette = palette)
        } else if (parsedJson != null) {
            LaunchedEffect(key1 = label) {
                onRawPaginationChange?.invoke(0, 0)
                onViewModeChange?.invoke(true)
            }
            MinimalTreeBodyViewer(
                element = parsedJson,
                collapsedNodes = collapsedNodes,
                searchQuery = searchQuery,
                palette = palette,
                fillAvailableHeight = fillAvailableHeight,
                activeMatchIndex = activeMatchIndex,
                matchNavNonce = matchNavNonce,
                loadMoreTrigger = treeLoadMoreTrigger,
                expandAllTrigger = treeExpandAllTrigger,
                autoPaginate = autoPaginate,
                enabled = isFullyLoaded,
                onPaginationChange = { shown, total ->
                    isTreePaginating = total > 0 && shown < total
                    onTreePaginationChange?.invoke(shown, total)
                },
                onMatchCountChange = onTreeMatchCountChange,
                modifier = if (fillAvailableHeight) Modifier.weight(weight = 1f) else Modifier,
                listState = bodyListState,
                showScrollbar = showScrollbar,
                pageLimitsOverride = pageLimitsOverride,
                isScrolling = isScrolling,
            )
        } else {
            LaunchedEffect(key1 = label, key2 = viewTree, key3 = bodyKey) {
                onTreeMatchCountChange?.invoke(null)
                onTreePaginationChange?.invoke(0, 0)
            }
            MinimalRawBodyViewer(
                rawBodyLength = rawBody.length,
                displayText = displayText,
                searchQuery = searchQuery,
                rawVisibleCharCount = rawVisibleCharCount,
                activeMatchIndex = activeMatchIndex,
                matchNavNonce = matchNavNonce,
                fillAvailableHeight = fillAvailableHeight,
                palette = palette,
                onRawPaginationChange = { shown, total ->
                    isRawPaginating = total > 0 && shown < total
                    onRawPaginationChange?.invoke(shown, total)
                },
                modifier = if (fillAvailableHeight) Modifier.weight(weight = 1f) else Modifier,
                listState = bodyListState,
                showScrollbar = showScrollbar,
            )
        }
    }
}

@Preview(name = "MinimalBodySection — JSON Light", showBackground = true, widthDp = 390, heightDp = 280)
@Composable
private fun MinimalBodySectionJsonLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalBodySection(
            label = "Response",
            rawBody = """{"status":true,"message":"Preview","items":[1,2,3]}""",
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}

@Preview(name = "MinimalBodySection — Empty Dark", showBackground = true, widthDp = 390, heightDp = 260)
@Composable
private fun MinimalBodySectionEmptyDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalBodySection(
            label = "Request",
            rawBody = null,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            onCopy = {},
            onNavigateToTab = {},
        )
    }
}
