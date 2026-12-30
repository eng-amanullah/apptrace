package com.apptrace.feature.mock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonRowBadge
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
import com.apptrace.feature.mock.contract.MocksEvent

/**
 * Pure stateless UI for the Mocks bottom tab matching `code copy 3.html` (API Mocks — Minimal) 1:1.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    val shouldLoadMore by remember(
        key1 = listState,
        key2 = pagedGroups.size,
        key3 = visibleGroups.size
    ) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            pagedGroups.size < visibleGroups.size && lastVisible >= pagedGroups.size - 3
        }
    }
    LaunchedEffect(key1 = shouldLoadMore) {
        if (shouldLoadMore) {
            visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE
        }
    }

    CommonScaffold(
        title = "Mocks",
        palette = palette,
        showTopBar = false,
        showScrollJumpControls = true,
        listState = listState,
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(all = 0.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            item(key = "mock_summary_bar") {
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
                            val canGroup = mockRules.groupBy { it.pathPattern.trim().lowercase(java.util.Locale.US) }.values.any { it.size > 1 }
                            val multiRuleGroups = visibleGroups.filter { it.size > 1 }
                            val anyExpanded = multiRuleGroups.isNotEmpty() && multiRuleGroups.any { group ->
                                val key = group.first().pathPattern.trim().lowercase(java.util.Locale.US)
                                expandedOverrides[key] ?: group.any { it.enabled }
                            }
                            val isExpandEnabled = groupByEndpoint && (multiRuleGroups.isNotEmpty() || canGroup)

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
                                    multiRuleGroups.forEach { group ->
                                        val key = group.first().pathPattern.trim().lowercase(java.util.Locale.US)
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
            }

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
                            "${group.firstOrNull()?.pathPattern?.trim()?.lowercase(java.util.Locale.US)}_${index}"
                        } else {
                            "rule_${group.firstOrNull()?.id ?: index}"
                        }
                    },
                ) { _, group ->
                    val groupKey = group.firstOrNull()?.pathPattern?.trim()?.lowercase(java.util.Locale.US).orEmpty()
                    val endpointPath = group.first().pathPattern.trim()
                    val groupActiveCount = group.count { it.enabled }
                    val hasActiveRule = groupActiveCount > 0
                    val showGroupHeader = groupByEndpoint && group.size > 1
                    val isExpanded = !showGroupHeader || expandedOverrides[groupKey] ?: hasActiveRule

                    Surface(
                        shape = RoundedCornerShape(size = 12.dp),
                        color = palette.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (hasActiveRule) {
                                palette.primary.copy(alpha = 0.5f)
                            } else {
                                palette.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showGroupHeader) {
                                // Endpoint group header (tap to collapse/expand)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(color = palette.surfaceContainerLow)
                                        .clickable { expandedOverrides[groupKey] = !isExpanded }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = endpointPath,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(weight = 1f),
                                    )
                                    Text(
                                        text = if (hasActiveRule) {
                                            "$groupActiveCount active • ${group.size}"
                                        } else {
                                            "${group.size} ${if (group.size == 1) "rule" else "rules"}"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasActiveRule) palette.primary else palette.onSurfaceVariant,
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) {
                                            Icons.Rounded.KeyboardArrowUp
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = if (isExpanded) "Collapse endpoint mocks" else "Expand endpoint mocks",
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(size = 18.dp),
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (showGroupHeader) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = palette.outlineVariant.copy(alpha = 0.6f),
                                        )
                                    }

                                    // Mock rules under this endpoint
                                    group.forEachIndexed { index, rule ->
                                        val statusColor = if (!rule.enabled) {
                                            palette.onSurfaceVariant
                                        } else {
                                            when {
                                                rule.statusCode in 200..299 -> palette.success
                                                rule.statusCode in 400..499 -> palette.warning
                                                rule.statusCode >= 500 -> palette.error
                                                else -> palette.onSurfaceVariant
                                            }
                                        }
                                        val statusBg = if (!rule.enabled) {
                                            palette.surfaceContainer
                                        } else {
                                            when {
                                                rule.statusCode in 200..299 -> palette.successSoft
                                                rule.statusCode in 400..499 -> palette.warningSoft
                                                rule.statusCode >= 500 -> palette.errorSoft
                                                else -> palette.surfaceContainer
                                            }
                                        }
                                        val titleColor =
                                            if (rule.enabled && rule.statusCode >= 400) {
                                                statusColor
                                            } else {
                                                palette.onSurface
                                            }
                                        val bodyBytes = rule.responseBody.length.toLong()
                                        val stateLabel = if (rule.enabled) "Active" else "Paused"
                                        val isSelected = rule.id in selectedRuleIds

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    color = when {
                                                        isSelected -> palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
                                                        rule.enabled -> palette.surface
                                                        else -> palette.surfaceContainerLow
                                                    },
                                                )
                                                .combinedClickable(
                                                    onClick = {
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
                                                    },
                                                    onLongClick = {
                                                        selectedRuleIds = if (isSelected) {
                                                            selectedRuleIds - rule.id
                                                        } else {
                                                            selectedRuleIds + rule.id
                                                        }
                                                    },
                                                )
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                        ) {
                                            CommonRowBadge(
                                                label = rule.statusCode.toString(),
                                                textColor = statusColor,
                                                backgroundColor = statusBg,
                                            )

                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(
                                                    text = formatMockRuleRowTitle(
                                                        method = rule.method,
                                                        pathPattern = rule.pathPattern,
                                                        showGroupHeader = showGroupHeader,
                                                    ),
                                                    color = titleColor,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = if (showGroupHeader) 14.sp else 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = if (showGroupHeader) 1 else Int.MAX_VALUE,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "Delay ${rule.delayMs} ms • ${
                                                        AppTraceFormat.bytes(
                                                            size = bodyBytes
                                                        )
                                                    } • $stateLabel",
                                                    color = palette.onSurfaceVariant,
                                                    fontSize = 12.sp,
                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                )
                                            }

                                            Switch(
                                                checked = rule.enabled,
                                                onCheckedChange = { wantEnabled ->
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
                                                                    onIntent = onIntent
                                                                )
                                                            )
                                                        }
                                                    } else {
                                                        onEvent(
                                                            MocksEvent.ToggleRule(
                                                                id = rule.id,
                                                                onIntent = onIntent
                                                            )
                                                        )
                                                    }
                                                },
                                            )
                                        }
                                        if (index < group.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 1.dp,
                                                color = palette.outlineVariant.copy(alpha = 0.5f),
                                            )
                                        }
                                    }
                                }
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
