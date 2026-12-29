package com.apptrace.feature.detail.network.composable

import com.apptrace.core.common.extensions.equalsIgnoreCase

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.rememberAsyncJsonState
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
    rawVisibleCharCount: Int = 6_000,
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
            onRawPaginationChange?.invoke(0, 0)
            onTreePaginationChange?.invoke(0, 0)
            onLoadingChange?.invoke(false)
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
    val byteSize = remember(key1 = bodyKey) { rawBody.length.toLong() }
    val summaryMeta = remember(key1 = parsedJson, key2 = byteSize, key3 = jsonState.isLoading) {
        val sizeStr = AppTraceFormat.bytes(size = byteSize)
        when {
            jsonState.isLoading -> "$sizeStr • Parsing…"
            parsedJson is JsonObject -> "$sizeStr • ${parsedJson.size} keys"
            parsedJson is JsonArray -> "$sizeStr • ${parsedJson.size} objects"
            else -> if (byteSize > 0L) sizeStr else "Empty"
        }
    }
    val isLikelyJson = remember(key1 = bodyKey) {
        val t = rawBody.trimStart()
        t.isNotEmpty() && (t.startsWith('{') || t.startsWith('['))
    }
    var viewTree by rememberSaveable(label, bodyKey) {
        mutableStateOf(value = isLikelyJson)
    }
    LaunchedEffect(key1 = viewTree, key2 = parsedJson != null) {
        onViewModeChange?.invoke(viewTree && parsedJson != null)
    }
    val collapsedNodes = rememberSaveable(bodyKey, saver = SaveableBooleanMap.saver) {
        mutableStateMapOf<String, Boolean>()
    }
    val areAllExpanded = remember(key1 = parsedJson, key2 = collapsedNodes.toMap()) {
        if (parsedJson != null) {
            com.apptrace.core.ui.components.isAllJsonContainersExpanded(element = parsedJson, collapsedNodes = collapsedNodes)
        } else {
            false
        }
    }

    val initialTreePaginating = remember(key1 = parsedJson) {
        when (parsedJson) {
            is JsonObject -> parsedJson.size > 50
            is JsonArray -> parsedJson.size > 50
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
                    com.apptrace.core.ui.components.toggleAllJsonContainersExpansion(element = parsedJson, collapsedNodes = collapsedNodes)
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
                onCopyNode = onCopy,
                modifier = if (fillAvailableHeight) Modifier.weight(weight = 1f) else Modifier,
            )
        } else {
            LaunchedEffect(key1 = label, key2 = viewTree) {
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
