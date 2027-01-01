package com.apptrace.core.ui.adaptive

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Centralized adaptive spacing tokens for padding, item gaps, and container margins. */
@Immutable
data class AppTraceAdaptiveSpacing(
    val outerPadding: Dp,
    val itemSpacing: Dp,
    val cardPadding: Dp,
    val sectionSpacing: Dp,
)

/** Returns adaptive spacing based on [widthClass]. */
fun adaptiveSpacingFor(widthClass: AppTraceWindowWidthClass): AppTraceAdaptiveSpacing = when (widthClass) {
    AppTraceWindowWidthClass.COMPACT -> AppTraceAdaptiveSpacing(
        outerPadding = 12.dp,
        itemSpacing = 8.dp,
        cardPadding = 12.dp,
        sectionSpacing = 12.dp,
    )
    AppTraceWindowWidthClass.MEDIUM -> AppTraceAdaptiveSpacing(
        outerPadding = 16.dp,
        itemSpacing = 12.dp,
        cardPadding = 16.dp,
        sectionSpacing = 16.dp,
    )
    AppTraceWindowWidthClass.EXPANDED -> AppTraceAdaptiveSpacing(
        outerPadding = 20.dp,
        itemSpacing = 16.dp,
        cardPadding = 18.dp,
        sectionSpacing = 20.dp,
    )
    AppTraceWindowWidthClass.LARGE -> AppTraceAdaptiveSpacing(
        outerPadding = 24.dp,
        itemSpacing = 20.dp,
        cardPadding = 20.dp,
        sectionSpacing = 24.dp,
    )
}

/** Maximum content width tokens to prevent unreadably wide text spans on large displays. */
object AppTraceContentMaxWidth {
    val DIALOG_MAX_WIDTH: Dp = 520.dp
    val SHEET_MAX_WIDTH: Dp = 560.dp
    val FORM_MAX_WIDTH: Dp = 680.dp
    val LIST_PANE_MIN_WIDTH: Dp = 320.dp
    val DETAIL_PANE_MIN_WIDTH: Dp = 380.dp
}

/** Calculates recommended grid column counts for card grids. */
object AppTraceGridColumns {
    fun forWidth(widthClass: AppTraceWindowWidthClass): Int = when (widthClass) {
        AppTraceWindowWidthClass.COMPACT -> 1
        AppTraceWindowWidthClass.MEDIUM -> 2
        AppTraceWindowWidthClass.EXPANDED -> 3
        AppTraceWindowWidthClass.LARGE -> 4
    }

    fun forWidthDp(widthDp: Dp): Int = when {
        widthDp < 600.dp -> 1
        widthDp < 900.dp -> 2
        widthDp < 1200.dp -> 3
        else -> 4
    }
}
