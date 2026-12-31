package com.apptrace.feature.db.preferencedetail.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import com.apptrace.core.ui.components.CommonCompactJsonTableList
import com.apptrace.core.ui.components.CommonCompactJsonTextList
import com.apptrace.core.ui.components.CommonCompactJsonTreeList
import com.apptrace.core.ui.components.CommonJsonCardOverlayActions
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.CommonJsonViewerHeader
import com.apptrace.core.ui.components.CommonJsonViewerMode
import com.apptrace.core.ui.components.CompactJsonTreeParser
import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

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
 * Full-screen expanded viewer for SharedPreferences / DataStore values.
 * Renders JSON values with Tree, Text, and Table views backed by [CompactJsonTreeParser],
 * and plain-text values with inline search and match navigation.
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
    var jsonMatchCount by remember { mutableIntStateOf(value = 0) }
    var selectedMode by rememberSaveable(prefKey, prefValue.length) {
        mutableStateOf(value = CommonJsonViewerMode.TREE)
    }
    var defaultCollapsed by rememberSaveable(prefKey, prefValue.length) {
        mutableStateOf(value = false)
    }
    val collapsedOverrides = remember(prefKey, prefValue.length) {
        mutableStateMapOf<Int, Boolean>()
    }
    val isSmallValue = prefValue.length <= AppTraceConstants.ASYNC_JSON_SYNC_THRESHOLD_CHARS

    @Suppress("ProduceStateDoesNotAssignValue")
    val compactState by produceState(
        initialValue = CompactJsonTreeState(isLoading = prefValue.isNotBlank()),
        key1 = prefValue,
    ) {
        value = if (isSmallValue) {
            CompactJsonTreeParser.parseStreaming(
                raw = prefValue,
                yieldMillis = 0L,
            )
        } else {
            withContext(context = Dispatchers.Default) {
                CompactJsonTreeParser.parseStreaming(
                    raw = prefValue,
                    yieldMillis = AppTraceConstants.COMPACT_JSON_CHUNK_YIELD_MS,
                ) { partial ->
                    value = partial
                }
            }
        }
    }
    val compactIndex = compactState.index
    val isJson = compactIndex != null
    val listState = rememberLazyListState()

    val overridesSnapshot by remember(compactIndex, collapsedOverrides) {
        derivedStateOf { collapsedOverrides.toMap() }
    }
    val areAllExpanded = remember(compactIndex, defaultCollapsed, overridesSnapshot) {
        compactIndex?.areAllContainersExpanded(
            defaultCollapsed = defaultCollapsed,
            overrides = overridesSnapshot,
        ) ?: false
    }

    val syncTextLines = remember(prefValue, compactState.isLoading, isJson, isSmallValue) {
        if (!isJson && !compactState.isLoading && isSmallValue) {
            prefValue.split('\n')
        } else {
            emptyList()
        }
    }

    @Suppress("ProduceStateDoesNotAssignValue")
    val asyncTextLines by produceState(
        initialValue = emptyList(),
        key1 = !isJson && !compactState.isLoading,
        key2 = prefValue,
        key3 = isSmallValue,
    ) {
        value = if (isJson || compactState.isLoading || isSmallValue) {
            emptyList()
        } else {
            withContext(context = Dispatchers.Default) {
                prefValue.split('\n')
            }
        }
    }
    val textLines = if (isSmallValue) syncTextLines else asyncTextLines

    val cleanQuery = searchQuery.trim()
    val textMatchedIndices = remember(cleanQuery, textLines, isJson) {
        if (cleanQuery.isEmpty() || isJson) {
            emptyList()
        } else {
            textLines.indices.filter { idx ->
                textLines[idx].containsIgnoreCase(other = cleanQuery)
            }
        }
    }
    val totalMatchCount = if (isJson) jsonMatchCount else textMatchedIndices.size

    LaunchedEffect(cleanQuery, selectedMode, totalMatchCount) {
        activeMatchIndex = 0
    }

    val activeTextTargetIndex = textMatchedIndices.getOrNull(activeMatchIndex) ?: -1
    LaunchedEffect(
        isJson,
        activeTextTargetIndex,
        activeMatchIndex,
        cleanQuery,
        matchNavNonce,
    ) {
        if (!isJson && (cleanQuery.isNotEmpty() && activeTextTargetIndex >= 0)) {
            if (matchNavNonce > 0) {
                listState.animateScrollToItem(index = activeTextTargetIndex, scrollOffset = -80)
            } else {
                listState.scrollToItem(index = activeTextTargetIndex, scrollOffset = -80)
            }
        }
    }

    val rootSummary = if (compactIndex != null && compactIndex.nodeCount > 0) {
        val isRootObj = compactIndex.isObject(index = 0)
        val rootCount = compactIndex.childCount(index = 0)
        val isRootObjArray = !isRootObj && compactIndex.isObjectArray(index = 0)
        when {
            isRootObj && rootCount == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
            isRootObj -> stringResource(id = R.string.apptrace_db_keys_count, rootCount)
            isRootObjArray && rootCount == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
            isRootObjArray -> stringResource(id = R.string.apptrace_json_objects_count, rootCount)
            rootCount == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
            else -> stringResource(id = R.string.apptrace_db_items_count, rootCount)
        }
    } else {
        null
    }

    val showSearchAction = !isJson || selectedMode != CommonJsonViewerMode.TABLE
    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary
    val guideColor = palette.outlineVariant.copy(alpha = 0.6f)

    CommonScaffold(
        title = prefKey,
        subtitle = stringResource(
            id = if (isJson) {
                R.string.apptrace_storage_pref_subtitle_json
            } else {
                R.string.apptrace_storage_pref_subtitle_plain
            },
            storeName,
            valueType,
        ),
        palette = palette,
        onBackClick = onBack,
        showScrollJumpControls = !compactState.isLoading,
        listState = listState,
        actions = {
            if (showSearchAction) {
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
            }
            if (!isJson) {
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
            }
        },
        headerBottomContent = {
            AnimatedVisibility(visible = searchOpen && showSearchAction) {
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
                                    text = if (totalMatchCount == 0) {
                                        "0 / 0"
                                    } else {
                                        "${activeMatchIndex + 1} / $totalMatchCount"
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.primary,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                                IconButton(
                                    enabled = totalMatchCount > 0,
                                    onClick = {
                                        if (totalMatchCount > 0) {
                                            activeMatchIndex = if (activeMatchIndex <= 0) {
                                                totalMatchCount - 1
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
                                    enabled = totalMatchCount > 0,
                                    onClick = {
                                        if (totalMatchCount > 0) {
                                            activeMatchIndex = (activeMatchIndex + 1) % totalMatchCount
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
            if (compactState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 16.dp),
                ) {
                    CommonJsonShimmer(palette = palette, lineCount = 10)
                }
            } else if (compactIndex != null) {
                CommonJsonViewerHeader(
                    selectedMode = selectedMode,
                    palette = palette,
                    onModeSelect = { mode ->
                        selectedMode = mode
                        if (mode == CommonJsonViewerMode.TABLE) {
                            searchOpen = false
                            searchQuery = ""
                        }
                    },
                    title = rootSummary ?: valueType,
                    middleLabel = stringResource(id = R.string.apptrace_json_mode_text),
                    isJsonParsable = true,
                    hasRawText = prefValue.isNotBlank(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f)
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                ) {
                    when (selectedMode) {
                        CommonJsonViewerMode.TREE -> {
                            CommonCompactJsonTreeList(
                                index = compactIndex,
                                defaultCollapsed = defaultCollapsed,
                                collapsedOverrides = collapsedOverrides,
                                searchQuery = searchQuery,
                                palette = palette,
                                isStreaming = !compactState.isComplete,
                                useMaxHeightCap = false,
                                listState = listState,
                                activeMatchIndex = activeMatchIndex,
                                matchNavNonce = matchNavNonce,
                                onMatchCountChange = { count -> jsonMatchCount = count },
                                onCopyNode = { label, value ->
                                    onIntent(InspectorIntent.CopyText(label = label, text = value))
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        CommonJsonViewerMode.RAW -> {
                            CommonCompactJsonTextList(
                                index = compactIndex,
                                defaultCollapsed = defaultCollapsed,
                                collapsedOverrides = collapsedOverrides,
                                searchQuery = searchQuery,
                                palette = palette,
                                isStreaming = !compactState.isComplete,
                                useMaxHeightCap = false,
                                listState = listState,
                                activeMatchIndex = activeMatchIndex,
                                matchNavNonce = matchNavNonce,
                                onMatchCountChange = { count -> jsonMatchCount = count },
                                onCopyNode = { label, value ->
                                    onIntent(InspectorIntent.CopyText(label = label, text = value))
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        CommonJsonViewerMode.TABLE -> {
                            CommonCompactJsonTableList(
                                index = compactIndex,
                                defaultCollapsed = defaultCollapsed,
                                collapsedOverrides = collapsedOverrides,
                                palette = palette,
                                listState = listState,
                                onCopy = { text ->
                                    onIntent(
                                        InspectorIntent.CopyText(
                                            label = "$storeName · $prefKey",
                                            text = text,
                                        ),
                                    )
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    CommonJsonCardOverlayActions(
                        showExpandCollapse = true,
                        areAllExpanded = areAllExpanded,
                        enabled = true,
                        palette = palette,
                        onToggleExpandCollapse = {
                            defaultCollapsed = areAllExpanded
                            collapsedOverrides.clear()
                        },
                        onCopyAll = {
                            onIntent(
                                InspectorIntent.CopyText(
                                    label = "$storeName · $prefKey",
                                    text = prefValue,
                                ),
                            )
                        },
                        modifier = Modifier
                            .align(alignment = Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp),
                    )
                }
            } else {
                SelectionContainer(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(weight = 1f)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = textLines,
                            key = { idx, _ -> "line_$idx" },
                        ) { idx, line ->
                            val isActiveMatchRow = idx == activeTextTargetIndex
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

private const val PREVIEW_JSON =
    """{"environment":"stage","retailerId":"BD20008376","biometricRequired":true,"featureFlags":{"curl_replay_v2":true,"logcat_filter":true}}"""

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
