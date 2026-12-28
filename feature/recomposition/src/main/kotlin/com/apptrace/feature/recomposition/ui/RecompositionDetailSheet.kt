package com.apptrace.feature.recomposition.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.recomposition.tracker.RecompositionEntry
import com.apptrace.feature.recomposition.tracker.RecompositionStability
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Detail bottom sheet for a tracked [RecompositionEntry] with recomposition metrics
 * and a copy action.
 */
@Composable
internal fun RecompositionDetailSheet(
    entry: RecompositionEntry,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }
    val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)

    CommonBottomSheet(
        title = entry.name,
        subtitle = "Compose • ${entry.stability.label}",
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    RecompositionDetailField(label = "Tag", value = entry.tag.ifBlank { "Compose" }, palette = palette)
                    RecompositionDetailField(label = "Invocations / Recompositions", value = "${entry.count}×", palette = palette)
                    RecompositionDetailField(label = "Rate", value = rateStr, palette = palette)
                    if (entry.avgIntervalMs > 0L) {
                        RecompositionDetailField(label = "Average Interval", value = "${entry.avgIntervalMs} ms", palette = palette)
                    }
                    RecompositionDetailField(
                        label = "First Seen",
                        value = timeFormatter.format(Date(entry.firstTimestampMillis)),
                        palette = palette,
                    )
                    RecompositionDetailField(
                        label = "Last Seen",
                        value = timeFormatter.format(Date(entry.lastTimestampMillis)),
                        palette = palette,
                    )
                }
            }
            CommonButton(
                text = "Copy Details",
                palette = palette,
                onClick = onCopy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

private val previewRecompositionDetailEntry = RecompositionEntry(
    name = "ProductCard",
    tag = "HomeScreen",
    count = 48,
    firstTimestampMillis = 1_700_000_000_000L,
    lastTimestampMillis = 1_700_000_006_000L,
    avgIntervalMs = 106L,
    ratePerSecond = 9.4f,
    stability = RecompositionStability.UNSTABLE,
)

@Preview(name = "RecompositionDetailSheet — Light", showBackground = true, widthDp = 390, heightDp = 480)
@Composable
private fun RecompositionDetailSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionDetailSheet(
            entry = previewRecompositionDetailEntry,
            palette = LocalAppTracePalette.current,
            onCopy = {},
            onDismissRequest = {},
        )
    }
}

@Preview(name = "RecompositionDetailSheet — Dark", showBackground = true, widthDp = 390, heightDp = 480)
@Composable
private fun RecompositionDetailSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        RecompositionDetailSheet(
            entry = previewRecompositionDetailEntry,
            palette = LocalAppTracePalette.current,
            onCopy = {},
            onDismissRequest = {},
        )
    }
}
