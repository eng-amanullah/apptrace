package com.apptrace.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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

internal sealed class JsonTreeLazyRow(val stableKey: String, val depth: Int, val contentType: Int) {
    class ContainerStart(
        val path: String,
        val keyName: String?,
        val isObject: Boolean,
        val count: Int,
        val isCollapsed: Boolean,
        val isLast: Boolean,
        depth: Int,
    ) : JsonTreeLazyRow(stableKey = "s:$path", depth = depth, contentType = 0)

    class ContainerEnd(
        val path: String,
        val isObject: Boolean,
        val isLast: Boolean,
        depth: Int,
    ) : JsonTreeLazyRow(stableKey = "e:$path", depth = depth, contentType = 1)

    class Primitive(
        val path: String,
        val keyName: String?,
        val element: JsonPrimitive,
        val isLast: Boolean,
        depth: Int,
    ) : JsonTreeLazyRow(stableKey = "p:$path", depth = depth, contentType = 2)

    class ShowMore(
        val path: String,
        val shown: Int,
        val total: Int,
        depth: Int,
    ) : JsonTreeLazyRow(stableKey = "m:$path", depth = depth, contentType = 3)
}

internal fun flattenJsonTreeRows(
    keyName: String?,
    element: JsonElement,
    path: String,
    depth: Int,
    isLast: Boolean,
    collapsedNodes: Map<String, Boolean>,
    pageLimits: Map<String, Int>,
    out: MutableList<JsonTreeLazyRow>,
    maxRows: Int = Int.MAX_VALUE,
    maxDepth: Int = MAX_JSON_TREE_DEPTH,
): Boolean {
    if (out.size >= maxRows) return false
    if (depth >= maxDepth) {
        out.add(
            JsonTreeLazyRow.Primitive(
                path = path,
                keyName = keyName,
                element = JsonPrimitive("… (max depth reached)"),
                isLast = isLast,
                depth = depth,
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
                    isLast = isLast,
                    depth = depth,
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
                out.add(
                    JsonTreeLazyRow.ContainerEnd(
                        path = path,
                        isObject = true,
                        isLast = isLast,
                        depth = depth,
                    ),
                )
            }
        }

        is JsonArray -> {
            val count = element.size
            val isCollapsed = collapsedNodes[path] ?: false
            out.add(
                JsonTreeLazyRow.ContainerStart(
                    path = path,
                    keyName = keyName,
                    isObject = false,
                    count = count,
                    isCollapsed = isCollapsed,
                    isLast = isLast,
                    depth = depth,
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
                out.add(
                    JsonTreeLazyRow.ContainerEnd(
                        path = path,
                        isObject = false,
                        isLast = isLast,
                        depth = depth,
                    ),
                )
            }
        }

        is JsonPrimitive -> {
            out.add(
                JsonTreeLazyRow.Primitive(
                    path = path,
                    keyName = keyName,
                    element = element,
                    isLast = isLast,
                    depth = depth,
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
    onMatchCountChange: ((count: Int) -> Unit)? = null,
) {
    val internalPageLimits = remember(key1 = element) { mutableStateMapOf<String, Int>() }
    val pageLimits = pageLimitsOverride ?: internalPageLimits
    var isFlattening by remember(key1 = element) { mutableStateOf(value = false) }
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
                )
            }
        }
        value = computed
        isFlattening = false
    }
    val pendingShowMore = remember(key1 = rows) {
        rows.filterIsInstance<JsonTreeLazyRow.ShowMore>()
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
    LaunchedEffect(key1 = element, key2 = pendingShowMore, key3 = autoPaginate) {
        if (!autoPaginate || pendingShowMore.isEmpty()) return@LaunchedEffect
        snapshotFlow { !isScrolling() }.first { it }
        delay(timeMillis = AUTO_PAGE_DELAY_MS)
        snapshotFlow { !isScrolling() }.first { it }
        pendingShowMore.forEach { pending ->
            pageLimits[pending.path] = computeNextTreePageLimit(
                shown = pending.shown,
                total = pending.total,
                pageSize = AppTraceConstants.JSON_TREE_PAGE_SIZE,
            )
        }
    }
    LaunchedEffect(key1 = loadMoreTrigger) {
        if (loadMoreTrigger <= 0) return@LaunchedEffect
        val next = pendingShowMore.firstOrNull() ?: return@LaunchedEffect
        pageLimits[next.path] = (next.shown + AppTraceConstants.JSON_TREE_PAGE_SIZE * 2)
            .coerceAtMost(maximumValue = next.total)
    }
    LaunchedEffect(key1 = expandAllTrigger) {
        if (expandAllTrigger <= 0) return@LaunchedEffect
        if (pendingShowMore.isEmpty()) return@LaunchedEffect
        pendingShowMore.forEach { row ->
            pageLimits[row.path] = row.total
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
    val activeMatchedRowKey = rows.getOrNull(index = activeMatchedRowIndex)?.stableKey
    LaunchedEffect(matchNavNonce, activeMatchedRowIndex, cleanQuery, rows.size) {
        if (cleanQuery.isNotEmpty() && activeMatchedRowIndex in rows.indices) {
            if (matchNavNonce > 0) {
                listState.animateScrollToItem(index = activeMatchedRowIndex, scrollOffset = -80)
            } else {
                listState.scrollToItem(index = activeMatchedRowIndex, scrollOffset = -80)
            }
        }
    }
    Box(modifier = modifier.fillMaxWidth()) {
        SelectionContainer(modifier = Modifier.fillMaxWidth()) {
            LazyColumn(
                state = listState,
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
                    items = rows,
                    key = { it.stableKey },
                    contentType = { it.contentType },
                ) { row ->
                    val indent = (row.depth * 14).dp
                    val isActiveMatchRow = activeMatchedRowKey != null && activeMatchedRowKey == row.stableKey
                    when (row) {
                        is JsonTreeLazyRow.ContainerStart -> {
                            val isEmpty = row.count == 0
                            val trailingComma = if (row.isLast) "" else ","
                            val openBrace = if (row.isObject) "{" else "["
                            val closeBrace = if (row.isObject) "}" else "]"
                            val summary = if (row.isObject) {
                                if (row.count == 1) "1 key" else "${row.count} keys"
                            } else {
                                if (row.count == 1) "1 item" else "${row.count} items"
                            }
                            val startText = remember(
                                row.stableKey,
                                row.isCollapsed,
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
                                        append(text = ": ")
                                    }
                                    append(text = openBrace)
                                    if (isEmpty) {
                                        append(text = "$closeBrace$trailingComma")
                                    } else if (row.isCollapsed) {
                                        append(text = " … $summary $closeBrace$trailingComma")
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        other = if (!isEmpty && enabled) {
                                            Modifier.clickable {
                                                collapsedNodes[row.path] = !row.isCollapsed
                                            }
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(
                                        start = 16.dp + indent,
                                        end = 16.dp,
                                        top = 1.dp,
                                        bottom = 1.dp,
                                    ),
                            ) {
                                if (!isEmpty) {
                                    Icon(
                                        imageVector = if (row.isCollapsed) {
                                            Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = if (row.isCollapsed) {
                                            stringResource(id = R.string.apptrace_studio_expand)
                                        } else {
                                            stringResource(id = R.string.apptrace_studio_collapse)
                                        },
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(size = 14.dp),
                                    )
                                }
                                Text(
                                    text = startText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = palette.onSurfaceVariant,
                                    modifier = if (isEmpty) Modifier.padding(start = 14.dp) else Modifier,
                                )
                            }
                        }

                        is JsonTreeLazyRow.ContainerEnd -> {
                            val closeBrace = if (row.isObject) "}" else "]"
                            val trailingComma = if (row.isLast) "" else ","
                            Text(
                                text = "$closeBrace$trailingComma",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(start = 16.dp + indent + 14.dp, end = 16.dp),
                            )
                        }

                        is JsonTreeLazyRow.ShowMore -> {
                            if (autoPaginate) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 16.dp + indent + 14.dp,
                                            end = 16.dp,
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            pageLimits[row.path] = (row.shown + AppTraceConstants.JSON_TREE_PAGE_SIZE * 2)
                                                .coerceAtMost(maximumValue = row.total)
                                        }
                                        .padding(
                                            start = 16.dp + indent + 18.dp,
                                            end = 16.dp,
                                            top = 6.dp,
                                            bottom = 6.dp,
                                        ),
                                )
                            }
                        }

                        is JsonTreeLazyRow.Primitive -> {
                            val trailingComma = if (row.isLast) "" else ","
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
                                row.stableKey,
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
                                        append(text = ": ")
                                    }
                                    appendJsonHighlighted(
                                        text = valueText,
                                        baseColor = valueColor,
                                        query = searchQuery,
                                        palette = palette,
                                        bold = boldVal,
                                        isActiveMatch = isActiveMatchRow,
                                    )
                                    append(text = trailingComma)
                                }
                            }
                            Text(
                                text = primitiveText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 16.dp + indent + 14.dp,
                                        end = 16.dp,
                                        top = 1.dp,
                                        bottom = 1.dp,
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

@Preview(name = "CommonJsonTreeLazyList — Light", showBackground = true, widthDp = 360, heightDp = 220)
@Composable
private fun CommonJsonTreeLazyListLightPreview() {
    val sample = remember {
        Json.parseToJsonElement(string = """{"id":1,"name":"AppTrace","active":true,"tags":["qa","dev"]}""")
    }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonJsonTreeLazyList(
            element = sample,
            collapsedNodes = collapsed,
            searchQuery = "name",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "CommonJsonTreeLazyList — Dark", showBackground = true, widthDp = 360, heightDp = 220)
@Composable
private fun CommonJsonTreeLazyListDarkPreview() {
    val sample = remember {
        Json.parseToJsonElement(string = """{"id":1,"name":"AppTrace","active":false,"tags":["qa","dev"]}""")
    }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonJsonTreeLazyList(
            element = sample,
            collapsedNodes = collapsed,
            searchQuery = "qa",
            palette = LocalAppTracePalette.current,
        )
    }
}
