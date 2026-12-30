package com.apptrace.core.ui.common.scrollbar

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.launch

/**
 * Compact dual Jump-to-Top / Jump-to-Bottom pill control backed by a [LazyListState].
 * Hidden automatically when the list is not scrollable.
 */
@Composable
fun CommonScrollJumpControls(
    listState: LazyListState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val canScrollUp by remember(key1 = listState) {
        derivedStateOf { listState.canScrollBackward }
    }
    val canScrollDown by remember(key1 = listState) {
        derivedStateOf { listState.canScrollForward }
    }
    if (!canScrollUp && !canScrollDown) return

    CommonScrollJumpPill(
        canScrollUp = canScrollUp,
        canScrollDown = canScrollDown,
        onJumpTop = {
            scope.launch {
                listState.scrollToItem(index = 0, scrollOffset = 0)
            }
        },
        onJumpBottom = {
            scope.launch {
                val totalItems = listState.layoutInfo.totalItemsCount
                if (totalItems == 0) return@launch
                val lastIdx = totalItems - 1
                if (lastIdx > listState.firstVisibleItemIndex) {
                    listState.scrollToItem(index = lastIdx)
                }
                var iterations = 0
                while (listState.canScrollForward && (iterations < 5)) {
                    val step = (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.size
                        ?: listState.layoutInfo.viewportSize.height)
                        .toFloat()
                        .coerceAtLeast(minimumValue = 1_000f)
                    if (listState.scrollBy(value = step) <= 0.5f) break
                    iterations++
                }
            }
        },
        palette = palette,
        modifier = modifier,
    )
}

/**
 * Overload of [CommonScrollJumpControls] for `verticalScroll` containers backed by [ScrollState].
 * Hidden automatically when the container is not scrollable.
 */
@Composable
fun CommonScrollJumpControls(
    scrollState: ScrollState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val canScrollUp by remember(key1 = scrollState) {
        derivedStateOf { scrollState.canScrollBackward }
    }
    val canScrollDown by remember(key1 = scrollState) {
        derivedStateOf { scrollState.canScrollForward }
    }
    if (!canScrollUp && !canScrollDown) return

    CommonScrollJumpPill(
        canScrollUp = canScrollUp,
        canScrollDown = canScrollDown,
        onJumpTop = {
            scope.launch {
                scrollState.scrollTo(value = 0)
            }
        },
        onJumpBottom = {
            scope.launch {
                if (scrollState.maxValue in 1 until Int.MAX_VALUE) {
                    scrollState.scrollTo(value = scrollState.maxValue)
                }
            }
        },
        palette = palette,
        modifier = modifier,
    )
}

@Preview(name = "CommonScrollJumpControls — Light", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CommonScrollJumpControlsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val listState = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(state = listState) {
                items(count = 20) { idx ->
                    Text(
                        text = "Row #$idx",
                        modifier = Modifier.padding(all = 12.dp),
                    )
                }
            }
            CommonScrollJumpControls(
                listState = listState,
                palette = LocalAppTracePalette.current,
                modifier = Modifier
                    .align(alignment = Alignment.CenterEnd)
                    .padding(end = 12.dp),
            )
        }
    }
}

@Preview(name = "CommonScrollJumpControls — Dark", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CommonScrollJumpControlsDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val listState = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(state = listState) {
                items(count = 20) { idx ->
                    Text(
                        text = "Row #$idx",
                        modifier = Modifier.padding(all = 12.dp),
                    )
                }
            }
            CommonScrollJumpControls(
                listState = listState,
                palette = LocalAppTracePalette.current,
                modifier = Modifier
                    .align(alignment = Alignment.CenterEnd)
                    .padding(end = 12.dp),
            )
        }
    }
}
