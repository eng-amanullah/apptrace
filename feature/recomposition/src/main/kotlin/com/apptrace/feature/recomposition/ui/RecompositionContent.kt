package com.apptrace.feature.recomposition.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.recomposition.tracker.RecompositionEntry
import com.apptrace.feature.recomposition.tracker.RecompositionStability
import com.apptrace.feature.recomposition.tracker.RecompositionTracker
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import java.util.Locale

@Composable
fun RecompositionScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
    clearTrigger: Int = 0,
) {
    val entries by RecompositionTracker.entries.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LaunchedEffect(key1 = clearTrigger) {
        if ((clearTrigger > 0) && entries.isNotEmpty()) {
            showClearConfirm = true
        }
    }

    RecompositionContent(
        entries = entries,
        palette = palette,
        searchQuery = searchQuery,
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_recomp_clear_title),
            message = stringResource(id = R.string.apptrace_studio_recomp_clear_message, entries.size),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                RecompositionTracker.clear()
            },
        ) {
            showClearConfirm = false
        }
    }
}

@Composable
fun RecompositionContent(
    entries: List<RecompositionEntry>,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
) {
    val filters = RecompositionTracker.FILTERS
    val chipRowState = rememberLazyListState()
    var activeFilter by remember { mutableStateOf(value = AppTraceConstants.HTTP_METHOD_ALL) }
    var selectedEntry by remember { mutableStateOf<RecompositionEntry?>(value = null) }
    val expandedGroups = rememberSaveable(saver = SaveableBooleanMap.saver) { mutableStateMapOf() }
    val groupEnabled = LocalAppTraceSettings.current.groupRecompositionItemsEnabled

    val countsByFilter = remember(key1 = entries) {
        buildMap {
            put(AppTraceConstants.HTTP_METHOD_ALL, entries.size)
            entries.forEach { entry ->
                val label = entry.stability.label
                put(label, (get(label) ?: 0) + 1)
            }
        }
    }
    val unstableCount = countsByFilter[RecompositionStability.UNSTABLE.label] ?: 0
    val filtered = remember(key1 = entries, key2 = activeFilter, key3 = searchQuery) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val statusOk = (activeFilter == AppTraceConstants.HTTP_METHOD_ALL) || (entry.stability.label == activeFilter)
            val queryOk = q.isEmpty() ||
                entry.name.containsIgnoreCase(other = q) ||
                entry.tag.containsIgnoreCase(other = q)
            statusOk && queryOk
        }
    }

    val allRecompGroups = remember(key1 = filtered) {
        filtered.groupBy { it.tag.ifBlank { "Compose" } }
    }
    val canGroup = remember(key1 = allRecompGroups) {
        allRecompGroups.values.any { it.size > 1 }
    }
    val multiItemGroupKeys = remember(key1 = allRecompGroups) {
        allRecompGroups.filterValues { it.size > 1 }.keys.toList()
    }
    val groupedEntries = remember(key1 = allRecompGroups, key2 = groupEnabled) {
        if (groupEnabled) allRecompGroups.entries.toList() else emptyList()
    }

    val listState = rememberLazyListState()
    CommonScaffold(
        title = stringResource(id = R.string.apptrace_studio_tab_compose),
        palette = palette,
        showTopBar = false,
        showScrollbar = false,
        showScrollJumpControls = filtered.isNotEmpty(),
        isLoading = searchQuery.isNotBlank(),
        listState = listState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
        RecompositionFilterRow(
            filters = filters,
            activeFilter = activeFilter,
            listState = chipRowState,
            palette = palette,
            filterCount = { filter -> countsByFilter[filter] ?: 0 },
            onSelectFilter = { filter -> activeFilter = filter },
        )

        if (entries.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_studio_recomp_tracked_count, entries.size),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_studio_recomp_unstable_count, unstableCount),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (unstableCount > 0) palette.error else palette.success,
                    )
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
                                    cur.copy(groupRecompositionItemsEnabled = target)
                                },
                            )
                        },
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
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
                        icon = Icons.Rounded.Speed,
                        title = stringResource(id = R.string.apptrace_studio_recomp_empty_title),
                        subtitle = stringResource(id = R.string.apptrace_studio_recomp_empty_subtitle),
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
                                items = groupedEntries,
                                key = { index, groupEntry -> "${groupEntry.key}_${groupEntry.value.firstOrNull()?.name ?: index}" },
                            ) { _, groupEntry ->
                                val tag = groupEntry.key
                                val groupList = groupEntry.value
                                if (groupList.size > 1) {
                                    val isExpanded = expandedGroups[tag] ?: false
                                    RecompositionGroupCard(
                                        groupTitle = tag,
                                        entries = groupList,
                                        isExpanded = isExpanded,
                                        palette = palette,
                                        onToggleExpanded = { expandedGroups[tag] = !isExpanded },
                                        onEntryClick = { entry -> selectedEntry = entry },
                                        onCopy = { entry ->
                                            val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.name,
                                                    text = "${entry.name}: ${entry.count}x ($rateStr, ${entry.stability.label})",
                                                ),
                                            )
                                        },
                                    )
                                } else {
                                    val entry = groupList.firstOrNull() ?: return@itemsIndexed
                                    RecompositionRow(
                                        entry = entry,
                                        palette = palette,
                                        onClick = { selectedEntry = entry },
                                        onCopy = {
                                            val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.name,
                                                    text = "${entry.name}: ${entry.count}x ($rateStr, ${entry.stability.label})",
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = filtered,
                                key = { index, item -> "${item.name}_$index" },
                            ) { _, entry ->
                                RecompositionRow(
                                    entry = entry,
                                    palette = palette,
                                    onClick = { selectedEntry = entry },
                                    onCopy = {
                                        val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = entry.name,
                                                text = "${entry.name}: ${entry.count}x ($rateStr, ${entry.stability.label})",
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

    selectedEntry?.let { entry ->
        RecompositionDetailSheet(
            entry = entry,
            palette = palette,
            onCopy = {
                val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
                onIntent(
                    InspectorIntent.CopyText(
                        label = entry.name,
                        text = "${entry.name}: ${entry.count}x ($rateStr, ${entry.stability.label})",
                    ),
                )
            },
            onDismissRequest = { selectedEntry = null },
        )
    }
}

private val previewRecompEntries = listOf(
    RecompositionEntry("ProductCard", "Home", 48, 1000L, 6000L, 106L, 9.4f, RecompositionStability.UNSTABLE),
    RecompositionEntry("CartBadge", "TopBar", 12, 1000L, 7000L, 545L, 1.8f, RecompositionStability.WARM),
    RecompositionEntry("SettingsHeader", "Settings", 2, 1000L, 9000L, 8000L, 0.1f, RecompositionStability.STABLE),
)

@Preview(name = "RecompositionContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun RecompositionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionContent(
            entries = previewRecompEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}

@Preview(name = "RecompositionContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun RecompositionDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        RecompositionContent(
            entries = previewRecompEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
