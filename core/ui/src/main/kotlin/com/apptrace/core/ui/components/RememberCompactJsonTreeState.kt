package com.apptrace.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.apptrace.core.common.constants.AppTraceConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Parses [raw] JSON into a [CompactJsonTreeState]. Small payloads parse immediately
 * (optionally synchronously on the initial frame when [parseSmallSynchronously] is true);
 * large payloads stream on [Dispatchers.Default] with periodic yields.
 */
@Composable
fun rememberCompactJsonTreeState(
    raw: String,
    parseSmallSynchronously: Boolean = false,
): CompactJsonTreeState {
    val isSmallValue = raw.length <= AppTraceConstants.ASYNC_JSON_SYNC_THRESHOLD_CHARS

    @Suppress("ProduceStateDoesNotAssignValue")
    val compactState by produceState(
        initialValue = if (isSmallValue && parseSmallSynchronously) {
            CompactJsonTreeParser.parseSync(raw = raw)
        } else {
            CompactJsonTreeState(isLoading = raw.isNotBlank())
        },
        key1 = raw,
    ) {
        if (isSmallValue) {
            if (!parseSmallSynchronously) {
                value = CompactJsonTreeParser.parseStreaming(
                    raw = raw,
                    yieldMillis = 0L,
                )
            }
        } else {
            value = withContext(context = Dispatchers.Default) {
                CompactJsonTreeParser.parseStreaming(
                    raw = raw,
                    yieldMillis = AppTraceConstants.COMPACT_JSON_CHUNK_YIELD_MS,
                ) { partial ->
                    value = partial
                }
            }
        }
    }
    return compactState
}
