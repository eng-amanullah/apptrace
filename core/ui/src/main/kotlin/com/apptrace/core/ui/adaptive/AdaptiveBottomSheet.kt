package com.apptrace.core.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Width-constrained adaptive wrapper for bottom sheets and dialogs so they do not stretch
 * unreadably full-width on large tablets and desktop viewports.
 */
@Composable
fun AdaptiveBottomSheetContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxSheetWidth = if (this.maxWidth >= 600.dp) AppTraceContentMaxWidth.SHEET_MAX_WIDTH else this.maxWidth
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxSheetWidth),
        ) {
            content()
        }
    }
}
