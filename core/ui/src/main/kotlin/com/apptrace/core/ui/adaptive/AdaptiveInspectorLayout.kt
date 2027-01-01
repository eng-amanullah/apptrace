package com.apptrace.core.ui.adaptive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette

/**
 * Reusable adaptive multi-pane inspector layout for list-detail and 3-pane inspection:
 * - **SinglePane**: Renders either list or detail content.
 * - **DualPane**: Renders list pane (40%) and detail pane (60%) side-by-side.
 * - **MultiPane**: Renders list pane (28%), detail pane (42%), and console/preview pane (30%) side-by-side.
 */
@Composable
fun AdaptiveInspectorLayout(
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    hasSelectedItem: Boolean = false,
    listPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
    previewPane: (@Composable () -> Unit)? = null,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthClass = classifyAppTraceWidth(widthDp = this.maxWidth)
        val mode = inspectorLayoutModeFor(widthClass = widthClass)

        when (mode) {
            AppTraceInspectorLayoutMode.SINGLE_PANE -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (hasSelectedItem) {
                        detailPane()
                    } else {
                        listPane()
                    }
                }
            }
            AppTraceInspectorLayoutMode.DUAL_PANE -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(weight = 0.40f)
                            .fillMaxHeight(),
                    ) {
                        listPane()
                    }
                    Surface(
                        color = palette.surface,
                        modifier = Modifier
                            .weight(weight = 0.60f)
                            .fillMaxHeight(),
                    ) {
                        detailPane()
                    }
                }
            }
            AppTraceInspectorLayoutMode.MULTI_PANE -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(weight = 0.28f)
                            .fillMaxHeight(),
                    ) {
                        listPane()
                    }
                    Surface(
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(weight = 0.42f)
                            .fillMaxHeight(),
                    ) {
                        detailPane()
                    }
                    Surface(
                        color = palette.surfaceContainerLow,
                        modifier = Modifier
                            .weight(weight = 0.30f)
                            .fillMaxHeight(),
                    ) {
                        previewPane?.invoke() ?: detailPane()
                    }
                }
            }
        }
    }
}
