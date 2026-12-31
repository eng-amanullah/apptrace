package com.apptrace.feature.recomposition.ui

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
import com.apptrace.feature.recomposition.tracker.RecompositionEntry
import com.apptrace.feature.recomposition.tracker.RecompositionStability

/**
 * Edge-to-edge expandable group card for Compose recomposition entries under the same
 * screen/file tag, styled identically to Activity Feed's group card.
 */
@Composable
internal fun RecompositionGroupCard(
    groupTitle: String,
    entries: List<RecompositionEntry>,
    isExpanded: Boolean,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onEntryClick: (RecompositionEntry) -> Unit,
    onCopy: (RecompositionEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalRecomps = entries.sumOf { it.count }
    val unstableCount = entries.count { it.stability == RecompositionStability.UNSTABLE }
    val hasUnstable = unstableCount > 0
    val hasWarm = !hasUnstable && entries.any { it.stability == RecompositionStability.WARM }
    val accentColor = when {
        hasUnstable -> palette.error
        hasWarm -> palette.warning
        else -> palette.success
    }
    val headerBg = when {
        hasUnstable -> palette.errorSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        hasWarm -> palette.warningSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        else -> palette.surfaceContainerLow
    }
    val borderColor = when {
        hasUnstable -> palette.error.copy(alpha = 0.4f)
        hasWarm -> palette.warning.copy(alpha = 0.4f)
        else -> palette.outlineVariant
    }
    val countLabel = stringResource(id = R.string.apptrace_recomp_group_composables, entries.size)
    val secondaryLabel = if (unstableCount > 0) {
        stringResource(id = R.string.apptrace_recomp_group_unstable, unstableCount)
    } else {
        null
    }
    val statsLabel = stringResource(id = R.string.apptrace_recomp_group_total, totalRecomps)

    CommonFeedStyleGroupCard(
        title = groupTitle,
        subtitle = entries.asSequence().map { it.name }.distinct().take(n = 3).joinToString(separator = " · ").ifBlank { null },
        statsLabel = statsLabel,
        countLabel = countLabel,
        secondaryLabel = secondaryLabel,
        accentColor = accentColor,
        headerBackground = headerBg,
        borderColor = borderColor,
        showIndicatorDot = hasUnstable,
        isExpanded = isExpanded,
        onToggleExpanded = onToggleExpanded,
        palette = palette,
        modifier = modifier,
    ) {
        entries.forEachIndexed { index, entry ->
            RecompositionRow(
                entry = entry,
                palette = palette,
                showBottomDivider = index < entries.lastIndex,
                onClick = { onEntryClick(entry) },
                onCopy = { onCopy(entry) },
            )
        }
    }
}

private val previewRecompGroupEntries = listOf(
    RecompositionEntry("ProductCard", "HomeScreen", 48, 1000L, 6000L, 106L, 9.4f, RecompositionStability.UNSTABLE),
    RecompositionEntry("CartBadge", "HomeScreen", 12, 1000L, 7000L, 545L, 1.8f, RecompositionStability.WARM),
)

@Preview(name = "RecompositionGroupCard — Expanded Light", showBackground = true, widthDp = 390)
@Composable
private fun RecompositionGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionGroupCard(
            groupTitle = "HomeScreen",
            entries = previewRecompGroupEntries,
            isExpanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onEntryClick = {},
            onCopy = {},
        )
    }
}

@Preview(name = "RecompositionGroupCard — Collapsed Dark", showBackground = true, widthDp = 390)
@Composable
private fun RecompositionGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        RecompositionGroupCard(
            groupTitle = "HomeScreen",
            entries = previewRecompGroupEntries,
            isExpanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onEntryClick = {},
            onCopy = {},
        )
    }
}
