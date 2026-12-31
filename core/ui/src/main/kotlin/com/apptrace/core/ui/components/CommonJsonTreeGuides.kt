package com.apptrace.core.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette

/** Horizontal indentation step used for each nesting level inside JSON trees. */
val JSON_TREE_INDENT_STEP: Dp = 12.dp

/**
 * Returns the surface color for the rounded JSON tree panel matching the light and dark design tokens.
 */
fun jsonTreeContainerColor(palette: AppTracePalette): Color {
    return if (palette.isDark) palette.surfaceContainer else palette.surfaceContainerLow
}

/**
 * Draws vertical 1.dp indent guidelines for each nesting level of a JSON tree row.
 * The root guide uses [AppTracePalette.outlineVariant]; deeper nested guides use 60% alpha.
 */
fun Modifier.jsonTreeIndentGuides(
    depth: Int,
    palette: AppTracePalette,
    startPadding: Dp = 0.dp,
): Modifier = if (depth <= 0) {
    this
} else {
    drawBehind {
        val stepPx = JSON_TREE_INDENT_STEP.toPx()
        val startPx = startPadding.toPx()
        val strokePx = 1.dp.toPx()
        val halfStroke = strokePx / 2f
        val rootGuideColor = palette.outlineVariant
        val nestedGuideColor = palette.outlineVariant.copy(alpha = 0.6f)
        for (level in 0 until depth) {
            val x = startPx + (level * stepPx) + halfStroke
            drawLine(
                color = if (level == 0) rootGuideColor else nestedGuideColor,
                start = Offset(x = x, y = 0f),
                end = Offset(x = x, y = size.height),
                strokeWidth = strokePx,
            )
        }
    }
}
