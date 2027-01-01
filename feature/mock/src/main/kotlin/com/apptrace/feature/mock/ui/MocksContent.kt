package com.apptrace.feature.mock.ui

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AutoPrefetchOnScrollEffect
import com.apptrace.core.ui.common.CommonCardListShimmer
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSelectionBar
import com.apptrace.core.ui.common.CommonStripIconButton
import com.apptrace.core.ui.common.CommonSummaryBar
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.components.MockConflictBottomSheet
import com.apptrace.core.ui.components.findConflictingActiveMocks
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import com.apptrace.feature.inspector.utils.PreviewSampleData
import com.apptrace.feature.mock.composable.MockEndpointGroupCard
import com.apptrace.feature.mock.composable.MockRuleRow
import com.apptrace.feature.mock.contract.MocksEvent
import java.util.Locale

/**
 * Pure stateless UI for the Mocks bottom tab matching the Activity Feed flat row and group design.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun MocksContent(
    mockRules: List<MockRule>,
    groupedRules: List<List<MockRule>>,
    activeCount: Int,
    groupByEndpoint: Boolean = true,
    isLoading: Boolean = false,
    searchQuery: String = "",
    palette: AppTracePalette,
    onEvent: (event: MocksEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val listState = rememberLazyListState()
    var pendingConflict by remember { mutableStateOf<Pair<MockRule, List<MockRule>>?>(value = null) }
    val expandedOverrides = rememberSaveable(saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }
    var selectedRuleIds by rememberSaveable { mutableStateOf(value = emptySet<String>()) }
    var showDeleteConfirm by remember { mutableStateOf(value = false) }
    val visibleGroups = remember(groupedRules, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            groupedRules
        } else {
            groupedRules.mapNotNull { group ->
                group.filter { rule ->
                    rule.method.containsIgnoreCase(query) ||
                            rule.pathPattern.containsIgnoreCase(query) ||
                            rule.statusCode.toString().contains(query) ||
                            rule.responseBody.containsIgnoreCase(query) ||
                            rule.responseHeaders.any { (name, value) ->
                                name.containsIgnoreCase(query) || value.containsIgnoreCase(query)
                            }
                }.takeIf { it.isNotEmpty() }
            }
        }
    }
    val validRuleIds = remember(key1 = mockRules) {
        mockRules.map { it.id }.toSet()
    }
    LaunchedEffect(key1 = validRuleIds) {
        if (selectedRuleIds.isNotEmpty()) {
            val pruned = selectedRuleIds.intersect(other = validRuleIds)
            if (pruned.size != selectedRuleIds.size) {
                selectedRuleIds = pruned
                if (pruned.isEmpty()) {
                    showDeleteConfirm = false
                }
            }
        }
    }
    val inSelectionMode = selectedRuleIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedRuleIds = emptySet()
    }
    var visibleCount by rememberSaveable(visibleGroups.size, searchQuery) {
        mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
    }
    val pagedGroups = remember(key1 = visibleGroups, key2 = visibleCount) {
        visibleGroups.take(n = visibleCount)
    }
    AutoPrefetchOnScrollEffect(
        listState = listState,
        loadedCount = pagedGroups.size,
        hasMore = pagedGroups.size < visibleGroups.size,
        onLoadMore = { visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE },
    )

    CommonScaffold(
        title = "Mocks",
        palette = palette,
        showTopBar = false,
        showScrollJumpControls = true,
        listState = listState,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (inSelectionMode) {
                val activeGroupIds = visibleGroups
                    .filter { group -> group.any { it.id in selectedRuleIds } }
                    .flatten()
                    .map { it.id }
                    .toSet()
                val allSelected =
                    activeGroupIds.isNotEmpty() && selectedRuleIds.containsAll(elements = activeGroupIds)
                CommonSelectionBar(
                    selectedCount = selectedRuleIds.size,
                    allSelected = allSelected,
                    palette = palette,
                    onToggleSelectAll = {
                        selectedRuleIds = if (allSelected) emptySet() else activeGroupIds
                    },
                    onDeleteClick = { showDeleteConfirm = true },
                )
            } else {
                CommonSummaryBar(
                    title = stringResource(
                        id = R.string.apptrace_mock_active_summary,
                        activeCount,
                        mockRules.size,
                    ),
                    palette = palette,
                    verticalPadding = 0.dp,
                    trailing = {
                        TextButton(
                            onClick = {
                                onIntent(InspectorIntent.PushRoute(MockEditorRoute()))
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 16.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_new_rule),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                        val canGroup = mockRules.groupBy {
                            it.pathPattern.trim().lowercase(Locale.US)
                        }.values.any { it.size > 1 }
                        val multiRuleGroups = visibleGroups.filter { it.size > 1 }
                        val anyExpanded =
                            multiRuleGroups.isNotEmpty() && multiRuleGroups.any { group ->
                                val key =
                                    group.firstOrNull()?.pathPattern?.trim()?.lowercase(Locale.US)
                                        ?: return@any false
                                expandedOverrides[key] ?: group.any { it.enabled }
                            }
                        val isExpandEnabled =
                            groupByEndpoint && (multiRuleGroups.isNotEmpty() || canGroup)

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
                                multiRuleGroups.forEach { group ->
                                    val key = group.firstOrNull()?.pathPattern?.trim()
                                        ?.lowercase(Locale.US)
                                        ?: return@forEach
                                    expandedOverrides[key] = expandTarget
                                }
                            },
                        )
                        CommonStripIconButton(
                            icon = Icons.Rounded.Layers,
                            contentDescription = stringResource(id = R.string.apptrace_feed_toggle_grouped),
                            active = groupByEndpoint && canGroup,
                            enabled = canGroup,
                            palette = palette,
                            onClick = {
                                if (!canGroup) return@CommonStripIconButton
                                val target = !groupByEndpoint
                                onIntent(
                                    InspectorIntent.UpdateSettings { cur ->
                                        cur.copy(groupMockItemsEnabled = target)
                                    },
                                )
                            },
                        )
                    },
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(weight = 1f),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = if (groupByEndpoint) {
                        PaddingValues(vertical = 8.dp)
                    } else {
                        PaddingValues(all = 0.dp)
                    },
                    verticalArrangement = if (groupByEndpoint) {
                        Arrangement.spacedBy(space = 8.dp)
                    } else {
                        Arrangement.Top
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = if (groupByEndpoint) palette.background else palette.surface,
                        ),
                ) {

                    if (visibleGroups.isEmpty() && isLoading && searchQuery.isBlank()) {
                        item(key = "mock_loading_shimmer") {
                            CommonCardListShimmer(palette = palette)
                        }
                    } else if (visibleGroups.isEmpty()) {
                        item(key = "mock_empty") {
                            CommonEmptyState(
                                icon = Icons.Rounded.Science,
                                title = stringResource(id = R.string.apptrace_mock_empty_title),
                                subtitle = stringResource(id = R.string.apptrace_mock_empty_subtitle),
                                palette = palette,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = pagedGroups,
                            key = { index, group ->
                                if (groupByEndpoint) {
                                    "${
                                        group.firstOrNull()?.pathPattern?.trim()
                                            ?.lowercase(Locale.US)
                                    }_$index"
                                } else {
                                    "rule_${group.firstOrNull()?.id ?: index}_$index"
                                }
                            },
                        ) { _, group ->
                            val firstRule = group.firstOrNull() ?: return@itemsIndexed
                            val groupKey = firstRule.pathPattern.trim().lowercase(Locale.US)
                            val endpointPath = firstRule.pathPattern.trim()
                            val hasActiveRule = group.any { it.enabled }
                            val showGroupHeader = groupByEndpoint && group.size > 1
                            val isExpanded =
                                !showGroupHeader || (expandedOverrides[groupKey] ?: hasActiveRule)

                            val onRuleClick: (MockRule) -> Unit = { rule ->
                                val isSelected = rule.id in selectedRuleIds
                                if (inSelectionMode) {
                                    selectedRuleIds = if (isSelected) {
                                        selectedRuleIds - rule.id
                                    } else {
                                        selectedRuleIds + rule.id
                                    }
                                } else {
                                    onIntent(
                                        InspectorIntent.PushRoute(
                                            MockEditorRoute(existingRule = rule),
                                        ),
                                    )
                                }
                            }
                            val onRuleLongClick: (MockRule) -> Unit = { rule ->
                                val isSelected = rule.id in selectedRuleIds
                                selectedRuleIds = if (isSelected) {
                                    selectedRuleIds - rule.id
                                } else {
                                    selectedRuleIds + rule.id
                                }
                            }
                            val onRuleToggle: (MockRule, Boolean) -> Unit = { rule, wantEnabled ->
                                if (wantEnabled) {
                                    val conflicts = findConflictingActiveMocks(
                                        target = rule,
                                        allRules = mockRules,
                                    )
                                    if (conflicts.isNotEmpty()) {
                                        pendingConflict = rule to conflicts
                                    } else {
                                        onEvent(
                                            MocksEvent.ToggleRule(
                                                id = rule.id,
                                                onIntent = onIntent,
                                            ),
                                        )
                                    }
                                } else {
                                    onEvent(
                                        MocksEvent.ToggleRule(
                                            id = rule.id,
                                            onIntent = onIntent,
                                        ),
                                    )
                                }
                            }

                            if (showGroupHeader) {
                                MockEndpointGroupCard(
                                    endpointPath = endpointPath,
                                    rules = group,
                                    isExpanded = isExpanded,
                                    selectedRuleIds = selectedRuleIds,
                                    palette = palette,
                                    onToggleExpanded = {
                                        expandedOverrides[groupKey] = !isExpanded
                                    },
                                    onRuleClick = onRuleClick,
                                    onRuleLongClick = onRuleLongClick,
                                    onRuleToggleEnabled = onRuleToggle,
                                )
                            } else {
                                MockRuleRow(
                                    rule = firstRule,
                                    isSelected = firstRule.id in selectedRuleIds,
                                    showGroupHeader = false,
                                    palette = palette,
                                    onClick = { onRuleClick(firstRule) },
                                    onLongClick = { onRuleLongClick(firstRule) },
                                    onToggleEnabled = { wantEnabled ->
                                        onRuleToggle(
                                            firstRule,
                                            wantEnabled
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

    if (showDeleteConfirm && selectedRuleIds.isNotEmpty()) {
        val count = selectedRuleIds.size
        DeleteConfirmBottomSheet(
            title = "Delete $count mock ${if (count == 1) "rule" else "rules"}?",
            message = "This will permanently remove the selected mock ${if (count == 1) "rule" else "rules"}.",
            palette = palette,
            onConfirm = {
                selectedRuleIds.forEach { id ->
                    onIntent(InspectorIntent.RemoveMockRule(id = id))
                }
                selectedRuleIds = emptySet()
            },
            onDismissRequest = { showDeleteConfirm = false },
        )
    }

    pendingConflict?.let { (targetRule, conflicts) ->
        MockConflictBottomSheet(
            targetRule = targetRule,
            conflictingRules = conflicts,
            palette = palette,
            onSwitchToTarget = {
                conflicts.forEach { active ->
                    onEvent(MocksEvent.ToggleRule(id = active.id, onIntent = onIntent))
                }
                onEvent(MocksEvent.ToggleRule(id = targetRule.id, onIntent = onIntent))
            },
            onDismissRequest = { pendingConflict = null },
        )
    }
}

@Preview(name = "MocksContent — Light", showBackground = true, widthDp = 390, heightDp = 700)
@Composable
private fun MocksContentLightPreview() {
    val rules = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MocksContent(
            mockRules = rules,
            groupedRules = rules.groupBy { it.pathPattern }.values.toList(),
            activeCount = rules.count { it.enabled },
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "MocksContent — Dark", showBackground = true, widthDp = 390, heightDp = 700)
@Composable
private fun MocksContentDarkPreview() {
    val rules = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MocksContent(
            mockRules = rules,
            groupedRules = rules.groupBy { it.pathPattern }.values.toList(),
            activeCount = rules.count { it.enabled },
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

/**
 * Formats the primary row label for a mock rule.
 * Shows only [method] inside an expanded endpoint group header, or the full endpoint when ungrouped.
 */
internal fun formatMockRuleRowTitle(
    method: String,
    pathPattern: String,
    showGroupHeader: Boolean,
): String {
    val cleanMethod = method.trim()
    if (showGroupHeader) return cleanMethod
    val cleanPath = pathPattern.trim()
    return if (cleanPath.isEmpty()) cleanMethod else "$cleanMethod $cleanPath"
}
