package com.apptrace.feature.lifecycle.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonFeedStyleGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Edge-to-edge expandable group card for lifecycle transitions belonging to the same Activity,
 * Fragment, or Compose screen, styled identically to Activity Feed's group card.
 */
@Composable
internal fun LifecycleGroupCard(
    entries: List<LifecycleEventEntry>,
    isExpanded: Boolean,
    timeFormatter: SimpleDateFormat,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onEntryClick: (LifecycleEventEntry) -> Unit,
    onEntryCopy: (LifecycleEventEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latest = entries.firstOrNull() ?: return
    val badge = stringResource(
        id = when (latest.kind) {
            LifecycleEventEntry.KIND_FRAGMENT -> R.string.apptrace_lifecycle_kind_fragment
            LifecycleEventEntry.KIND_SCREEN -> R.string.apptrace_lifecycle_kind_screen
            else -> R.string.apptrace_lifecycle_kind_activity
        },
    )
    val accentColor = when (latest.event) {
        "RESUMED" -> palette.success
        "DESTROYED" -> palette.error
        "PAUSED", "STOPPED" -> palette.warning
        else -> palette.primary
    }
    val headerBg = when (latest.event) {
        "DESTROYED" -> palette.errorSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        "PAUSED", "STOPPED" -> palette.warningSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        else -> palette.surfaceContainerLow
    }
    val borderColor = when (latest.event) {
        "DESTROYED" -> palette.error.copy(alpha = 0.4f)
        "PAUSED", "STOPPED" -> palette.warning.copy(alpha = 0.4f)
        else -> palette.outlineVariant
    }
    val statsLabel = stringResource(
        id = R.string.apptrace_feed_group_latest,
        timeFormatter.format(Date(latest.timestampMillis)),
    )

    CommonFeedStyleGroupCard(
        title = latest.activityName,
        subtitle = latest.fullName.ifBlank { null },
        statsLabel = statsLabel,
        countLabel = stringResource(id = R.string.apptrace_lifecycle_group_events, entries.size),
        secondaryLabel = badge,
        accentColor = accentColor,
        headerBackground = headerBg,
        borderColor = borderColor,
        isExpanded = isExpanded,
        onToggleExpanded = onToggleExpanded,
        palette = palette,
        modifier = modifier,
    ) {
        entries.forEachIndexed { index, entry ->
            LifecycleEventRow(
                entry = entry,
                formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
                palette = palette,
                showBottomDivider = index < entries.lastIndex,
                onClick = { onEntryClick(entry) },
                onCopy = { onEntryCopy(entry) },
            )
        }
    }
}

private val previewLifecycleGroupEntries = listOf(
    LifecycleEventEntry(1L, "MainActivity", "com.apptrace.sample.MainActivity", "RESUMED", 1_700_000_002_000L),
    LifecycleEventEntry(2L, "MainActivity", "com.apptrace.sample.MainActivity", "STARTED", 1_700_000_001_500L),
)

@Preview(name = "LifecycleGroupCard — Expanded Light", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleGroupCard(
            entries = previewLifecycleGroupEntries,
            isExpanded = true,
            timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US),
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onEntryClick = {},
            onEntryCopy = {},
        )
    }
}

@Preview(name = "LifecycleGroupCard — Collapsed Dark", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LifecycleGroupCard(
            entries = previewLifecycleGroupEntries,
            isExpanded = false,
            timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US),
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onEntryClick = {},
            onEntryCopy = {},
        )
    }
}
