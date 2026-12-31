package com.apptrace.logcat.composable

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
import com.apptrace.logcat.utils.LogcatEntry

/**
 * Edge-to-edge expandable group card for Logcat entries sharing the same tag,
 * styled identically to Activity Feed's group card.
 */
@Composable
internal fun LogcatGroupCard(
    tag: String,
    entries: List<LogcatEntry>,
    isExpanded: Boolean,
    expandedEntryId: Long?,
    palette: AppTracePalette,
    onToggleGroupExpanded: () -> Unit,
    onToggleEntryExpanded: (Long) -> Unit,
    onCopy: (LogcatEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latest = entries.firstOrNull() ?: return
    val errorCount = entries.count { (it.level == "E") || (it.level == "A") || (it.level == "F") }
    val hasError = errorCount > 0
    val hasWarning = !hasError && entries.any { it.level == "W" }
    val accentColor = when {
        hasError -> palette.error
        hasWarning -> palette.warning
        else -> palette.primary
    }
    val headerBg = when {
        hasError -> palette.errorSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        hasWarning -> palette.warningSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        else -> palette.surfaceContainerLow
    }
    val borderColor = when {
        hasError -> palette.error.copy(alpha = 0.4f)
        hasWarning -> palette.warning.copy(alpha = 0.4f)
        else -> palette.outlineVariant
    }
    val countLabel = stringResource(id = R.string.apptrace_logcat_group_entries, entries.size)
    val secondaryLabel = if (errorCount > 0) {
        stringResource(id = R.string.apptrace_logcat_group_errors, errorCount)
    } else {
        latest.level
    }
    val statsLabel = latest.timestamp.takeIf { it.isNotBlank() }?.let { ts ->
        stringResource(id = R.string.apptrace_feed_group_latest, ts)
    }

    CommonFeedStyleGroupCard(
        title = tag.ifBlank { "Logcat" },
        subtitle = latest.message.ifBlank { null },
        statsLabel = statsLabel,
        countLabel = countLabel,
        secondaryLabel = secondaryLabel,
        accentColor = accentColor,
        headerBackground = headerBg,
        borderColor = borderColor,
        showIndicatorDot = hasError,
        isExpanded = isExpanded,
        onToggleExpanded = onToggleGroupExpanded,
        palette = palette,
        modifier = modifier,
    ) {
        entries.forEachIndexed { index, entry ->
            LogcatRow(
                entry = entry,
                expanded = entry.id == expandedEntryId,
                palette = palette,
                showBottomDivider = index < entries.lastIndex,
                onToggleExpand = { onToggleEntryExpanded(entry.id) },
                onCopy = { onCopy(entry) },
            )
        }
    }
}

private val previewLogcatGroupEntries = listOf(
    LogcatEntry(1L, "12:00:01.100", "E", "NetworkClient", "Timeout after 10s", "E/NetworkClient: Timeout after 10s"),
    LogcatEntry(2L, "12:00:00.900", "D", "NetworkClient", "GET /v1/users", "D/NetworkClient: GET /v1/users"),
)

@Preview(name = "LogcatGroupCard — Expanded Light", showBackground = true, widthDp = 390)
@Composable
private fun LogcatGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LogcatGroupCard(
            tag = "NetworkClient",
            entries = previewLogcatGroupEntries,
            isExpanded = true,
            expandedEntryId = null,
            palette = LocalAppTracePalette.current,
            onToggleGroupExpanded = {},
            onToggleEntryExpanded = {},
            onCopy = {},
        )
    }
}

@Preview(name = "LogcatGroupCard — Collapsed Dark", showBackground = true, widthDp = 390)
@Composable
private fun LogcatGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LogcatGroupCard(
            tag = "NetworkClient",
            entries = previewLogcatGroupEntries,
            isExpanded = false,
            expandedEntryId = null,
            palette = LocalAppTracePalette.current,
            onToggleGroupExpanded = {},
            onToggleEntryExpanded = {},
            onCopy = {},
        )
    }
}
