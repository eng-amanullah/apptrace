package com.apptrace.feature.detail.network.composable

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.CommonJsonViewerMode
import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.core.ui.components.buildJsonBodySummaryMeta
import com.apptrace.core.ui.components.isAllJsonContainersExpanded
import com.apptrace.core.ui.components.isLikelyJsonBody
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.components.toggleAllJsonContainersExpansion
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    onTreeFlatteningChange: ((isFlattening: Boolean) -> Unit)? = null,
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
    compactJsonState: CompactJsonTreeState? = null,
    isScrolling: () -> Boolean = { false },
    onCopyNode: ((label: String, value: String) -> Unit)? = null,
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
    if (compactJsonState != null) {
        val bodyKey = rawBody.length
        val byteSizeStr = remember(key1 = bodyKey) {
            AppTraceFormat.bytes(size = bodyKey.toLong().coerceAtLeast(minimumValue = 0L))
        }
        val compactIndex = compactJsonState.index
        val isCompactJson = !compactJsonState.isInvalidJson
        val isCompactStreaming = isCompactJson && !compactJsonState.isComplete
        LaunchedEffect(key1 = isCompactStreaming) {
            // Never lock top-bar or body actions while streaming in the background.
            onLoadingChange?.invoke(false)
            onTreeFlatteningChange?.invoke(isCompactStreaming)
        }
        LaunchedEffect(
            key1 = label,
            key2 = compactJsonState.isComplete,
            key3 = compactJsonState.bytesProcessed
        ) {
            if (isCompactJson) {
                onRawPaginationChange?.invoke(0, 0)
                onTreePaginationChange?.invoke(
                    compactJsonState.bytesProcessed,
                    compactJsonState.totalBytes
                )
                onViewModeChange?.invoke(true)
            } else {
                onTreeMatchCountChange?.invoke(null)
                onTreePaginationChange?.invoke(0, 0)
                onViewModeChange?.invoke(false)
            }
        }
        DisposableEffect(key1 = label) {
            onDispose {
                onLoadingChange?.invoke(false)
                onTreeFlatteningChange?.invoke(false)
                onTreeMatchCountChange?.invoke(null)
            }
        }
        var defaultCollapsed by rememberSaveable(label, bodyKey) {
            mutableStateOf(value = false)
        }
        val collapsedOverrides = remember(key1 = label, key2 = bodyKey) {
            mutableStateMapOf<Int, Boolean>()
        }
        val overridesSnapshot by remember(key1 = compactIndex, key2 = collapsedOverrides) {
            derivedStateOf { collapsedOverrides.toMap() }
        }
        val areAllExpanded = remember(
            key1 = compactIndex,
            key2 = defaultCollapsed,
            key3 = overridesSnapshot,
        ) {
            compactIndex?.areAllContainersExpanded(
                defaultCollapsed = defaultCollapsed,
                overrides = overridesSnapshot,
            ) ?: false
        }
        var selectedJsonMode by rememberSaveable(label, bodyKey) {
            mutableStateOf(value = CommonJsonViewerMode.TREE)
        }
        val rootSummary = if (compactIndex != null && compactIndex.nodeCount > 0) {
            val isRootObj = compactIndex.isObject(index = 0)
            val rootCount = compactIndex.childCount(index = 0)
            val isRootObjArray = !isRootObj && compactIndex.isObjectArray(index = 0)
            when {
                isRootObj && rootCount == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
                isRootObj -> stringResource(id = R.string.apptrace_db_keys_count, rootCount)
                isRootObjArray && rootCount == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
                isRootObjArray -> stringResource(
                    id = R.string.apptrace_json_objects_count,
                    rootCount
                )

                rootCount == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
                else -> stringResource(id = R.string.apptrace_db_items_count, rootCount)
            }
        } else {
            null
        }
        val summaryMeta = when {
            isCompactJson && !compactJsonState.isComplete ->
                stringResource(id = R.string.apptrace_json_body_meta_parsing_short, byteSizeStr)

            isCompactJson && rootSummary != null ->
                stringResource(
                    id = R.string.apptrace_json_body_meta_summary,
                    byteSizeStr,
                    rootSummary
                )

            isCompactJson ->
                stringResource(id = R.string.apptrace_json_body_meta_json, byteSizeStr)

            else -> byteSizeStr
        }
        var isRawPaginating by remember(key1 = label, key2 = bodyKey) {
            mutableStateOf(value = rawBody.length > rawVisibleCharCount)
        }
        val copyEnabled = !isHydratingBody && rawBody.isNotBlank()
        val onToggleExpandCollapse: () -> Unit = {
            if (compactIndex != null) {
                val currentlyAllExpanded = compactIndex.areAllContainersExpanded(
                    defaultCollapsed = defaultCollapsed,
                    overrides = collapsedOverrides,
                )
                defaultCollapsed = currentlyAllExpanded
                collapsedOverrides.clear()
            }
        }

        val middleLabel = remember(key1 = rawBody, key2 = isCompactJson) {
            val trimmed = rawBody.trimStart()
            when {
                isCompactJson -> "Text"
                trimmed.startsWith(
                    prefix = "<html",
                    ignoreCase = true
                ) || trimmed.startsWith(prefix = "<!DOCTYPE html", ignoreCase = true) -> "HTML"

                trimmed.startsWith(prefix = "<") -> "XML"
                else -> "Raw"
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            MinimalBodyHeaderRow(
                summaryMeta = summaryMeta,
                showSelectHint = isCompactJson,
                showJsonModeToggle = true,
                selectedMode = if (isCompactJson) selectedJsonMode else CommonJsonViewerMode.RAW,
                isJsonParsable = isCompactJson && compactIndex != null,
                hasText = rawBody.isNotBlank(),
                middleLabel = middleLabel,
                onJsonModeChange = { mode -> selectedJsonMode = mode },
                palette = palette,
            )
            when {
                isCompactJson && compactIndex != null -> {
                    MinimalCompactTreeBodyViewer(
                        index = compactIndex,
                        defaultCollapsed = defaultCollapsed,
                        collapsedOverrides = collapsedOverrides,
                        searchQuery = searchQuery,
                        palette = palette,
                        fillAvailableHeight = fillAvailableHeight,
                        activeMatchIndex = activeMatchIndex,
                        matchNavNonce = matchNavNonce,
                        isStreaming = isCompactStreaming,
                        enabled = true,
                        selectedMode = selectedJsonMode,
                        areAllExpanded = areAllExpanded,
                        onToggleExpandCollapse = onToggleExpandCollapse,
                        onCopyAll = { onCopy(rawBody) },
                        onMatchCountChange = onTreeMatchCountChange,
                        onCopyNode = onCopyNode ?: { _, value -> onCopy(value) },
                        modifier = if (fillAvailableHeight) Modifier.weight(weight = 1f) else Modifier,
                        listState = bodyListState,
                        showScrollbar = showScrollbar,
                    )
                }

                isCompactJson -> {
                    CommonJsonShimmer(
                        palette = palette,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                else -> {
                    MinimalRawBodyViewer(
                        rawBodyLength = rawBody.length,
                        displayText = rawBody,
                        searchQuery = searchQuery,
                        rawVisibleCharCount = rawVisibleCharCount,
                        activeMatchIndex = activeMatchIndex,
                        matchNavNonce = matchNavNonce,
                        fillAvailableHeight = fillAvailableHeight,
                        palette = palette,
                        copyEnabled = copyEnabled,
                        onCopyAll = { onCopy(rawBody) },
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
        return
    }
    val jsonState = rememberAsyncJsonState(raw = rawBody)
    LaunchedEffect(key1 = jsonState.isLoading) {
        onLoadingChange?.invoke(jsonState.isLoading)
    }
    DisposableEffect(key1 = label) {
        onDispose {
            onLoadingChange?.invoke(false)
            onTreeFlatteningChange?.invoke(false)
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
    val byteSizeStr = remember(key1 = bodyKey) {
        AppTraceFormat.bytes(size = bodyKey.toLong().coerceAtLeast(minimumValue = 0L))
    }
    val fallbackSummaryMeta =
        remember(key1 = parsedJson, key2 = bodyKey, key3 = jsonState.isLoading) {
            buildJsonBodySummaryMeta(
                rawBodyLength = bodyKey,
                parsedJson = parsedJson,
                isLoading = jsonState.isLoading,
            )
        }
    val isLikelyJson = remember(key1 = bodyKey, key2 = rawBody.take(n = 32)) {
        isLikelyJsonBody(rawBody = rawBody)
    }
    val summaryMeta = when {
        jsonState.isLoading && isLikelyJson -> stringResource(
            id = R.string.apptrace_json_body_meta_parsing,
            byteSizeStr
        )

        parsedJson != null -> stringResource(
            id = R.string.apptrace_json_body_meta_json,
            byteSizeStr
        )

        else -> fallbackSummaryMeta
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
        value = root != null && withContext(context = Dispatchers.Default) {
            isAllJsonContainersExpanded(element = root, collapsedNodes = collapsedSnapshot)
        }
    }

    val initialRawPaginating = remember(key1 = rawBody, key2 = rawVisibleCharCount) {
        rawBody.length > rawVisibleCharCount
    }

    var isTreeFlattening by remember(key1 = label, key2 = bodyKey, key3 = parsedJson) {
        mutableStateOf(value = false)
    }
    var isRawPaginating by remember(key1 = label, key2 = bodyKey) {
        mutableStateOf(value = initialRawPaginating)
    }
    LaunchedEffect(key1 = isTreeFlattening) {
        onTreeFlatteningChange?.invoke(isTreeFlattening)
    }

    val isPaginating = if (viewTree && parsedJson != null) isTreeFlattening else isRawPaginating
    val isFetchingOrParsing =
        isHydratingBody || isLoadingBodies || jsonState.isLoading || isPaginating
    val isFullyLoaded = !isFetchingOrParsing && !rawBody.isNullOrBlank() && parsedJson != null

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        MinimalBodyHeaderRow(
            summaryMeta = summaryMeta,
            showSelectHint = parsedJson != null || isLikelyJson,
            showJsonModeToggle = true,
            selectedMode = if (parsedJson != null && viewTree) CommonJsonViewerMode.TREE else CommonJsonViewerMode.RAW,
            isJsonParsable = parsedJson != null,
            hasText = !rawBody.isNullOrBlank(),
            middleLabel = if (parsedJson != null) "Text" else if (rawBody.orEmpty().trimStart()
                    .startsWith("<")
            ) "XML" else "Raw",
            onJsonModeChange = { mode ->
                viewTree = mode == CommonJsonViewerMode.TREE
            },
            palette = palette,
        )

        if (jsonState.isLoading) {
            LaunchedEffect(key1 = label) {
                onRawPaginationChange?.invoke(0, 0)
            }
            CommonJsonShimmer(
                palette = palette,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        } else if (parsedJson != null && viewTree) {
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
                areAllExpanded = areAllExpanded,
                onToggleExpandCollapse = {
                    if (isFullyLoaded) {
                        toggleAllJsonContainersExpansion(
                            element = parsedJson,
                            collapsedNodes = collapsedNodes,
                        )
                    }
                },
                onCopyAll = { onCopy(displayText) },
                onPaginationChange = { shown, total ->
                    onTreePaginationChange?.invoke(shown, total)
                },
                onFlatteningChange = { flattening ->
                    isTreeFlattening = flattening
                },
                onMatchCountChange = onTreeMatchCountChange,
                onCopyNode = onCopyNode ?: { _, value -> onCopy(value) },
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
                copyEnabled = !isFetchingOrParsing && !rawBody.isNullOrBlank(),
                onCopyAll = { onCopy(displayText) },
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

@Preview(
    name = "MinimalBodySection — JSON Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 280
)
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

@Preview(
    name = "MinimalBodySection — Empty Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 260
)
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
