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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.components.CommonJsonTreeLazyList
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Interactive JSON tree viewer section delegating to the shared [CommonJsonTreeLazyList].
 */
@Composable
internal fun MinimalTreeBodyViewer(
    element: JsonElement,
    collapsedNodes: SnapshotStateMap<String, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    fillAvailableHeight: Boolean,
    activeMatchIndex: Int,
    matchNavNonce: Int,
    loadMoreTrigger: Int,
    expandAllTrigger: Int,
    autoPaginate: Boolean,
    enabled: Boolean = true,
    areAllExpanded: Boolean = true,
    onToggleExpandCollapse: () -> Unit = {},
    onCopyAll: () -> Unit = {},
    onPaginationChange: ((shown: Int, total: Int) -> Unit)?,
    onFlatteningChange: ((isFlattening: Boolean) -> Unit)? = null,
    onMatchCountChange: ((Int?) -> Unit)?,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    showScrollbar: Boolean = true,
    pageLimitsOverride: MutableMap<String, Int>? = null,
    isScrolling: () -> Boolean = { false },
    onCopyNode: ((label: String, value: String) -> Unit)? = null,
) {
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
            CommonJsonTreeLazyList(
                element = element,
                collapsedNodes = collapsedNodes,
                searchQuery = searchQuery,
                palette = palette,
                useMaxHeightCap = !fillAvailableHeight,
                listState = listState,
                activeMatchIndex = activeMatchIndex,
                matchNavNonce = matchNavNonce,
                loadMoreTrigger = loadMoreTrigger,
                expandAllTrigger = expandAllTrigger,
                autoPaginate = autoPaginate,
                enabled = enabled,
                showScrollbar = showScrollbar,
                pageLimitsOverride = pageLimitsOverride,
                isScrolling = isScrolling,
                onPaginationChange = onPaginationChange,
                onFlatteningChange = onFlatteningChange,
                onCopyNode = onCopyNode,
                modifier = if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                onMatchCountChange = { count -> onMatchCountChange?.invoke(count) },
            )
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

private const val TREE_PREVIEW_JSON =
    """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dabda827434","name":"BD20008376"},"place":[{"id":"latitude","name":"23.8305781"},{"id":"longitude","name":"90.4148962"}]}"""

@Preview(name = "MinimalTreeBodyViewer — Light", showBackground = true, widthDp = 390, heightDp = 280)
@Composable
private fun MinimalTreeBodyViewerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val sample = remember { Json.parseToJsonElement(string = TREE_PREVIEW_JSON) }
        MinimalTreeBodyViewer(
            element = sample,
            collapsedNodes = remember { mutableStateMapOf() },
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            fillAvailableHeight = true,
            activeMatchIndex = 0,
            matchNavNonce = 0,
            loadMoreTrigger = 0,
            expandAllTrigger = 0,
            autoPaginate = false,
            onPaginationChange = null,
            onMatchCountChange = null,
            modifier = Modifier.height(height = 260.dp),
        )
    }
}

@Preview(name = "MinimalTreeBodyViewer — Dark", showBackground = true, widthDp = 390, heightDp = 280)
@Composable
private fun MinimalTreeBodyViewerDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val sample = remember { Json.parseToJsonElement(string = TREE_PREVIEW_JSON) }
        MinimalTreeBodyViewer(
            element = sample,
            collapsedNodes = remember { mutableStateMapOf() },
            searchQuery = "channel",
            palette = LocalAppTracePalette.current,
            fillAvailableHeight = true,
            activeMatchIndex = 0,
            matchNavNonce = 0,
            loadMoreTrigger = 0,
            expandAllTrigger = 0,
            autoPaginate = false,
            onPaginationChange = null,
            onMatchCountChange = null,
            modifier = Modifier.height(height = 260.dp),
        )
    }
}
