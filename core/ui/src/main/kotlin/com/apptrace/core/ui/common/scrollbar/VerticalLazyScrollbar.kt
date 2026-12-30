package com.apptrace.core.ui.common.scrollbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a thin vertical scrollbar thumb inside a `LazyList` container
 * that moves proportionally with [state], showing how much content remains.
 */
fun Modifier.verticalLazyScrollbar(
    state: LazyListState,
    color: Color,
    width: Dp = 3.dp,
    startPadding: Dp = 2.dp,
    minThumbHeight: Dp = 28.dp,
    alignEnd: Boolean = false,
): Modifier = composed {
    val targetAlpha = if (state.isScrollInProgress || state.canScrollForward || state.canScrollBackward) {
        0.55f
    } else {
        0f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (targetAlpha > 0f) 150 else 500),
        label = "scrollbar_alpha",
    )

    drawWithContent {
        drawContent()
        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if ((alpha <= 0.01f) || (totalItems == 0) || visibleItems.isEmpty()) return@drawWithContent
        if (!state.canScrollForward && !state.canScrollBackward) return@drawWithContent

        val viewportHeight = size.height
        val barWidthPx = width.toPx()
        val startPadPx = startPadding.toPx()
        val minThumbPx = minThumbHeight.toPx()

        var sum = 0
        for (i in visibleItems.indices) {
            sum += visibleItems[i].size
        }
        val avgItemSize = (sum.toFloat() / visibleItems.size).coerceAtLeast(1f)
        val estimatedContentHeight = (avgItemSize * totalItems).coerceAtLeast(viewportHeight)
        val estimatedScrollOffset = (state.firstVisibleItemIndex * avgItemSize + state.firstVisibleItemScrollOffset)
            .coerceIn(0f, (estimatedContentHeight - viewportHeight).coerceAtLeast(0f))

        val maxThumbPx = viewportHeight * 0.85f
        val thumbHeight = ((viewportHeight / estimatedContentHeight) * viewportHeight)
            .coerceIn(minimumValue = minThumbPx.coerceAtMost(maximumValue = maxThumbPx), maximumValue = maxThumbPx)
        val maxScroll = (estimatedContentHeight - viewportHeight).coerceAtLeast(minimumValue = 1f)
        val scrollFraction = (estimatedScrollOffset / maxScroll).coerceIn(minimumValue = 0f, maximumValue = 1f)
        val thumbOffsetY = scrollFraction * (viewportHeight - thumbHeight)

        val xPos = if (alignEnd) size.width - barWidthPx - startPadPx else startPadPx
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(x = xPos, y = thumbOffsetY),
            size = Size(width = barWidthPx, height = thumbHeight),
            cornerRadius = CornerRadius(x = barWidthPx / 2f, y = barWidthPx / 2f),
        )
    }
}
