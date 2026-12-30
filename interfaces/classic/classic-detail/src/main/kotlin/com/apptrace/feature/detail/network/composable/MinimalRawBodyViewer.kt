package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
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
 * Chunked, scrollable raw text viewer delegating to the shared [CommonChunkedRawTextViewer].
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
        modifier = modifier,
        listState = listState,
        showScrollbar = showScrollbar,
    )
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
            modifier = Modifier
                .padding(all = 16.dp)
                .height(height = 140.dp),
        )
    }
}
