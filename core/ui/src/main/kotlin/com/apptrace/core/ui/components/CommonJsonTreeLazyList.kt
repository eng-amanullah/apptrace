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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonPulsingDot
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal const val MAX_JSON_TREE_DEPTH = 64
private const val MAX_AUTO_PAGE_STEP = 5_000
private const val AUTO_PAGE_DELAY_MS = 32L

/**
 * Computes the next item limit for progressive auto-pagination using a fast adaptive ramp
 * so large arrays (thousands of items) finish in a few off-main ticks while keeping UI smooth.
 */
internal fun computeNextTreePageLimit(
    shown: Int,
    total: Int,
    pageSize: Int = AppTraceConstants.JSON_TREE_PAGE_SIZE,
): Int {
    if (total <= shown) return total
    val safeShown = shown.coerceAtLeast(minimumValue = 0)
    val step = maxOf(pageSize * 8, safeShown * 4).coerceAtMost(maximumValue = MAX_AUTO_PAGE_STEP)
    return (safeShown + step).coerceAtMost(maximumValue = total)
}

/**
 * Samples the leading prefix of [array] in O(1) time to detect object arrays without
 * iterating through tens of thousands of elements on every re-flatten.
 */
internal fun isLikelyObjectArray(
    array: JsonArray,
    sampleLimit: Int = AppTraceConstants.JSON_TREE_OBJECT_ARRAY_SAMPLE_SIZE,
): Boolean {
    val sampleSize = array.size.coerceAtMost(maximumValue = sampleLimit)
    if (sampleSize <= 0) return false
    for (i in 0 until sampleSize) {
        if (array[i] !is JsonObject) return false
    }
    return true
}

/**
 * Returns the next chunk limit when expanding a `ShowMore` boundary on scroll or tap.
 */
internal fun computeChunkPageLimit(
    shown: Int,
    total: Int,
    pageSize: Int = AppTraceConstants.JSON_TREE_PAGE_SIZE,
): Int {
    if (total <= shown) return total
    val safeShown = shown.coerceAtLeast(minimumValue = 0)
    return (safeShown + pageSize * 2).coerceAtMost(maximumValue = total)
}

/**
 * Returns true when a `ShowMore` row at [rowIndex] is inside the visible viewport or within
 * [prefetchItems] rows of the last visible item so chunked loading stays strictly on-demand.
 */
internal fun shouldAutoFetchShowMore(
    rowIndex: Int,
    lastVisibleItemIndex: Int,
    prefetchItems: Int = AppTraceConstants.JSON_TREE_SCROLL_PREFETCH_ITEMS,
): Boolean = (lastVisibleItemIndex >= 0) && (rowIndex <= lastVisibleItemIndex + prefetchItems)

internal sealed class JsonTreeLazyRow(val path: String, val depth: Int, val contentType: Int) {
    class ContainerStart(
        path: String,
        val keyName: String?,
        val isObject: Boolean,
        val count: Int,
        val isCollapsed: Boolean,
        depth: Int,
        val arrayIndex: Int? = null,
        val isObjectArray: Boolean = false,
    ) : JsonTreeLazyRow(path = path, depth = depth, contentType = 0)

    class ContainerEnd(
        path: String,
        depth: Int,
    ) : JsonTreeLazyRow(path = path, depth = depth, contentType = 1)

    class Primitive(
        path: String,
        val keyName: String?,
        val element: JsonPrimitive,
        depth: Int,
        val arrayIndex: Int? = null,
    ) : JsonTreeLazyRow(path = path, depth = depth, contentType = 2)

    class ShowMore(
        path: String,
        val shown: Int,
        val total: Int,
        depth: Int,
    ) : JsonTreeLazyRow(path = path, depth = depth, contentType = 3)
}

internal fun flattenJsonTreeRows(
    keyName: String?,
    element: JsonElement,
    path: String,
    depth: Int,
    @Suppress("UNUSED_PARAMETER") isLast: Boolean,
    collapsedNodes: Map<String, Boolean>,
    pageLimits: Map<String, Int>,
    out: MutableList<JsonTreeLazyRow>,
    maxRows: Int = Int.MAX_VALUE,
    maxDepth: Int = MAX_JSON_TREE_DEPTH,
    arrayIndex: Int? = null,
    emitContainerEnd: Boolean = true,
): Boolean {
    if (out.size >= maxRows) return false
    if (depth >= maxDepth) {
        out.add(
            JsonTreeLazyRow.Primitive(
                path = path,
                keyName = keyName,
                element = JsonPrimitive("… (max depth reached)"),
                depth = depth,
                arrayIndex = arrayIndex,
            ),
        )
        return true
    }
    when (element) {
        is JsonObject -> {
            val count = element.size
            val isCollapsed = collapsedNodes[path] ?: false
            out.add(
                JsonTreeLazyRow.ContainerStart(
                    path = path,
                    keyName = keyName,
                    isObject = true,
                    count = count,
                    isCollapsed = isCollapsed,
                    depth = depth,
                    arrayIndex = arrayIndex,
                ),
            )
            if (count > 0 && !isCollapsed) {
                val limit = (pageLimits[path] ?: AppTraceConstants.JSON_TREE_PAGE_SIZE)
                    .coerceAtMost(maximumValue = count)
                var idx = 0
                for ((k, v) in element.entries) {
                    if (idx >= limit) break
                    val completed = flattenJsonTreeRows(
                        keyName = k,
                        element = v,
                        path = "$path.$k",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        pageLimits = pageLimits,
                        out = out,
                        maxRows = maxRows,
                        maxDepth = maxDepth,
                        emitContainerEnd = emitContainerEnd,
                    )
                    if (!completed) return false
                    idx++
                }
                if (limit < count) {
                    out.add(
                        JsonTreeLazyRow.ShowMore(
                            path = path,
                            shown = limit,
                            total = count,
                            depth = depth,
                        ),
                    )
                }
                if (emitContainerEnd) {
                    out.add(
                        JsonTreeLazyRow.ContainerEnd(
                            path = path,
                            depth = depth,
                        ),
                    )
                }
            }
        }

        is JsonArray -> {
            val count = element.size
            val isCollapsed = collapsedNodes[path] ?: false
            val isObjectArray = isLikelyObjectArray(array = element)
            out.add(
                JsonTreeLazyRow.ContainerStart(
                    path = path,
                    keyName = keyName,
                    isObject = false,
                    count = count,
                    isCollapsed = isCollapsed,
                    depth = depth,
                    arrayIndex = arrayIndex,
                    isObjectArray = isObjectArray,
                ),
            )
            if (count > 0 && !isCollapsed) {
                val limit = (pageLimits[path] ?: AppTraceConstants.JSON_TREE_PAGE_SIZE)
                    .coerceAtMost(maximumValue = count)
                for (idx in 0 until limit) {
                    val completed = flattenJsonTreeRows(
                        keyName = null,
                        element = element[idx],
                        path = "$path[$idx]",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        pageLimits = pageLimits,
                        out = out,
                        maxRows = maxRows,
                        maxDepth = maxDepth,
                        arrayIndex = idx,
                        emitContainerEnd = emitContainerEnd,
                    )
                    if (!completed) return false
                }
                if (limit < count) {
                    out.add(
                        JsonTreeLazyRow.ShowMore(
                            path = path,
                            shown = limit,
                            total = count,
                            depth = depth,
                        ),
                    )
                }
                if (emitContainerEnd) {
                    out.add(
                        JsonTreeLazyRow.ContainerEnd(
                            path = path,
                            depth = depth,
                        ),
                    )
                }
            }
        }

        is JsonPrimitive -> {
            out.add(
                JsonTreeLazyRow.Primitive(
                    path = path,
                    keyName = keyName,
                    element = element,
                    depth = depth,
                    arrayIndex = arrayIndex,
                ),
            )
        }
    }
    return true
}

/**
 * Virtualized, crash-free JSON tree viewer backed by a flat [LazyColumn].
 * Shared by both Classic and Simple inspector interfaces so large payloads never stall or OOM.
 */
@Composable
fun CommonJsonTreeLazyList(
    element: JsonElement,
    collapsedNodes: MutableMap<String, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    useMaxHeightCap: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    loadMoreTrigger: Int = 0,
    expandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    enabled: Boolean = true,
    showScrollbar: Boolean = true,
    pageLimitsOverride: MutableMap<String, Int>? = null,
    isScrolling: () -> Boolean = { false },
    onPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    onFlatteningChange: ((isFlattening: Boolean) -> Unit)? = null,
    onMatchCountChange: ((count: Int) -> Unit)? = null,
    onCopyNode: ((label: String, value: String) -> Unit)? = null,
) {
    val internalPageLimits = remember(key1 = element) { mutableStateMapOf<String, Int>() }
    val pageLimits = pageLimitsOverride ?: internalPageLimits
    var isFlattening by remember(key1 = element) { mutableStateOf(value = false) }
    LaunchedEffect(key1 = isFlattening) {
        onFlatteningChange?.invoke(isFlattening)
    }
    val collapsedSnapshot by remember(key1 = element, key2 = collapsedNodes) {
        derivedStateOf { collapsedNodes.toMap() }
    }
    val limitsSnapshot by remember(key1 = element, key2 = pageLimits) {
        derivedStateOf { pageLimits.toMap() }
    }
    val syncRows = remember(key1 = element, key2 = collapsedSnapshot, key3 = limitsSnapshot) {
        if (limitsSnapshot.isNotEmpty()) return@remember null
        val previewOut = ArrayList<JsonTreeLazyRow>(AppTraceConstants.JSON_TREE_PAGE_SIZE)
        val completed = flattenJsonTreeRows(
            keyName = null,
            element = element,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = collapsedSnapshot,
            pageLimits = limitsSnapshot,
            out = previewOut,
            maxRows = AppTraceConstants.JSON_TREE_PAGE_SIZE,
            emitContainerEnd = false,
        )
        if (completed) previewOut else null
    }
    @Suppress("ProduceStateDoesNotAssignValue")
    val rows by produceState(
        initialValue = syncRows ?: emptyList(),
        key1 = element,
        key2 = collapsedSnapshot,
        key3 = limitsSnapshot,
    ) {
        if (syncRows != null) {
            value = syncRows
            isFlattening = false
            return@produceState
        }
        isFlattening = true
        val computed = withContext(context = Dispatchers.Default) {
            try {
                ArrayList<JsonTreeLazyRow>(128).also { list ->
                    flattenJsonTreeRows(
                        keyName = null,
                        element = element,
                        path = "$",
                        depth = 0,
                        isLast = true,
                        collapsedNodes = collapsedSnapshot,
                        pageLimits = limitsSnapshot,
                        out = list,
                        emitContainerEnd = false,
                    )
                }
            } catch (_: OutOfMemoryError) {
                clearLargeJsonCache()
                value
            }
        }
        value = computed
        isFlattening = false
    }
    val indexedShowMore = remember(key1 = rows) {
        val found = ArrayList<Pair<Int, JsonTreeLazyRow.ShowMore>>(4)
        for (i in rows.indices) {
            val row = rows[i]
            if (row is JsonTreeLazyRow.ShowMore) {
                found.add(i to row)
            }
        }
        found
    }
    val pendingShowMore = remember(key1 = indexedShowMore) {
        indexedShowMore.map { (_, row) -> row }
    }
    LaunchedEffect(key1 = pendingShowMore, key2 = rows.size, key3 = isFlattening) {
        if (isFlattening || rows.isEmpty()) return@LaunchedEffect
        if (pendingShowMore.isEmpty()) {
            onPaginationChange?.invoke(rows.size, rows.size)
        } else {
            onPaginationChange?.invoke(
                pendingShowMore.sumOf { it.shown },
                pendingShowMore.sumOf { it.total },
            )
        }
    }
    // True on-demand chunk fetching: only expand a ShowMore boundary when the user
    // scrolls near it so arbitrarily large JSON payloads never materialize 100% in RAM.
    LaunchedEffect(element, indexedShowMore, autoPaginate, listState) {
        if (!autoPaginate || indexedShowMore.isEmpty()) return@LaunchedEffect
        val toExpand = snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            indexedShowMore.firstOrNull { (rowIndex, _) ->
                shouldAutoFetchShowMore(rowIndex = rowIndex, lastVisibleItemIndex = lastVisible)
            }?.second
        }.first { it != null } ?: return@LaunchedEffect
        snapshotFlow { !isScrolling() }.first { it }
        delay(timeMillis = AUTO_PAGE_DELAY_MS)
        snapshotFlow { !isScrolling() }.first { it }
        pageLimits[toExpand.path] = computeChunkPageLimit(
            shown = toExpand.shown,
            total = toExpand.total,
            pageSize = AppTraceConstants.JSON_TREE_PAGE_SIZE,
        )
    }
    LaunchedEffect(key1 = loadMoreTrigger) {
        if (loadMoreTrigger <= 0) return@LaunchedEffect
        val next = pendingShowMore.firstOrNull() ?: return@LaunchedEffect
        pageLimits[next.path] = computeChunkPageLimit(
            shown = next.shown,
            total = next.total,
            pageSize = AppTraceConstants.JSON_TREE_PAGE_SIZE,
        )
    }
    LaunchedEffect(key1 = expandAllTrigger) {
        if (expandAllTrigger <= 0) return@LaunchedEffect
        if (pendingShowMore.isEmpty()) return@LaunchedEffect
        pendingShowMore.forEach { row ->
            pageLimits[row.path] = computeChunkPageLimit(
                shown = row.shown,
                total = row.total,
                pageSize = AppTraceConstants.JSON_TREE_PAGE_SIZE * 2,
            )
        }
    }
    val cleanQuery = searchQuery.trim()
    val matchingRowIndices = remember(key1 = rows, key2 = cleanQuery) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else {
            val out = ArrayList<Int>(32)
            for (i in rows.indices) {
                val r = rows[i]
                val matched = when (r) {
                    is JsonTreeLazyRow.ContainerStart ->
                        r.keyName?.containsIgnoreCase(other = cleanQuery) == true
                    is JsonTreeLazyRow.Primitive ->
                        r.keyName?.containsIgnoreCase(other = cleanQuery) == true ||
                            r.element.content.containsIgnoreCase(other = cleanQuery)
                    else -> false
                }
                if (matched) out.add(i)
            }
            out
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
    LaunchedEffect(matchNavNonce, activeMatchedRowIndex, cleanQuery, rows.size) {
        if (cleanQuery.isNotEmpty() && activeMatchedRowIndex in rows.indices) {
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
                itemsIndexed(
                    items = rows,
                    key = { index, row -> "${row.contentType}:${row.path}_$index" },
                    contentType = { _, row -> row.contentType },
                ) { index, row ->
                    val indent = JSON_TREE_INDENT_STEP * row.depth
                    val trailingEndPadding = if (index == 0) 64.dp else 0.dp
                    val isActiveMatchRow = index == activeMatchedRowIndex
                    when (row) {
                        is JsonTreeLazyRow.ContainerStart -> {
                            val isEmpty = row.count == 0
                            val summary = when {
                                row.isObject && row.count == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
                                row.isObject -> stringResource(id = R.string.apptrace_db_keys_count, row.count)
                                row.isObjectArray && row.count == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
                                row.isObjectArray -> stringResource(id = R.string.apptrace_json_objects_count, row.count)
                                row.count == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
                                else -> stringResource(id = R.string.apptrace_db_items_count, row.count)
                            }
                            val startText = remember(
                                row.path,
                                row.isCollapsed,
                                searchQuery,
                                palette,
                                isActiveMatchRow,
                                summary,
                            ) {
                                buildAnnotatedString {
                                    when {
                                        row.keyName != null -> {
                                            appendJsonHighlighted(
                                                text = "\"${row.keyName}\"",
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
                                                append(text = if (row.isObject) "{}" else "[]")
                                                pop()
                                            } else {
                                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                                append(text = if (row.isObject) "{ $summary }" else "[$summary]")
                                                pop()
                                            }
                                        }
                                        row.arrayIndex != null -> {
                                            pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                            append(text = "[${row.arrayIndex}] ")
                                            if (isEmpty) {
                                                append(text = if (row.isObject) "{}" else "[]")
                                            } else {
                                                append(text = if (row.isObject) "{ $summary }" else "[$summary]")
                                            }
                                            pop()
                                        }
                                        row.isObject -> {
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
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .jsonTreeIndentGuides(depth = row.depth, palette = palette)
                                    .then(
                                        other = if (!isEmpty && enabled) {
                                            Modifier.clickable {
                                                if (isSelectionActive) {
                                                    dismissSelection()
                                                } else {
                                                    collapsedNodes[row.path] = !row.isCollapsed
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
                                )
                            }
                        }

                        is JsonTreeLazyRow.ContainerEnd -> Unit

                        is JsonTreeLazyRow.ShowMore -> {
                            if (autoPaginate) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .jsonTreeIndentGuides(depth = row.depth + 1, palette = palette)
                                        .clickable {
                                            pageLimits[row.path] = computeChunkPageLimit(
                                                shown = row.shown,
                                                total = row.total,
                                                pageSize = AppTraceConstants.JSON_TREE_PAGE_SIZE,
                                            )
                                        }
                                        .padding(
                                            start = indent + JSON_TREE_INDENT_STEP,
                                            top = 4.dp,
                                        ),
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
                            } else {
                                Text(
                                    text = stringResource(
                                        id = R.string.apptrace_payload_tap_load_more,
                                        row.shown,
                                        row.total,
                                    ),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .jsonTreeIndentGuides(depth = row.depth + 1, palette = palette)
                                        .clickable {
                                            pageLimits[row.path] = (row.shown + AppTraceConstants.JSON_TREE_PAGE_SIZE * 2)
                                                .coerceAtMost(maximumValue = row.total)
                                        }
                                        .padding(
                                            start = indent + JSON_TREE_INDENT_STEP,
                                            top = 6.dp,
                                            bottom = 6.dp,
                                        ),
                                )
                            }
                        }

                        is JsonTreeLazyRow.Primitive -> {
                            val valueColor = when {
                                row.element is JsonNull -> palette.error
                                row.element.isString -> palette.primary
                                row.element.content == "true" || row.element.content == "false" -> palette.primary
                                else -> palette.warning
                            }
                            val boldVal = row.element is JsonNull ||
                                (!row.element.isString && (row.element.content == "true" || row.element.content == "false"))
                            val valueText = if (row.element.isString) "\"${row.element.content}\"" else row.element.content
                            val primitiveText = remember(
                                row.path,
                                searchQuery,
                                palette,
                                isActiveMatchRow,
                            ) {
                                buildAnnotatedString {
                                    if (row.keyName != null) {
                                        appendJsonHighlighted(
                                            text = "\"${row.keyName}\"",
                                            baseColor = palette.success,
                                            query = searchQuery,
                                            palette = palette,
                                            bold = false,
                                            isActiveMatch = isActiveMatchRow,
                                        )
                                        pushStyle(SpanStyle(color = palette.onSurface))
                                        append(text = ": ")
                                        pop()
                                    } else if (row.arrayIndex != null) {
                                        pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                        append(text = "[${row.arrayIndex}] ")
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
                            val copyLabel = row.keyName ?: row.arrayIndex?.let { "[$it]" } ?: "value"
                            Text(
                                text = primitiveText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .jsonTreeIndentGuides(depth = row.depth, palette = palette)
                                    .then(
                                        other = if (onCopyNode != null && enabled) {
                                            Modifier.clickable {
                                                if (isSelectionActive) {
                                                    dismissSelection()
                                                } else {
                                                    onCopyNode(copyLabel, row.element.content)
                                                }
                                            }
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(
                                        start = indent,
                                        top = 2.dp,
                                        bottom = 2.dp,
                                    ),
                            )
                        }
                    }
                }
                if (isFlattening && rows.isEmpty()) {
                    item(key = "tree_flattening_shimmer") {
                        CommonJsonShimmer(
                            palette = palette,
                            lineCount = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

private const val PREVIEW_SAMPLE_JSON =
    """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dabda827434","name":"BD20008376"},"place":[{"id":"latitude","name":"23.8305781"},{"id":"longitude","name":"90.4148962"}]}"""

@Preview(name = "CommonJsonTreeLazyList — Light", showBackground = true, widthDp = 360, heightDp = 280)
@Composable
private fun CommonJsonTreeLazyListLightPreview() {
    val sample = remember { Json.parseToJsonElement(string = PREVIEW_SAMPLE_JSON) }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonJsonTreeLazyList(
            element = sample,
            collapsedNodes = collapsed,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "CommonJsonTreeLazyList — Dark", showBackground = true, widthDp = 360, heightDp = 280)
@Composable
private fun CommonJsonTreeLazyListDarkPreview() {
    val sample = remember { Json.parseToJsonElement(string = PREVIEW_SAMPLE_JSON) }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonJsonTreeLazyList(
            element = sample,
            collapsedNodes = collapsed,
            searchQuery = "channel",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
