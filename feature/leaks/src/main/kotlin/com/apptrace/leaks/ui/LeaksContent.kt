package com.apptrace.leaks.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonStripIconButton
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import com.apptrace.leaks.composable.LeakGroupCard
import com.apptrace.leaks.composable.LeakReportRow
import com.apptrace.leaks.utils.LeakReport
import com.apptrace.leaks.utils.LeakWatcher

/**
 * Stateful route for the Memory Leaks inspector tab inside Device Studio.
 */
@Composable
fun LeaksScreen(
    palette: AppTracePalette,
    searchQuery: String = "",
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(key1 = context) {
        (context.applicationContext as? Application)?.let { app ->
            LeakWatcher.install(application = app)
        }
    }
    val leaks by LeakWatcher.leaks.collectAsState()
    val watchingCount by LeakWatcher.watchingCount.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LeaksContent(
        leaks = leaks,
        watchingCount = watchingCount,
        palette = palette,
        searchQuery = searchQuery,
        onClear = {
            if (leaks.isNotEmpty()) {
                showClearConfirm = true
            }
        },
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_leaks_clear_title),
            message = stringResource(
                id = R.string.apptrace_studio_leaks_clear_message,
                leaks.size,
            ),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                LeakWatcher.clear()
            },
            onDismissRequest = { showClearConfirm = false },
        )
    }
}

/**
 * Pure stateless UI for Memory Leaks matching Stitch `24. Memory Leaks`: status summary
 * strip with retained heap total, bordered leak report cards, and localized empty state.
 */
@Composable
fun LeaksContent(
    leaks: List<LeakReport>,
    watchingCount: Int,
    palette: AppTracePalette,
    onClear: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
) {
    val filteredLeaks = remember(key1 = leaks, key2 = searchQuery) {
        filterLeakReports(leaks = leaks, searchQuery = searchQuery)
    }
    val summaryTitle = when {
        watchingCount > 0 -> stringResource(id = R.string.apptrace_leaks_summary_watching, watchingCount, filteredLeaks.size)
        filteredLeaks.isEmpty() -> stringResource(id = R.string.apptrace_leaks_summary_zero)
        else -> stringResource(id = R.string.apptrace_leaks_summary_count, filteredLeaks.size)
    }
    val totalRetainedMb = remember(key1 = filteredLeaks) { filteredLeaks.sumOf { it.heapUsedMb } }
    val groupEnabled = LocalAppTraceSettings.current.groupLeaksItemsEnabled
    val expandedGroups = rememberSaveable(saver = SaveableBooleanMap.saver) { mutableStateMapOf() }
    val allLeakGroups = remember(key1 = filteredLeaks) {
        filteredLeaks.groupBy { it.className }
    }
    val canGroup = remember(key1 = allLeakGroups) {
        allLeakGroups.values.any { it.size > 1 }
    }
    val multiItemGroupKeys = remember(key1 = allLeakGroups) {
        allLeakGroups.filterValues { it.size > 1 }.keys.toList()
    }
    val groupedLeaks = remember(key1 = allLeakGroups, key2 = groupEnabled) {
        if (groupEnabled) allLeakGroups.entries.toList() else emptyList()
    }
    val summaryBg = if (filteredLeaks.isNotEmpty()) palette.errorSoft else palette.surfaceContainerLow
    val summaryFg = if (filteredLeaks.isNotEmpty()) palette.error else palette.onSurfaceVariant

    val listState = rememberLazyListState()
    CommonScaffold(
        title = stringResource(id = R.string.apptrace_leaks_badge_retained),
        palette = palette,
        showTopBar = false,
        showScrollbar = false,
        showScrollJumpControls = filteredLeaks.isNotEmpty(),
        isLoading = searchQuery.isNotBlank(),
        listState = listState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = summaryBg)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = summaryFg,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            modifier = Modifier
                                .fillMaxWidth(),
                            text = summaryTitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = summaryFg,
                        )

                        Text(
                            modifier = Modifier
                                .fillMaxWidth(),
                            text = stringResource(id = R.string.apptrace_leaks_heap_summary, totalRetainedMb),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.error,
                        )
                    }
                }
                if (leaks.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    ) {
                        TextButton(
                            onClick = onClear,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_clear),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.error,
                            )
                        }
                        val isExpandEnabled = groupEnabled && canGroup
                        val anyExpanded = isExpandEnabled && multiItemGroupKeys.any { expandedGroups[it] == true }

                        CommonStripIconButton(
                            icon = if (anyExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                            contentDescription = stringResource(
                                id = if (anyExpanded) {
                                    R.string.apptrace_feed_collapse_all
                                } else {
                                    R.string.apptrace_feed_expand_all
                                },
                            ),
                            active = false,
                            enabled = isExpandEnabled,
                            palette = palette,
                            activeTint = palette.error,
                            inactiveTint = palette.error.copy(alpha = 0.8f),
                            activeBackground = palette.error.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                            onClick = {
                                if (!isExpandEnabled) return@CommonStripIconButton
                                val expandTarget = !anyExpanded
                                multiItemGroupKeys.forEach { key ->
                                    expandedGroups[key] = expandTarget
                                }
                            },
                        )
                        CommonStripIconButton(
                            icon = Icons.Rounded.Layers,
                            contentDescription = stringResource(id = R.string.apptrace_feed_toggle_grouped),
                            active = groupEnabled && canGroup,
                            enabled = canGroup,
                            palette = palette,
                            activeTint = palette.error,
                            inactiveTint = palette.error.copy(alpha = 0.8f),
                            activeBackground = palette.error.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                            onClick = {
                                if (!canGroup) return@CommonStripIconButton
                                val target = !groupEnabled
                                onIntent(
                                    InspectorIntent.UpdateSettings { cur ->
                                        cur.copy(groupLeaksItemsEnabled = target)
                                    },
                                )
                            },
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant,
            )

            if (filteredLeaks.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 24.dp),
                ) {
                    val isSearching = leaks.isNotEmpty() && searchQuery.isNotBlank()
                    CommonEmptyState(
                        icon = Icons.Rounded.BugReport,
                        title = stringResource(
                            id = if (isSearching) {
                                R.string.apptrace_leaks_search_empty_title
                            } else {
                                R.string.apptrace_leaks_empty_title
                            },
                        ),
                        subtitle = stringResource(
                            id = if (isSearching) {
                                R.string.apptrace_leaks_search_empty_subtitle
                            } else {
                                R.string.apptrace_leaks_empty_subtitle
                            },
                        ),
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = if (groupEnabled) {
                        PaddingValues(vertical = 8.dp)
                    } else {
                        PaddingValues(all = 0.dp)
                    },
                    verticalArrangement = if (groupEnabled) {
                        Arrangement.spacedBy(space = 8.dp)
                    } else {
                        Arrangement.Top
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = if (groupEnabled) palette.background else palette.surface,
                        )
                        .verticalLazyScrollbar(
                            state = listState,
                            color = palette.primary,
                            alignEnd = true,
                        ),
                ) {
                        if (groupEnabled) {
                            itemsIndexed(
                                items = groupedLeaks,
                                key = { index, groupEntry -> "${groupEntry.key}_${groupEntry.value.firstOrNull()?.id ?: index}" },
                            ) { _, groupEntry ->
                                val className = groupEntry.key
                                val reports = groupEntry.value
                                if (reports.size > 1) {
                                    val isExpanded = expandedGroups[className] ?: false
                                    LeakGroupCard(
                                        reports = reports,
                                        isExpanded = isExpanded,
                                        palette = palette,
                                        onToggleExpanded = { expandedGroups[className] = !isExpanded },
                                        onCopy = { report ->
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = "Leak Report",
                                                    text = formatLeakReport(report = report),
                                                ),
                                            )
                                        },
                                    )
                                } else {
                                    val report = reports.firstOrNull() ?: return@itemsIndexed
                                    LeakReportRow(
                                        report = report,
                                        palette = palette,
                                        onCopy = {
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = "Leak Report",
                                                    text = formatLeakReport(report = report),
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = filteredLeaks,
                                key = { index, report -> "${report.id}_$index" },
                            ) { _, report ->
                                LeakReportRow(
                                    report = report,
                                    palette = palette,
                                    onCopy = {
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = "Leak Report",
                                                text = formatLeakReport(report = report),
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

/**
 * Filters leak reports by a case-insensitive query across class name and leak reason.
 */
internal fun filterLeakReports(
    leaks: List<LeakReport>,
    searchQuery: String,
): List<LeakReport> {
    val query = searchQuery.trim()
    if (query.isEmpty()) return leaks
    return leaks.filter { report ->
        report.className.containsIgnoreCase(other = query) ||
            report.reason.containsIgnoreCase(other = query)
    }
}

private fun formatLeakReport(report: LeakReport): String = buildString {
    appendLine("Memory Leak Detected")
    appendLine("Class: ${report.className}")
    appendLine("Reason: ${report.reason}")
    appendLine("Retained: ${report.retainedMillis} ms")
    appendLine("Heap: ${report.heapUsedMb} MB")
}

private val previewLeaks = listOf(
    LeakReport(
        id = 1L,
        className = "com.example.app.ui.CheckoutActivity",
        reason = "Activity destroyed",
        retainedMillis = 6_420L,
        detectedAtMillis = 1_797_901_700_000L,
        heapUsedMb = 148L,
    ),
)

@Preview(name = "LeaksContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LeaksContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LeaksContent(
            leaks = previewLeaks,
            watchingCount = 14,
            palette = LocalAppTracePalette.current,
            onClear = {},
            onIntent = {},
        )
    }
}

@Preview(name = "LeaksContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LeaksContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LeaksContent(
            leaks = previewLeaks,
            watchingCount = 14,
            palette = LocalAppTracePalette.current,
            onClear = {},
            onIntent = {},
        )
    }
}
