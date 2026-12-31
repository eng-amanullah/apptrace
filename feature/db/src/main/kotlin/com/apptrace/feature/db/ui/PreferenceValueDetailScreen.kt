package com.apptrace.feature.db.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.JSON_TREE_INDENT_STEP
import com.apptrace.core.ui.components.jsonTreeContainerColor
import com.apptrace.core.ui.components.jsonTreeIndentGuides
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.db.model.PrefTreeRow
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.Locale

private fun flattenPrefJson(
    element: JsonElement,
    collapsedNodes: Map<String, Boolean>,
    keyName: String? = null,
    path: String = "$",
    depth: Int = 0,
    isLast: Boolean = true,
    out: MutableList<PrefTreeRow> = mutableListOf(),
    arrayIndex: Int? = null,
): List<PrefTreeRow> {
    when (element) {
        is JsonObject -> {
            val isCollapsed = collapsedNodes[path] == true
            out.add(
                PrefTreeRow.ContainerStart(
                    stableKey = "${path}_start",
                    path = path,
                    keyName = keyName,
                    isObject = true,
                    count = element.size,
                    isLast = isLast,
                    isCollapsed = isCollapsed,
                    depth = depth,
                    arrayIndex = arrayIndex,
                ),
            )
            if (!isCollapsed && element.isNotEmpty()) {
                val entries = element.entries.toList()
                entries.forEachIndexed { idx, (k, v) ->
                    flattenPrefJson(
                        element = v,
                        collapsedNodes = collapsedNodes,
                        keyName = k,
                        path = "$path.$k",
                        depth = depth + 1,
                        isLast = idx == entries.lastIndex,
                        out = out,
                    )
                }
            }
        }
        is JsonArray -> {
            val isCollapsed = collapsedNodes[path] == true
            val isObjectArray = element.isNotEmpty() && element.all { it is JsonObject }
            out.add(
                PrefTreeRow.ContainerStart(
                    stableKey = "${path}_start",
                    path = path,
                    keyName = keyName,
                    isObject = false,
                    count = element.size,
                    isLast = isLast,
                    isCollapsed = isCollapsed,
                    depth = depth,
                    arrayIndex = arrayIndex,
                    isObjectArray = isObjectArray,
                ),
            )
            if (!isCollapsed && element.isNotEmpty()) {
                element.forEachIndexed { idx, item ->
                    flattenPrefJson(
                        element = item,
                        collapsedNodes = collapsedNodes,
                        keyName = null,
                        path = "$path[$idx]",
                        depth = depth + 1,
                        isLast = idx == element.lastIndex,
                        out = out,
                        arrayIndex = idx,
                    )
                }
            }
        }
        is JsonPrimitive -> {
            out.add(
                PrefTreeRow.Primitive(
                    stableKey = path,
                    keyName = keyName,
                    element = element,
                    isLast = isLast,
                    depth = depth,
                    arrayIndex = arrayIndex,
                ),
            )
        }
    }
    return out
}

private fun collectAllContainerPaths(
    element: JsonElement,
    path: String = "$",
    out: MutableList<String> = mutableListOf(),
): List<String> {
    when (element) {
        is JsonObject -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEach { (k, v) -> collectAllContainerPaths(v, "$path.$k", out) }
            }
        }
        is JsonArray -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEachIndexed { idx, item -> collectAllContainerPaths(item, "$path[$idx]", out) }
            }
        }
        else -> Unit
    }
    return out
}

private fun AnnotatedString.Builder.appendHighlighted(
    text: String,
    baseColor: Color,
    query: String,
    palette: AppTracePalette,
    isActiveMatch: Boolean = false,
) {
    val cleanQuery = query.trim()
    val baseStyle = SpanStyle(color = baseColor)
    if (cleanQuery.isEmpty()) {
        pushStyle(baseStyle)
        append(text)
        pop()
        return
    }
    val lowerText = text.lowercase(Locale.US)
    val lowerQuery = cleanQuery.lowercase(Locale.US)
    var cursor = 0
    while (cursor < text.length) {
        val hit = lowerText.indexOf(lowerQuery, startIndex = cursor)
        if (hit < 0) {
            pushStyle(baseStyle)
            append(text.substring(cursor))
            pop()
            break
        }
        if (hit > cursor) {
            pushStyle(baseStyle)
            append(text.substring(cursor, hit))
            pop()
        }
        pushStyle(
            SpanStyle(
                color = if (isActiveMatch) palette.onPrimary else palette.warning,
                background = if (isActiveMatch) palette.primary else palette.warningSoft,
                fontWeight = FontWeight.Medium,
            ),
        )
        append(text.substring(hit, hit + lowerQuery.length))
        pop()
        cursor = hit + lowerQuery.length
    }
}

/**
 * Full-screen expanded JSON tree viewer for SharedPreferences / DataStore values,
 * matching the Preference Value Detail layout with vertical indent guides, inline search bar,
 * match navigation, expand/collapse all, and copy action.
 */
@Composable
fun PreferenceValueDetailScreen(
    storeName: String,
    prefKey: String,
    prefValue: String,
    valueType: String,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    var searchOpen by remember { mutableStateOf(value = false) }
    var searchQuery by remember { mutableStateOf(value = "") }
    var activeMatchIndex by remember { mutableIntStateOf(value = 0) }
    var matchNavNonce by remember { mutableIntStateOf(value = 0) }
    var treeVersion by remember { mutableIntStateOf(value = 0) }
    val collapsedNodes = rememberSaveable(prefKey, prefValue.length, saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }

    val jsonState = rememberAsyncJsonState(raw = prefValue)
    val parsedJson = jsonState.parsed
    val listState = rememberLazyListState()

    val isSmallValue = prefValue.length <= AppTraceConstants.ASYNC_JSON_SYNC_THRESHOLD_CHARS
    val syncRows = remember(key1 = parsedJson, key2 = treeVersion, key3 = isSmallValue) {
        if (parsedJson != null && isSmallValue) {
            flattenPrefJson(element = parsedJson, collapsedNodes = collapsedNodes.toMap())
        } else {
            emptyList()
        }
    }
    @Suppress("ProduceStateDoesNotAssignValue")
    val asyncRows by produceState(
        initialValue = emptyList<PrefTreeRow>(),
        key1 = parsedJson,
        key2 = treeVersion,
        key3 = isSmallValue,
    ) {
        value = if (parsedJson == null || isSmallValue) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                flattenPrefJson(element = parsedJson, collapsedNodes = collapsedNodes.toMap())
            }
        }
    }
    val rows = if (isSmallValue) syncRows else asyncRows

    val syncTextLines = remember(key1 = prefValue, key2 = parsedJson == null, key3 = isSmallValue) {
        if (parsedJson == null && !jsonState.isLoading && isSmallValue) {
            prefValue.split('\n')
        } else {
            emptyList()
        }
    }
    @Suppress("ProduceStateDoesNotAssignValue")
    val asyncTextLines by produceState(
        initialValue = emptyList<String>(),
        key1 = parsedJson == null && !jsonState.isLoading,
        key2 = prefValue.length,
        key3 = isSmallValue,
    ) {
        value = if (parsedJson != null || jsonState.isLoading || isSmallValue) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                prefValue.split('\n')
            }
        }
    }
    val textLines = if (isSmallValue) syncTextLines else asyncTextLines

    val cleanQuery = searchQuery.trim()
    val matchedIndices = remember(cleanQuery, rows, textLines, parsedJson != null) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else if (parsedJson != null) {
            rows.indices.filter { idx ->
                rows[idx].searchText.containsIgnoreCase(other = cleanQuery)
            }
        } else {
            textLines.indices.filter { idx ->
                textLines[idx].containsIgnoreCase(other = cleanQuery)
            }
        }
    }

    LaunchedEffect(key1 = cleanQuery, key2 = matchedIndices.size) {
        activeMatchIndex = 0
    }

    val activeTargetIndex = matchedIndices.getOrNull(activeMatchIndex) ?: -1
    LaunchedEffect(
        activeTargetIndex,
        activeMatchIndex,
        cleanQuery,
        matchNavNonce,
    ) {
        if (cleanQuery.isNotEmpty() && activeTargetIndex >= 0) {
            if (matchNavNonce > 0) {
                listState.animateScrollToItem(index = activeTargetIndex, scrollOffset = -80)
            } else {
                listState.scrollToItem(index = activeTargetIndex, scrollOffset = -80)
            }
        }
    }

    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary
    val guideColor = palette.outlineVariant.copy(alpha = 0.6f)

    CommonScaffold(
        title = prefKey,
        subtitle = stringResource(
            id = if (parsedJson != null) {
                R.string.apptrace_storage_pref_subtitle_json
            } else {
                R.string.apptrace_storage_pref_subtitle_plain
            },
            storeName,
            valueType,
        ),
        palette = palette,
        onBackClick = onBack,
        showScrollJumpControls = !jsonState.isLoading,
        listState = listState,
        actions = {
            IconButton(
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                },
            ) {
                Icon(
                    imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.apptrace_action_search),
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            if (parsedJson != null) {
                val allCollapsed = collapsedNodes.isNotEmpty() && collapsedNodes.values.any { it }
                IconButton(
                    onClick = {
                        if (allCollapsed) {
                            collapsedNodes.clear()
                        } else {
                            collectAllContainerPaths(parsedJson).forEach { path ->
                                collapsedNodes[path] = true
                            }
                        }
                        treeVersion++
                    },
                ) {
                    Icon(
                        imageVector = if (allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                        contentDescription = stringResource(
                            id = if (allCollapsed) R.string.apptrace_studio_expand else R.string.apptrace_studio_collapse,
                        ),
                        tint = headerIconTint,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            }
            IconButton(
                onClick = {
                    onIntent(
                        InspectorIntent.CopyText(
                            label = "$storeName · $prefKey",
                            text = prefValue,
                        ),
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_action_copy),
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
        },
        headerBottomContent = {
            AnimatedVisibility(visible = searchOpen) {
                DisableSelection {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(color = palette.surface),
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = palette.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(size = 18.dp),
                            )
                            Box(modifier = Modifier.weight(weight = 1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(id = R.string.apptrace_db_pref_search_hint),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = palette.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = palette.onSurfaceVariant,
                                    ),
                                    cursorBrush = SolidColor(value = palette.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (cleanQuery.isNotEmpty()) {
                                Text(
                                    text = if (matchedIndices.isEmpty()) {
                                        "0 / 0"
                                    } else {
                                        "${activeMatchIndex + 1} / ${matchedIndices.size}"
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.primary,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                                IconButton(
                                    enabled = matchedIndices.isNotEmpty(),
                                    onClick = {
                                        if (matchedIndices.isNotEmpty()) {
                                            activeMatchIndex = if (activeMatchIndex <= 0) {
                                                matchedIndices.lastIndex
                                            } else {
                                                activeMatchIndex - 1
                                            }
                                            matchNavNonce++
                                        }
                                    },
                                    modifier = Modifier.size(size = 24.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = stringResource(id = R.string.apptrace_previous_match),
                                        tint = palette.primary,
                                        modifier = Modifier.size(size = 18.dp),
                                    )
                                }
                                IconButton(
                                    enabled = matchedIndices.isNotEmpty(),
                                    onClick = {
                                        if (matchedIndices.isNotEmpty()) {
                                            activeMatchIndex = (activeMatchIndex + 1) % matchedIndices.size
                                            matchNavNonce++
                                        }
                                    },
                                    modifier = Modifier.size(size = 24.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = stringResource(id = R.string.apptrace_next_match),
                                        tint = palette.primary,
                                        modifier = Modifier.size(size = 18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) {
            HorizontalDivider(thickness = 1.dp, color = guideColor)
            if (jsonState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 16.dp),
                ) {
                    CommonJsonShimmer(palette = palette, lineCount = 10)
                }
            } else {
                SelectionContainer(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(weight = 1f)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    if (parsedJson != null) {
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = jsonTreeContainerColor(palette = palette),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(all = 12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                itemsIndexed(
                                    items = rows,
                                    key = { index, row -> "${row.stableKey}_$index" },
                                ) { idx, row ->
                                    val indent = JSON_TREE_INDENT_STEP * row.depth
                                    val isActiveMatchRow = idx == activeTargetIndex
                                    when (row) {
                                        is PrefTreeRow.ContainerStart -> {
                                            val isEmpty = row.count == 0
                                            val summary = when {
                                                row.isObject && row.count == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
                                                row.isObject -> stringResource(id = R.string.apptrace_db_keys_count, row.count)
                                                row.isObjectArray && row.count == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
                                                row.isObjectArray -> stringResource(id = R.string.apptrace_json_objects_count, row.count)
                                                row.count == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
                                                else -> stringResource(id = R.string.apptrace_db_items_count, row.count)
                                            }
                                            val text = remember(row, searchQuery, palette, isActiveMatchRow, summary) {
                                                buildAnnotatedString {
                                                    when {
                                                        row.keyName != null -> {
                                                            appendHighlighted(
                                                                text = "\"${row.keyName}\"",
                                                                baseColor = palette.success,
                                                                query = searchQuery,
                                                                palette = palette,
                                                                isActiveMatch = isActiveMatchRow,
                                                            )
                                                            pushStyle(SpanStyle(color = palette.onSurface))
                                                            append(": ")
                                                            if (isEmpty) {
                                                                append(if (row.isObject) "{}" else "[]")
                                                                pop()
                                                            } else {
                                                                pop()
                                                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                                                append(if (row.isObject) "{ $summary }" else "[$summary]")
                                                                pop()
                                                            }
                                                        }
                                                        row.arrayIndex != null -> {
                                                            pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                                            append("[${row.arrayIndex}] ")
                                                            if (isEmpty) {
                                                                append(if (row.isObject) "{}" else "[]")
                                                            } else {
                                                                append(if (row.isObject) "{ $summary }" else "[$summary]")
                                                            }
                                                            pop()
                                                        }
                                                        row.isObject -> {
                                                            if (isEmpty) {
                                                                pushStyle(SpanStyle(color = palette.onSurface))
                                                                append("{}")
                                                                pop()
                                                            } else {
                                                                pushStyle(SpanStyle(color = palette.onSurface))
                                                                append("{ ")
                                                                pop()
                                                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                                                append(summary)
                                                                pop()
                                                                pushStyle(SpanStyle(color = palette.onSurface))
                                                                append(" }")
                                                                pop()
                                                            }
                                                        }
                                                        else -> {
                                                            if (isEmpty) {
                                                                pushStyle(SpanStyle(color = palette.onSurface))
                                                                append("[]")
                                                                pop()
                                                            } else {
                                                                pushStyle(SpanStyle(color = palette.onSurface))
                                                                append("[")
                                                                pop()
                                                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                                                append(summary)
                                                                pop()
                                                                pushStyle(SpanStyle(color = palette.onSurface))
                                                                append("]")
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
                                                        other = if (!isEmpty) {
                                                            Modifier.clickable {
                                                                collapsedNodes[row.path] = !row.isCollapsed
                                                                treeVersion++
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
                                            ) {
                                                Text(
                                                    text = text,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    lineHeight = 18.sp,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            }
                                        }
                                        is PrefTreeRow.ContainerEnd -> Unit
                                        is PrefTreeRow.Primitive -> {
                                            val isBoolean = !row.element.isString && (
                                                row.element.content == "true" || row.element.content == "false"
                                                )
                                            val valColor = when {
                                                row.element is JsonNull -> palette.error
                                                row.element.isString -> palette.primary
                                                isBoolean -> palette.primary
                                                else -> palette.warning
                                            }
                                            val text = remember(row, searchQuery, palette, isActiveMatchRow) {
                                                buildAnnotatedString {
                                                    if (row.keyName != null) {
                                                        appendHighlighted(
                                                            text = "\"${row.keyName}\"",
                                                            baseColor = palette.success,
                                                            query = searchQuery,
                                                            palette = palette,
                                                            isActiveMatch = isActiveMatchRow,
                                                        )
                                                        pushStyle(SpanStyle(color = palette.onSurface))
                                                        append(": ")
                                                        pop()
                                                    } else if (row.arrayIndex != null) {
                                                        pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                                        append("[${row.arrayIndex}] ")
                                                        pop()
                                                    }
                                                    appendHighlighted(
                                                        text = row.formattedValue,
                                                        baseColor = valColor,
                                                        query = searchQuery,
                                                        palette = palette,
                                                        isActiveMatch = isActiveMatchRow,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = text,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                lineHeight = 18.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .jsonTreeIndentGuides(depth = row.depth, palette = palette)
                                                    .padding(
                                                        start = indent,
                                                        top = 2.dp,
                                                        bottom = 2.dp,
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(vertical = 4.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = textLines,
                                key = { idx, _ -> "line_$idx" },
                            ) { idx, line ->
                                val isActiveMatchRow = idx == activeTargetIndex
                                val text = remember(line, searchQuery, palette, isActiveMatchRow) {
                                    buildAnnotatedString {
                                        appendHighlighted(
                                            text = line.ifEmpty { " " },
                                            baseColor = palette.onSurface,
                                            query = searchQuery,
                                            palette = palette,
                                            isActiveMatch = isActiveMatchRow,
                                        )
                                    }
                                }
                                Text(
                                    text = text,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val PREVIEW_JSON = """{"environment":"stage","retailerId":"BD20008376","biometricRequired":true,"featureFlags":{"dynamic_island":true,"curl_replay_v2":true}}"""

@Preview(name = "PreferenceValueDetail — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun PreferenceValueDetailLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PreferenceValueDetailScreen(
            storeName = "cockpit_prefs.xml",
            prefKey = "session_config_json",
            prefValue = PREVIEW_JSON,
            valueType = "String",
            palette = LocalAppTracePalette.current,
            onBack = {},
            onIntent = {},
        )
    }
}

@Preview(name = "PreferenceValueDetail — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun PreferenceValueDetailDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PreferenceValueDetailScreen(
            storeName = "cockpit_prefs.xml",
            prefKey = "session_config_json",
            prefValue = PREVIEW_JSON,
            valueType = "String",
            palette = LocalAppTracePalette.current,
            onBack = {},
            onIntent = {},
        )
    }
}
