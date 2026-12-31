package com.apptrace.feature.lifecycle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonStripIconButton
import com.apptrace.core.ui.common.CommonSummaryBar
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LifecycleEventsScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
    clearTrigger: Int = 0,
) {
    val entries by ActivityLifecycleTracker.entries.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LaunchedEffect(key1 = clearTrigger) {
        if ((clearTrigger > 0) && entries.isNotEmpty()) {
            showClearConfirm = true
        }
    }

    LifecycleEventsContent(
        entries = entries,
        palette = palette,
        searchQuery = searchQuery,
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_lifecycle_clear_title),
            message = stringResource(
                id = R.string.apptrace_studio_lifecycle_clear_message,
                entries.size
            ),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                ActivityLifecycleTracker.clear()
            },
        ) {
            showClearConfirm = false
        }
    }
}

@Composable
fun LifecycleEventsContent(
    entries: List<LifecycleEventEntry>,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
) {
    val events = ActivityLifecycleTracker.EVENTS
    val chipRowState = rememberLazyListState()
    var activeEvent by remember { mutableStateOf(value = AppTraceConstants.HTTP_METHOD_ALL) }
    var selectedEntry by remember { mutableStateOf<LifecycleEventEntry?>(value = null) }
    val expandedGroups = rememberSaveable(saver = SaveableBooleanMap.saver) { mutableStateMapOf() }
    val groupEnabled = LocalAppTraceSettings.current.groupLifecycleItemsEnabled
    val timeFormatter = remember {
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    }

    val countsByEvent = remember(key1 = entries) {
        buildMap {
            put(AppTraceConstants.HTTP_METHOD_ALL, entries.size)
            entries.forEach { entry ->
                put(entry.event, (get(entry.event) ?: 0) + 1)
            }
        }
    }

    val filtered = remember(key1 = entries, key2 = activeEvent, key3 = searchQuery) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val stateOk = (activeEvent == AppTraceConstants.HTTP_METHOD_ALL) || (entry.event == activeEvent)
            val queryOk = q.isEmpty() ||
                    entry.activityName.containsIgnoreCase(other = q) ||
                    entry.fullName.containsIgnoreCase(other = q) ||
                    entry.event.containsIgnoreCase(other = q)
            stateOk && queryOk
        }
    }

    var visibleCount by rememberSaveable { mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE) }
    LaunchedEffect(key1 = activeEvent, key2 = searchQuery) {
        visibleCount = AppTraceConstants.DEFAULT_PAGE_SIZE
    }

    val paginatedFiltered = remember(key1 = filtered, key2 = visibleCount) {
        filtered.take(n = visibleCount)
    }

    val allLifecycleGroups = remember(key1 = filtered) {
        filtered.groupBy { "${it.kind}:${it.fullName}" }
    }
    val canGroup = remember(key1 = allLifecycleGroups) {
        allLifecycleGroups.values.any { it.size > 1 }
    }
    val multiItemGroupKeys = remember(key1 = allLifecycleGroups) {
        allLifecycleGroups.filterValues { it.size > 1 }.keys.toList()
    }

    val groupedEntries = remember(key1 = allLifecycleGroups, key2 = groupEnabled) {
        if (groupEnabled) {
            allLifecycleGroups.entries.toList()
        } else {
            emptyList()
        }
    }
    val paginatedGroupedEntries = remember(key1 = groupedEntries, key2 = visibleCount) {
        groupedEntries.take(n = visibleCount)
    }

    val listState = rememberLazyListState()
    CommonScaffold(
        title = stringResource(id = R.string.apptrace_studio_tab_lifecycle),
        palette = palette,
        showTopBar = false,
        showScrollbar = false,
        showScrollJumpControls = filtered.isNotEmpty(),
        listState = listState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            LifecycleFilterRow(
                events = events,
                activeEvent = activeEvent,
                listState = chipRowState,
                palette = palette,
                eventCount = { event -> countsByEvent[event] ?: 0 },
                onSelectEvent = { event -> activeEvent = event },
            )

            if (filtered.isNotEmpty()) {
                val isExpandEnabled = groupEnabled && canGroup
                val anyExpanded = isExpandEnabled && multiItemGroupKeys.any { expandedGroups[it] == true }
                CommonSummaryBar(
                    title = stringResource(
                        id = R.string.apptrace_studio_lifecycle_count,
                        filtered.size,
                    ),
                    palette = palette,
                    verticalPadding = 4.dp,
                    trailing = {
                        CommonStripIconButton(
                            modifier = Modifier
                                .padding(end = 4.dp),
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
                            onClick = {
                                if (!canGroup) return@CommonStripIconButton
                                val target = !groupEnabled
                                onIntent(
                                    InspectorIntent.UpdateSettings { cur ->
                                        cur.copy(groupLifecycleItemsEnabled = target)
                                    },
                                )
                            },
                        )
                    },
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) {
                if (filtered.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(all = 24.dp),
                    ) {
                        CommonEmptyState(
                            icon = Icons.Rounded.History,
                            title = stringResource(id = R.string.apptrace_studio_lifecycle_empty_title),
                            subtitle = stringResource(id = R.string.apptrace_studio_lifecycle_empty_subtitle),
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
                                items = paginatedGroupedEntries,
                                key = { index, groupEntry -> "${groupEntry.key}_${groupEntry.value.firstOrNull()?.id ?: index}" },
                            ) { _, groupEntry ->
                                val key = groupEntry.key
                                val groupList = groupEntry.value
                                if (groupList.size > 1) {
                                    val isExpanded = expandedGroups[key] ?: false
                                    LifecycleGroupCard(
                                        entries = groupList,
                                        isExpanded = isExpanded,
                                        timeFormatter = timeFormatter,
                                        palette = palette,
                                        onToggleExpanded = { expandedGroups[key] = !isExpanded },
                                        onEntryClick = { entry -> selectedEntry = entry },
                                        onEntryCopy = { entry ->
                                            val durationPart =
                                                entry.durationMs?.let { " ($it ms)" }.orEmpty()
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.activityName,
                                                    text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
                                                ),
                                            )
                                        },
                                    )
                                } else {
                                    val entry = groupList.firstOrNull() ?: return@itemsIndexed
                                    LifecycleEventRow(
                                        entry = entry,
                                        formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
                                        palette = palette,
                                        onClick = { selectedEntry = entry },
                                        onCopy = {
                                            val durationPart =
                                                entry.durationMs?.let { " ($it ms)" }.orEmpty()
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.activityName,
                                                    text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = paginatedFiltered,
                                key = { index, entry -> "${entry.id}_$index" },
                            ) { _, entry ->
                                LifecycleEventRow(
                                    entry = entry,
                                    formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
                                    palette = palette,
                                    onClick = { selectedEntry = entry },
                                    onCopy = {
                                        val durationPart =
                                            entry.durationMs?.let { " (${it} ms)" }.orEmpty()
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = entry.activityName,
                                                text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
                                            ),
                                        )
                                    },
                                )
                            }
                        }

                        if (filtered.size > visibleCount) {
                            item(key = "lifecycle_load_more") {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE }
                                        .padding(vertical = 12.dp),
                                ) {
                                    Text(
                                        text = "Load More (${filtered.size - visibleCount} remaining)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        LifecycleEventDetailSheet(
            entry = entry,
            formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
            palette = palette,
            onCopy = {
                val durationPart = entry.durationMs?.let { " (${it} ms)" }.orEmpty()
                onIntent(
                    InspectorIntent.CopyText(
                        label = entry.activityName,
                        text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
                    ),
                )
            },
            onDismissRequest = { selectedEntry = null },
        )
    }
}

private val previewLifecycleEntries = listOf(
    LifecycleEventEntry(
        1L,
        "MainActivity",
        "com.apptrace.sample.MainActivity",
        "RESUMED",
        1_700_000_002_000L
    ),
    LifecycleEventEntry(
        2L,
        "CheckoutActivity",
        "com.apptrace.sample.CheckoutActivity",
        "PAUSED",
        1_700_000_001_500L,
        durationMs = 4_230L
    ),
    LifecycleEventEntry(
        3L,
        "CheckoutActivity",
        "com.apptrace.sample.CheckoutActivity",
        "CREATED",
        1_699_999_997_200L
    ),
)

@Preview(
    name = "LifecycleEventsContent — Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun LifecycleEventsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleEventsContent(
            entries = previewLifecycleEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}

@Preview(
    name = "LifecycleEventsContent — Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun LifecycleEventsDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LifecycleEventsContent(
            entries = previewLifecycleEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
