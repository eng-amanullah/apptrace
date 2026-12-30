package com.apptrace.core.ui.common.scrollbar

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.LocalAppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.ItemPosition

/**
 * Wraps any scrollable `LazyList` content with a right-edge scrollbar and an optional
 * dual Jump-to-Top / Jump-to-Bottom pill control when the list is scrollable.
 */
@Composable
fun CommonScrollJumpBox(
    listState: LazyListState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    fabPadding: Dp = 12.dp,
    itemPosition: ItemPosition? = null,
    showScrollJumpControls: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalLazyScrollbar(
                state = listState,
                color = palette.primary,
                alignEnd = true,
            ),
    ) {
        content()
        val globalPosition = LocalAppTraceSettings.current.actionItemPosition
        val effectivePosition = itemPosition ?: globalPosition
        if (
            shouldShowScrollJumpControls(
                enabled = showScrollJumpControls,
                globalPosition = globalPosition,
                overridePosition = itemPosition,
            )
        ) {
            val jumpAlignment = rememberJumpAlignment(itemPosition = effectivePosition)
            CommonScrollJumpControls(
                listState = listState,
                palette = palette,
                modifier = Modifier
                    .align(alignment = jumpAlignment)
                    .padding(
                        top = if (effectivePosition == ItemPosition.TOP) fabPadding else 0.dp,
                        bottom = if (effectivePosition == ItemPosition.BOTTOM) fabPadding else 0.dp,
                        end = fabPadding,
                    ),
            )
        }
    }
}

/**
 * Overload of [CommonScrollJumpBox] for `verticalScroll` containers backed by [ScrollState].
 */
@Composable
fun CommonScrollJumpBox(
    scrollState: ScrollState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    fabPadding: Dp = 12.dp,
    itemPosition: ItemPosition? = null,
    showScrollJumpControls: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScrollScrollbar(
                state = scrollState,
                color = palette.primary,
            ),
    ) {
        content()
        val globalPosition = LocalAppTraceSettings.current.actionItemPosition
        val effectivePosition = itemPosition ?: globalPosition
        if (
            shouldShowScrollJumpControls(
                enabled = showScrollJumpControls,
                globalPosition = globalPosition,
                overridePosition = itemPosition,
            )
        ) {
            val jumpAlignment = rememberJumpAlignment(itemPosition = effectivePosition)
            CommonScrollJumpControls(
                scrollState = scrollState,
                palette = palette,
                modifier = Modifier
                    .align(alignment = jumpAlignment)
                    .padding(
                        top = if (effectivePosition == ItemPosition.TOP) fabPadding else 0.dp,
                        bottom = if (effectivePosition == ItemPosition.BOTTOM) fabPadding else 0.dp,
                        end = fabPadding,
                    ),
            )
        }
    }
}

@Preview(name = "CommonScrollJumpBox — Light", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CommonScrollJumpBoxLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val listState = rememberLazyListState()
        CommonScrollJumpBox(
            listState = listState,
            palette = LocalAppTracePalette.current,
            showScrollJumpControls = true,
        ) {
            LazyColumn(state = listState) {
                items(count = 20) { idx ->
                    Text(
                        text = "Row #$idx",
                        modifier = Modifier.padding(all = 12.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "CommonScrollJumpBox — Dark", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CommonScrollJumpBoxDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val listState = rememberLazyListState()
        CommonScrollJumpBox(
            listState = listState,
            palette = LocalAppTracePalette.current,
            showScrollJumpControls = true,
        ) {
            LazyColumn(state = listState) {
                items(count = 20) { idx ->
                    Text(
                        text = "Row #$idx",
                        modifier = Modifier.padding(all = 12.dp),
                    )
                }
            }
        }
    }
}
