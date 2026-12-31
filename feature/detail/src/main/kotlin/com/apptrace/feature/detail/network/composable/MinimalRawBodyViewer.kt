package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.components.CommonChunkedRawTextViewer
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Chunked, scrollable raw text viewer delegating to [CommonChunkedRawTextViewer] with
 * an enabled floating Copy button matching the JSON card styling (expand/collapse hidden
 * because raw text has no collapsible nodes and it would overlap the text).
 */
@Composable
internal fun MinimalRawBodyViewer(
    rawBodyLength: Int,
    displayText: String,
    searchQuery: String,
    rawVisibleCharCount: Int,
    activeMatchIndex: Int,
    matchNavNonce: Int,
    fillAvailableHeight: Boolean,
    palette: AppTracePalette,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)?,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    showScrollbar: Boolean = true,
    copyEnabled: Boolean = true,
    isFormattable: Boolean = false,
    onFormat: (() -> Unit)? = null,
    onCopyAll: () -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        CommonChunkedRawTextViewer(
            rawBodyLength = rawBodyLength,
            displayText = displayText,
            searchQuery = searchQuery,
            rawVisibleCharCount = rawVisibleCharCount,
            activeMatchIndex = activeMatchIndex,
            matchNavNonce = matchNavNonce,
            fillAvailableHeight = fillAvailableHeight,
            palette = palette,
            onRawPaginationChange = onRawPaginationChange,
            modifier = if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            listState = listState,
            showScrollbar = showScrollbar,
        )
        MinimalJsonCardOverlayActions(
            showExpandCollapse = false,
            areAllExpanded = false,
            enabled = copyEnabled,
            expandCollapseEnabled = false,
            copyEnabled = copyEnabled,
            palette = palette,
            showFormatButton = false,
            isFormattable = false,
            onFormat = null,
            onToggleExpandCollapse = {},
            onCopyAll = onCopyAll,
            modifier = Modifier
                .align(alignment = Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp),
        )
    }
}

@Preview(name = "MinimalRawBodyViewer — Light", showBackground = true, widthDp = 390, heightDp = 180)
@Composable
private fun MinimalRawBodyViewerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val sample = "<response><status>ok</status><message>Plain XML body preview</message></response>"
        MinimalRawBodyViewer(
            rawBodyLength = sample.length,
            displayText = sample,
            searchQuery = "status",
            rawVisibleCharCount = AppTraceConstants.RAW_BODY_INITIAL_VISIBLE_CHARS,
            activeMatchIndex = 0,
            matchNavNonce = 0,
            fillAvailableHeight = true,
            palette = LocalAppTracePalette.current,
            onRawPaginationChange = null,
            isFormattable = true,
            modifier = Modifier
                .padding(all = 16.dp)
                .height(height = 140.dp),
        )
    }
}

@Preview(name = "MinimalRawBodyViewer — Dark", showBackground = true, widthDp = 390, heightDp = 180)
@Composable
private fun MinimalRawBodyViewerDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val sample = "<response><status>error</status><message>Timeout</message></response>"
        MinimalRawBodyViewer(
            rawBodyLength = sample.length,
            displayText = sample,
            searchQuery = "Timeout",
            rawVisibleCharCount = AppTraceConstants.RAW_BODY_INITIAL_VISIBLE_CHARS,
            activeMatchIndex = 0,
            matchNavNonce = 0,
            fillAvailableHeight = true,
            palette = LocalAppTracePalette.current,
            onRawPaginationChange = null,
            isFormattable = false,
            modifier = Modifier
                .padding(all = 16.dp)
                .height(height = 140.dp),
        )
    }
}
