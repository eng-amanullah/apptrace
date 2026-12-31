package com.apptrace.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonPulsingDot
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Memory-safe, virtualized JSON tree viewer backed directly by a [CompactJsonTreeIndex].
 * Renders the full payload identically to [CommonJsonTreeLazyList] without holding a
 * `JsonElement` AST or per-row path strings in memory.
 */
@Composable
fun CommonCompactJsonTreeList(
    index: CompactJsonTreeIndex,
    defaultCollapsed: Boolean,
    collapsedOverrides: MutableMap<Int, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    isStreaming: Boolean = false,
    useMaxHeightCap: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    enabled: Boolean = true,
    showScrollbar: Boolean = true,
    onMatchCountChange: ((count: Int) -> Unit)? = null,
    onCopyNode: ((label: String, value: String) -> Unit)? = null,
) {
    val overridesSnapshot by remember(key1 = index, key2 = collapsedOverrides) {
        derivedStateOf { collapsedOverrides.toMap() }
    }
    @Suppress("ProduceStateDoesNotAssignValue")
    val visibleIndices by produceState<IntArray?>(
        initialValue = if (!defaultCollapsed && overridesSnapshot.isEmpty()) null else IntArray(0),
        key1 = index,
        key2 = defaultCollapsed,
        key3 = overridesSnapshot,
    ) {
        value = if (!defaultCollapsed && overridesSnapshot.isEmpty()) {
            null
        } else {
            withContext(context = Dispatchers.Default) {
                index.buildVisibleNodeIndices(
                    defaultCollapsed = defaultCollapsed,
                    overrides = overridesSnapshot,
                )
            }
        }
    }
    val rowCount = visibleIndices?.size ?: index.nodeCount
    val cleanQuery = searchQuery.trim()
    @Suppress("ProduceStateDoesNotAssignValue")
    val matchingRowIndices by produceState(
        initialValue = IntArray(0),
        key1 = index,
        key2 = visibleIndices,
        key3 = cleanQuery,
    ) {
        if (cleanQuery.isEmpty()) {
            value = IntArray(0)
            return@produceState
        }
        value = withContext(context = Dispatchers.Default) {
            index.findMatchingRowIndices(
                query = cleanQuery,
                visibleIndices = visibleIndices,
            )
        }
    }
    LaunchedEffect(key1 = matchingRowIndices.size, key2 = cleanQuery) {
        onMatchCountChange?.invoke(matchingRowIndices.size)
    }
    val activeMatchedRowIndex = if (matchingRowIndices.isNotEmpty()) {
        matchingRowIndices[activeMatchIndex.coerceAtLeast(minimumValue = 0) % matchingRowIndices.size]
    } else {
        -1
    }
    LaunchedEffect(matchNavNonce, activeMatchedRowIndex, cleanQuery, rowCount) {
        if (cleanQuery.isNotEmpty() && activeMatchedRowIndex in 0 until rowCount) {
            if (matchNavNonce > 0) {
                listState.animateScrollToItem(index = activeMatchedRowIndex, scrollOffset = -80)
            } else {
                listState.scrollToItem(index = activeMatchedRowIndex, scrollOffset = -80)
            }
        }
    }
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        CommonTrackedSelectionContainer(modifier = Modifier.fillMaxWidth()) { isSelectionActive, dismissSelection ->
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(all = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(other = if (useMaxHeightCap) Modifier.heightIn(max = 520.dp) else Modifier)
                    .then(
                        other = if (showScrollbar) {
                            Modifier.verticalLazyScrollbar(
                                state = listState,
                                color = palette.primary,
                                alignEnd = true,
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
                items(
                    count = rowCount,
                    key = { rowIdx ->
                        val nodeIdx = visibleIndices?.getOrNull(index = rowIdx) ?: rowIdx
                        "n:${nodeIdx}_$rowIdx"
                    },
                    contentType = { rowIdx ->
                        val nodeIdx = visibleIndices?.getOrNull(index = rowIdx) ?: rowIdx
                        if (nodeIdx in 0 until index.nodeCount && index.isContainer(index = nodeIdx)) 0 else 1
                    },
                ) { rowIdx ->
                    val nodeIdx = visibleIndices?.getOrNull(index = rowIdx) ?: rowIdx
                    if (nodeIdx !in 0 until index.nodeCount) return@items
                    val depth = index.depth(index = nodeIdx)
                    val indent = JSON_TREE_INDENT_STEP * depth
                    val trailingEndPadding = if (rowIdx == 0) 64.dp else 0.dp
                    val isActiveMatchRow = rowIdx == activeMatchedRowIndex
                    val keyName = remember(index, nodeIdx) { index.keyName(index = nodeIdx) }
                    val arrayIndex = remember(index, nodeIdx) { index.arrayIndex(index = nodeIdx) }

                    if (index.isContainer(index = nodeIdx)) {
                        val isObject = index.nodeType(index = nodeIdx) == COMPACT_NODE_OBJECT
                        val count = index.childCount(index = nodeIdx)
                        val isEmpty = count == 0
                        val isObjectArray = !isObject && index.isObjectArray(index = nodeIdx)
                        val isCollapsed = overridesSnapshot[nodeIdx] ?: defaultCollapsed
                        val summary = when {
                            isObject && count == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
                            isObject -> stringResource(id = R.string.apptrace_db_keys_count, count)
                            isObjectArray && count == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
                            isObjectArray -> stringResource(id = R.string.apptrace_json_objects_count, count)
                            count == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
                            else -> stringResource(id = R.string.apptrace_db_items_count, count)
                        }
                        val startText = remember(
                            index,
                            nodeIdx,
                            isCollapsed,
                            searchQuery,
                            palette,
                            isActiveMatchRow,
                            summary,
                        ) {
                            buildAnnotatedString {
                                when {
                                    keyName != null -> {
                                        appendJsonHighlighted(
                                            text = "\"$keyName\"",
                                            baseColor = palette.success,
                                            query = searchQuery,
                                            palette = palette,
                                            bold = false,
                                            isActiveMatch = isActiveMatchRow,
                                        )
                                        pushStyle(SpanStyle(color = palette.onSurface))
                                        append(text = ": ")
                                        pop()
                                        if (isEmpty) {
                                            pushStyle(SpanStyle(color = palette.onSurface))
                                            append(text = if (isObject) "{}" else "[]")
                                            pop()
                                        } else {
                                            pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                            append(text = if (isObject) "{ $summary }" else "[$summary]")
                                            pop()
                                        }
                                    }
                                    arrayIndex != null -> {
                                        pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                        append(text = "[$arrayIndex] ")
                                        if (isEmpty) {
                                            append(text = if (isObject) "{}" else "[]")
                                        } else {
                                            append(text = if (isObject) "{ $summary }" else "[$summary]")
                                        }
                                        pop()
                                    }
                                    isObject -> {
                                        if (isEmpty) {
                                            pushStyle(SpanStyle(color = palette.onSurface))
                                            append(text = "{}")
                                            pop()
                                        } else {
                                            pushStyle(SpanStyle(color = palette.onSurface))
                                            append(text = "{ ")
                                            pop()
                                            pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                            append(text = summary)
                                            pop()
                                            pushStyle(SpanStyle(color = palette.onSurface))
                                            append(text = " }")
                                            pop()
                                        }
                                    }
                                    else -> {
                                        if (isEmpty) {
                                            pushStyle(SpanStyle(color = palette.onSurface))
                                            append(text = "[]")
                                            pop()
                                        } else {
                                            pushStyle(SpanStyle(color = palette.onSurface))
                                            append(text = "[")
                                            pop()
                                            pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                            append(text = summary)
                                            pop()
                                            pushStyle(SpanStyle(color = palette.onSurface))
                                            append(text = "]")
                                            pop()
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .jsonTreeIndentGuides(depth = depth, palette = palette)
                                .then(
                                    other = if (!isEmpty && enabled) {
                                        Modifier.clickable {
                                            if (isSelectionActive) {
                                                dismissSelection()
                                            } else {
                                                collapsedOverrides[nodeIdx] = !isCollapsed
                                            }
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(
                                    start = indent,
                                    end = trailingEndPadding,
                                    top = 2.dp,
                                    bottom = 2.dp,
                                ),
                        ) {
                            Text(
                                text = startText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.onSurface,
                                modifier = Modifier.weight(weight = 1f),
                            )
                            if (!isEmpty && rowIdx > 0 && !isObject) {
                                Icon(
                                    imageVector = if (isCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(size = 16.dp),
                                )
                            }
                        }
                    } else {
                        val nodeType = index.nodeType(index = nodeIdx)
                        val rawValue = remember(index, nodeIdx) { index.rawPrimitiveValue(index = nodeIdx) }
                        val valueColor = when (nodeType) {
                            COMPACT_NODE_NULL -> palette.error
                            COMPACT_NODE_STRING, COMPACT_NODE_BOOLEAN -> palette.primary
                            COMPACT_NODE_MAX_DEPTH -> palette.onSurfaceVariant
                            else -> palette.warning
                        }
                        val boldVal = nodeType == COMPACT_NODE_NULL || nodeType == COMPACT_NODE_BOOLEAN
                        val valueText = if (nodeType == COMPACT_NODE_STRING) "\"$rawValue\"" else rawValue
                        val primitiveText = remember(
                            index,
                            nodeIdx,
                            searchQuery,
                            palette,
                            isActiveMatchRow,
                        ) {
                            buildAnnotatedString {
                                if (keyName != null) {
                                    appendJsonHighlighted(
                                        text = "\"$keyName\"",
                                        baseColor = palette.success,
                                        query = searchQuery,
                                        palette = palette,
                                        bold = false,
                                        isActiveMatch = isActiveMatchRow,
                                    )
                                    pushStyle(SpanStyle(color = palette.onSurface))
                                    append(text = ": ")
                                    pop()
                                } else if (arrayIndex != null) {
                                    pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                    append(text = "[$arrayIndex] ")
                                    pop()
                                }
                                appendJsonHighlighted(
                                    text = valueText,
                                    baseColor = valueColor,
                                    query = searchQuery,
                                    palette = palette,
                                    bold = boldVal,
                                    isActiveMatch = isActiveMatchRow,
                                )
                            }
                        }
                        val copyLabel = keyName ?: arrayIndex?.let { "[$it]" } ?: "value"
                        Text(
                            text = primitiveText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .jsonTreeIndentGuides(depth = depth, palette = palette)
                                .then(
                                    other = if (onCopyNode != null && enabled) {
                                        Modifier.clickable {
                                            if (isSelectionActive) {
                                                dismissSelection()
                                            } else {
                                                onCopyNode(copyLabel, rawValue)
                                            }
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(
                                    start = indent,
                                    end = trailingEndPadding,
                                    top = 2.dp,
                                    bottom = 2.dp,
                                ),
                        )
                    }
                }
                if (isStreaming) {
                    item(key = "compact_tree_streaming_footer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .jsonTreeIndentGuides(depth = 1, palette = palette)
                                .padding(start = JSON_TREE_INDENT_STEP, top = 4.dp),
                        ) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = palette.outlineVariant.copy(alpha = 0.6f),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 8.dp),
                            ) {
                                CommonPulsingDot(
                                    color = palette.primary,
                                    size = 6.dp,
                                )
                                Text(
                                    text = stringResource(id = R.string.apptrace_payload_auto_fetching_chunk),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val COMPACT_PREVIEW_JSON =
    """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dabda827434","name":"BD20008376"},"place":[{"id":"latitude","name":"23.8305781"},{"id":"longitude","name":"90.4148962"}]}"""

@Preview(name = "CommonCompactJsonTreeList — Light", showBackground = true, widthDp = 360, heightDp = 280)
@Composable
private fun CommonCompactJsonTreeListLightPreview() {
    val overrides = remember { mutableStateMapOf<Int, Boolean>() }
    val state by produceState<CompactJsonTreeState>(initialValue = CompactJsonTreeState(isLoading = true)) {
        value = CompactJsonTreeParser.parseStreaming(raw = COMPACT_PREVIEW_JSON, yieldMillis = 0L)
    }
    val scope = rememberCoroutineScope()
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val idx = state.index
        if (idx != null) {
            CommonCompactJsonTreeList(
                index = idx,
                defaultCollapsed = false,
                collapsedOverrides = overrides,
                searchQuery = "",
                palette = LocalAppTracePalette.current,
                isStreaming = false,
                modifier = Modifier.padding(all = 16.dp),
                onCopyNode = { _, _ -> scope.launch { } },
            )
        }
    }
}

@Preview(name = "CommonCompactJsonTreeList — Dark", showBackground = true, widthDp = 360, heightDp = 280)
@Composable
private fun CommonCompactJsonTreeListDarkPreview() {
    val overrides = remember { mutableStateMapOf<Int, Boolean>() }
    val state by produceState<CompactJsonTreeState>(initialValue = CompactJsonTreeState(isLoading = true)) {
        value = CompactJsonTreeParser.parseStreaming(raw = COMPACT_PREVIEW_JSON, yieldMillis = 0L)
    }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val idx = state.index
        if (idx != null) {
            CommonCompactJsonTreeList(
                index = idx,
                defaultCollapsed = false,
                collapsedOverrides = overrides,
                searchQuery = "channel",
                palette = LocalAppTracePalette.current,
                isStreaming = true,
                modifier = Modifier.padding(all = 16.dp),
            )
        }
    }
}
