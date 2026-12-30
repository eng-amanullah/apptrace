package com.apptrace.core.ui.common.scrollbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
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
 * Draws a thin vertical scrollbar thumb on the right edge inside a `verticalScroll` container
 * that moves proportionally with [state], spanning only the container's own height.
 */
fun Modifier.verticalScrollScrollbar(
    state: ScrollState,
    color: Color,
    width: Dp = 3.dp,
    endPadding: Dp = 3.dp,
    minThumbHeight: Dp = 28.dp,
): Modifier = composed {
    val targetAlpha = if (state.isScrollInProgress || (state.maxValue > 0)) 0.55f else 0f
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (targetAlpha > 0f) 150 else 500),
        label = "scroll_card_bar_alpha",
    )

    drawWithContent {
        drawContent()
        if (alpha <= 0.01f || state.maxValue <= 0) return@drawWithContent
        val viewportHeight = size.height
        val totalHeight = viewportHeight + state.maxValue
        val barWidthPx = width.toPx()
        val endPadPx = endPadding.toPx()
        val minThumbPx = minThumbHeight.toPx()

        val maxThumbPx = viewportHeight * 0.85f
        val thumbHeight = ((viewportHeight / totalHeight) * viewportHeight)
            .coerceIn(minThumbPx.coerceAtMost(maxThumbPx), maxThumbPx)
        val scrollFraction = (state.value.toFloat() / state.maxValue.toFloat()).coerceIn(0f, 1f)
        val thumbOffsetY = scrollFraction * (viewportHeight - thumbHeight)

        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(x = size.width - barWidthPx - endPadPx, y = thumbOffsetY),
            size = Size(width = barWidthPx, height = thumbHeight),
            cornerRadius = CornerRadius(x = barWidthPx / 2f, y = barWidthPx / 2f),
        )
    }
}
