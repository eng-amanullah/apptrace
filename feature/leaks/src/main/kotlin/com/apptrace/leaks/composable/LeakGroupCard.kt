package com.apptrace.leaks.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonFeedStyleGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.leaks.utils.LeakReport

/**
 * Edge-to-edge expandable group card for memory leak reports sharing the same retained
 * class name, styled identically to Activity Feed's group card.
 */
@Composable
internal fun LeakGroupCard(
    reports: List<LeakReport>,
    isExpanded: Boolean,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onCopy: (LeakReport) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latest = reports.firstOrNull() ?: return
    val simpleName = latest.className.substringAfterLast(delimiter = '.')
    val totalHeapMb = reports.sumOf { it.heapUsedMb }
    val statsLabel = buildList {
        add(stringResource(id = R.string.apptrace_leaks_group_heap, totalHeapMb))
        add(
            stringResource(
                id = R.string.apptrace_feed_group_latest,
                AppTraceFormat.time(epochMillis = latest.detectedAtMillis),
            ),
        )
    }.joinToString(separator = " · ")

    CommonFeedStyleGroupCard(
        title = simpleName,
        subtitle = latest.reason,
        statsLabel = statsLabel,
        countLabel = stringResource(id = R.string.apptrace_leaks_group_reports, reports.size),
        secondaryLabel = stringResource(id = R.string.apptrace_leaks_badge_retained),
        accentColor = palette.error,
        headerBackground = palette.errorSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f),
        borderColor = palette.error.copy(alpha = 0.4f),
        showIndicatorDot = true,
        isExpanded = isExpanded,
        onToggleExpanded = onToggleExpanded,
        palette = palette,
        modifier = modifier,
    ) {
        reports.forEachIndexed { index, report ->
            LeakReportRow(
                report = report,
                palette = palette,
                showBottomDivider = index < reports.lastIndex,
                onCopy = { onCopy(report) },
            )
        }
    }
}

private val previewLeakGroup = listOf(
    LeakReport(1L, "com.example.app.CheckoutActivity", "Activity destroyed", 6_420L, 1_797_901_700_000L, 148L),
    LeakReport(2L, "com.example.app.CheckoutActivity", "Activity destroyed", 5_100L, 1_797_901_600_000L, 142L),
)

@Preview(name = "LeakGroupCard — Expanded Light", showBackground = true, widthDp = 390)
@Composable
private fun LeakGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LeakGroupCard(
            reports = previewLeakGroup,
            isExpanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onCopy = {},
        )
    }
}

@Preview(name = "LeakGroupCard — Collapsed Dark", showBackground = true, widthDp = 390)
@Composable
private fun LeakGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LeakGroupCard(
            reports = previewLeakGroup,
            isExpanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onCopy = {},
        )
    }
}
