package com.apptrace.feature.detail.network.composable

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.components.CommonCompactJsonTextList
import com.apptrace.core.ui.components.CommonCompactJsonTreeList
import com.apptrace.core.ui.components.CompactJsonTreeIndex
import com.apptrace.core.ui.components.CompactJsonTreeParser
import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.core.ui.components.CompactTextRows
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class CachedCompactTextRows(
    val index: CompactJsonTreeIndex,
    val defaultCollapsed: Boolean,
    val overrides: Map<Int, Boolean>,
    val rows: CompactTextRows,
)

/**
 * Memory-safe JSON card switching between [CommonCompactJsonTreeList] (Tree view) and
 * [CommonCompactJsonTextList] (Text view) with shared floating Expand/Collapse and Copy buttons.
 */
@Composable
internal fun MinimalCompactTreeBodyViewer(
    index: CompactJsonTreeIndex,
    defaultCollapsed: Boolean,
    collapsedOverrides: SnapshotStateMap<Int, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    fillAvailableHeight: Boolean,
    activeMatchIndex: Int,
    matchNavNonce: Int,
    isStreaming: Boolean,
    enabled: Boolean = true,
    isTreeMode: Boolean = true,
    areAllExpanded: Boolean = true,
    onToggleExpandCollapse: () -> Unit = {},
    onCopyAll: () -> Unit = {},
    onMatchCountChange: ((Int?) -> Unit)?,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    showScrollbar: Boolean = true,
    onCopyNode: ((label: String, value: String) -> Unit)? = null,
) {
    val overridesSnapshot by remember(key1 = index, key2 = collapsedOverrides) {
        derivedStateOf { collapsedOverrides.toMap() }
    }
    var cachedTextRows by remember { mutableStateOf<CachedCompactTextRows?>(value = null) }
    val isTextRowsFresh = cachedTextRows?.let { cached ->
        cached.index === index &&
            cached.defaultCollapsed == defaultCollapsed &&
            cached.overrides == overridesSnapshot
    } ?: false
    val shouldBuildTextRows = !isTreeMode || !isStreaming
    LaunchedEffect(index, defaultCollapsed, overridesSnapshot, shouldBuildTextRows) {
        if (shouldBuildTextRows && !isTextRowsFresh) {
            val built = withContext(context = Dispatchers.Default) {
                index.buildTextRows(
                    defaultCollapsed = defaultCollapsed,
                    overrides = overridesSnapshot,
                )
            }
            cachedTextRows = CachedCompactTextRows(
                index = index,
                defaultCollapsed = defaultCollapsed,
                overrides = overridesSnapshot,
                rows = built,
            )
        }
    }
    val textRowsForDisplay = cachedTextRows?.takeIf { it.index === index }?.rows
    var displayedIsTreeMode by remember { mutableStateOf(value = isTreeMode) }
    val effectiveIsTreeMode = when {
        isTreeMode -> true
        isTextRowsFresh -> false
        else -> displayedIsTreeMode
    }
    SideEffect {
        displayedIsTreeMode = effectiveIsTreeMode
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = 16.dp,
            ),
    ) {
        Box(
            modifier = if (fillAvailableHeight) {
                Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f)
            } else {
                Modifier.fillMaxWidth()
            },
        ) {
            if (effectiveIsTreeMode) {
                CommonCompactJsonTreeList(
                    index = index,
                    defaultCollapsed = defaultCollapsed,
                    collapsedOverrides = collapsedOverrides,
                    searchQuery = searchQuery,
                    palette = palette,
                    isStreaming = isStreaming,
                    useMaxHeightCap = !fillAvailableHeight,
                    listState = listState,
                    activeMatchIndex = activeMatchIndex,
                    matchNavNonce = matchNavNonce,
                    enabled = enabled,
                    showScrollbar = showScrollbar,
                    onCopyNode = onCopyNode,
                    modifier = if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                    onMatchCountChange = { count -> onMatchCountChange?.invoke(count) },
                )
            } else {
                CommonCompactJsonTextList(
                    index = index,
                    defaultCollapsed = defaultCollapsed,
                    collapsedOverrides = collapsedOverrides,
                    searchQuery = searchQuery,
                    palette = palette,
                    isStreaming = isStreaming,
                    useMaxHeightCap = !fillAvailableHeight,
                    listState = listState,
                    activeMatchIndex = activeMatchIndex,
                    matchNavNonce = matchNavNonce,
                    enabled = enabled,
                    showScrollbar = showScrollbar,
                    onCopyNode = onCopyNode,
                    precomputedTextRows = textRowsForDisplay,
                    modifier = if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                    onMatchCountChange = { count -> onMatchCountChange?.invoke(count) },
                )
            }

            MinimalJsonCardOverlayActions(
                showExpandCollapse = true,
                areAllExpanded = areAllExpanded,
                enabled = enabled,
                palette = palette,
                onToggleExpandCollapse = onToggleExpandCollapse,
                onCopyAll = onCopyAll,
                modifier = Modifier
                    .align(alignment = Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp),
            )
        }
    }
}

private const val COMPACT_TREE_PREVIEW_JSON =
    """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dabda827434","name":"BD20008376"},"place":[{"id":"latitude","name":"23.8305781"},{"id":"longitude","name":"90.4148962"}]}"""

@Preview(name = "MinimalCompactTreeBodyViewer — Tree Light", showBackground = true, widthDp = 390, heightDp = 280)
@Composable
private fun MinimalCompactTreeBodyViewerLightPreview() {
    val overrides = remember { mutableStateMapOf<Int, Boolean>() }
    val state by produceState(initialValue = CompactJsonTreeState(isLoading = true)) {
        value = CompactJsonTreeParser.parseStreaming(raw = COMPACT_TREE_PREVIEW_JSON, yieldMillis = 0L)
    }
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        state.index?.let { idx ->
            MinimalCompactTreeBodyViewer(
                index = idx,
                defaultCollapsed = false,
                collapsedOverrides = overrides,
                searchQuery = "",
                palette = LocalAppTracePalette.current,
                fillAvailableHeight = true,
                activeMatchIndex = 0,
                matchNavNonce = 0,
                isStreaming = false,
                isTreeMode = true,
                onMatchCountChange = null,
                modifier = Modifier.height(height = 260.dp),
            )
        }
    }
}

@Preview(name = "MinimalCompactTreeBodyViewer — Text Dark", showBackground = true, widthDp = 390, heightDp = 280)
@Composable
private fun MinimalCompactTreeBodyViewerDarkPreview() {
    val overrides = remember { mutableStateMapOf<Int, Boolean>() }
    val state by produceState(initialValue = CompactJsonTreeState(isLoading = true)) {
        value = CompactJsonTreeParser.parseStreaming(raw = COMPACT_TREE_PREVIEW_JSON, yieldMillis = 0L)
    }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        state.index?.let { idx ->
            MinimalCompactTreeBodyViewer(
                index = idx,
                defaultCollapsed = false,
                collapsedOverrides = overrides,
                searchQuery = "channel",
                palette = LocalAppTracePalette.current,
                fillAvailableHeight = true,
                activeMatchIndex = 0,
                matchNavNonce = 0,
                isStreaming = true,
                isTreeMode = false,
                onMatchCountChange = null,
                modifier = Modifier.height(height = 260.dp),
            )
        }
    }
}
