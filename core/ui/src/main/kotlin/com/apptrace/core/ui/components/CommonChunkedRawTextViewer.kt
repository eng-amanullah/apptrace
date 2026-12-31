package com.apptrace.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun splitTextIntoRawChunks(
    text: String,
    chunkSize: Int = AppTraceConstants.RAW_BODY_CHUNK_CHARS,
    lookahead: Int = AppTraceConstants.RAW_BODY_CHUNK_NEWLINE_LOOKAHEAD_CHARS,
): List<Pair<Int, String>> {
    if (text.isEmpty()) return emptyList()
    val safeChunk = chunkSize.coerceAtLeast(minimumValue = 1)
    val safeLookahead = lookahead.coerceAtLeast(minimumValue = 0)
    val out = ArrayList<Pair<Int, String>>(text.length / safeChunk + 1)
    var start = 0
    val len = text.length
    while (start < len) {
        val targetEnd = (start + safeChunk).coerceAtMost(maximumValue = len)
        val end = if (targetEnd < len) {
            val nl = text.indexOf(char = '\n', startIndex = targetEnd)
            if (nl in targetEnd..(targetEnd + safeLookahead)) nl + 1 else targetEnd
        } else {
            len
        }
        out.add(start to text.substring(startIndex = start, endIndex = end))
        start = end
    }
    return out
}

/**
 * Chunked, scrollable raw text viewer for non-JSON or oversized payloads.
 * Splits text off the main thread inside a [LazyColumn] to prevent OOM and ANRs.
 */
@Composable
fun CommonChunkedRawTextViewer(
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
    val formattedText = remember(displayText) {
        if (displayText.trimStart().startsWith("<")) {
            com.apptrace.core.format.XmlHtmlFormatter.format(displayText)
        } else {
            displayText
        }
    }
    val isPaginated = formattedText.length > rawVisibleCharCount
    LaunchedEffect(
        key1 = formattedText.length,
        key2 = rawVisibleCharCount,
        key3 = isPaginated,
    ) {
        if (isPaginated && formattedText.isNotEmpty()) {
            val actualShown =
                ((rawVisibleCharCount.toDouble() / formattedText.length) * rawBodyLength)
                    .toInt()
                    .coerceIn(minimumValue = 0, maximumValue = rawBodyLength)
            onRawPaginationChange?.invoke(actualShown, rawBodyLength)
        } else {
            onRawPaginationChange?.invoke(0, 0)
        }
    }
    val displayKey = remember(key1 = formattedText.length, key2 = formattedText.take(n = 32), key3 = formattedText.takeLast(n = 32)) {
        jsonCacheKeyFor(raw = formattedText)
    }
    val visibleText = remember(
        key1 = displayKey,
        key2 = rawVisibleCharCount,
        key3 = isPaginated,
    ) {
        if (isPaginated) {
            formattedText.substring(startIndex = 0, endIndex = rawVisibleCharCount)
        } else {
            formattedText
        }
    }
    val isSyncChunk = visibleText.length <= AppTraceConstants.RAW_BODY_CHUNK_SYNC_LIMIT_CHARS
    val syncChunks = remember(key1 = visibleText, key2 = isSyncChunk) {
        if (isSyncChunk) listOf(0 to visibleText) else null
    }
    @Suppress("ProduceStateDoesNotAssignValue")
    val rawChunks by produceState(
        initialValue = syncChunks ?: emptyList(),
        key1 = visibleText,
    ) {
        value = if (syncChunks != null) {
            syncChunks
        } else {
            withContext(context = Dispatchers.Default) {
                splitTextIntoRawChunks(
                    text = visibleText,
                    chunkSize = AppTraceConstants.RAW_BODY_CHUNK_CHARS,
                    lookahead = AppTraceConstants.RAW_BODY_CHUNK_NEWLINE_LOOKAHEAD_CHARS,
                )
            }
        }
    }
    @Suppress("ProduceStateDoesNotAssignValue")
    val matchOffsets by produceState(
        initialValue = IntArray(0),
        key1 = visibleText,
        key2 = searchQuery,
    ) {
        if (searchQuery.isBlank()) {
            value = IntArray(0)
            return@produceState
        }
        value = if (visibleText.length <= AppTraceConstants.RAW_BODY_SEARCH_SYNC_LIMIT_CHARS) {
            findAllTextMatchOffsets(text = visibleText, query = searchQuery)
        } else {
            withContext(context = Dispatchers.Default) {
                findAllTextMatchOffsets(text = visibleText, query = searchQuery)
            }
        }
    }
    val activeGlobalOffset = remember(key1 = matchOffsets, key2 = activeMatchIndex) {
        if (matchOffsets.isNotEmpty() && activeMatchIndex in matchOffsets.indices) {
            matchOffsets[activeMatchIndex]
        } else {
            -1
        }
    }
    LaunchedEffect(matchNavNonce, activeGlobalOffset, rawChunks, searchQuery) {
        if (searchQuery.isBlank() || activeGlobalOffset < 0 || rawChunks.isEmpty()) {
            return@LaunchedEffect
        }
        var lo = 0
        var hi = rawChunks.lastIndex
        var chunkIdx = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val (start, text) = rawChunks[mid]
            when {
                activeGlobalOffset < start -> hi = mid - 1
                activeGlobalOffset >= start + text.length -> lo = mid + 1
                else -> {
                    chunkIdx = mid
                    break
                }
            }
        }
        if (chunkIdx in rawChunks.indices) {
            listState.scrollToItem(index = chunkIdx)
        }
    }

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = if (fillAvailableHeight) {
            modifier.fillMaxWidth()
        } else {
            modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        },
    ) {
        Box(modifier = if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
            CommonTrackedSelectionContainer(modifier = Modifier.fillMaxWidth()) { _, _ ->
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp, start = 12.dp, end = 48.dp),
                    modifier = (if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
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
                        items = rawChunks,
                        key = { index, _ -> index },
                    ) { _, (chunkStart, chunk) ->
                        val localActiveOffset = if (
                            activeGlobalOffset >= chunkStart &&
                            activeGlobalOffset < chunkStart + chunk.length
                        ) {
                            activeGlobalOffset - chunkStart
                        } else {
                            -1
                        }
                        val annotatedChunk = remember(chunk, searchQuery, palette, localActiveOffset) {
                            highlightTextSearch(
                                text = chunk,
                                query = searchQuery,
                                palette = palette,
                                activeCharOffset = localActiveOffset,
                            )
                        }
                        Text(
                            text = annotatedChunk,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = palette.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "CommonChunkedRawTextViewer — Light", showBackground = true, widthDp = 390, heightDp = 180)
@Composable
private fun CommonChunkedRawTextViewerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val sample = "<response><status>ok</status><message>Plain XML body preview</message></response>"
        CommonChunkedRawTextViewer(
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

@Preview(name = "CommonChunkedRawTextViewer — Dark", showBackground = true, widthDp = 390, heightDp = 180)
@Composable
private fun CommonChunkedRawTextViewerDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val sample = "<response><status>error</status><message>Gateway timeout</message></response>"
        CommonChunkedRawTextViewer(
            rawBodyLength = sample.length,
            displayText = sample,
            searchQuery = "timeout",
            rawVisibleCharCount = AppTraceConstants.RAW_BODY_INITIAL_VISIBLE_CHARS,
            activeMatchIndex = 0,
            matchNavNonce = 0,
            fillAvailableHeight = false,
            palette = LocalAppTracePalette.current,
            onRawPaginationChange = null,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
