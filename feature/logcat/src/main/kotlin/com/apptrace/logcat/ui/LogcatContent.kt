package com.apptrace.logcat.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonStripIconButton
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.LocalAppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.logcat.composable.LogcatGroupCard
import com.apptrace.logcat.composable.LogcatRow
import com.apptrace.logcat.utils.LogcatEntry
import com.apptrace.logcat.utils.LogcatParser
import kotlinx.coroutines.launch

@Composable
fun LogcatContent(
    entries: List<LogcatEntry>,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    packageName: String = "",
    pid: Int? = null,
    searchQuery: String = "",
    onActiveLevelChanged: (String) -> Unit = {},
) {
    val levels = LogcatParser.LEVELS
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { levels.size })
    val coroutineScope = rememberCoroutineScope()
    var expandedId by rememberSaveable { mutableStateOf<Long?>(value = null) }
    val expandedGroups =
        rememberSaveable(saver = SaveableBooleanMap.saver) { mutableStateMapOf() }
    val groupEnabled = LocalAppTraceSettings.current.groupLogcatItemsEnabled

    val latestId = entries.firstOrNull()?.id
    val levelCounts = remember(key1 = entries, key2 = searchQuery) {
        LogcatParser.countByLevel(entries = entries, searchQuery = searchQuery)
    }
    val tabs = remember(key1 = levelCounts) {
        levels.map { level ->
            CommonTabItem(label = level, count = levelCounts[level])
        }
    }

    val activePageLevel = levels.getOrElse(pagerState.currentPage) { AppTraceConstants.HTTP_METHOD_ALL }
    LaunchedEffect(key1 = activePageLevel) {
        onActiveLevelChanged(activePageLevel)
    }
    val allPageGroupKeys = remember(
        key1 = entries,
        key2 = activePageLevel,
        key3 = searchQuery,
    ) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val noiseOk = !LogcatParser.isSystemNoise(entry = entry)
            val levelOk = LogcatParser.matchesLevel(
                entryLevel = entry.level,
                tabLevel = activePageLevel,
            )
            val queryOk = q.isEmpty() ||
                entry.tag.containsIgnoreCase(other = q) ||
                entry.message.containsIgnoreCase(other = q)
            noiseOk && levelOk && queryOk
        }.groupBy { it.tag.ifBlank { "Logcat" } }
            .filterValues { it.size > 1 }
            .keys
            .toList()
    }
    val canGroup = allPageGroupKeys.isNotEmpty()
    val isExpandEnabled = groupEnabled && canGroup
    val anyExpanded = isExpandEnabled && allPageGroupKeys.any { expandedGroups[it] == true }

    val listStates = levels.indices.map { rememberLazyListState() }
    CommonScaffold(
        title = stringResource(id = R.string.apptrace_studio_tab_logcat),
        palette = palette,
        showTopBar = false,
        showScrollbar = false,
        showScrollJumpControls = true,
        listState = listStates[pagerState.currentPage.coerceIn(0, listStates.lastIndex)],
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            CommonTabBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { index ->
                    coroutineScope.launch { pagerState.scrollToPage(page = index) }
                },
            )

            if (packageName.isNotBlank() || entries.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = when {
                            packageName.isNotBlank() && pid != null -> "$packageName (PID $pid)"
                            packageName.isNotBlank() -> packageName
                            else -> stringResource(id = R.string.apptrace_studio_logcat_count, entries.size)
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(end = 8.dp),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 2.dp),
                    ) {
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
                                allPageGroupKeys.forEach { key ->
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
                                        cur.copy(groupLogcatItemsEnabled = target)
                                    },
                                )
                            },
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                )
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { page ->
                val pageLevel = levels.getOrElse(page) { AppTraceConstants.HTTP_METHOD_ALL }
                var visibleCount by remember(key1 = latestId, key2 = pageLevel) {
                    mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
                }
                val filtered = remember(
                    key1 = entries,
                    key2 = pageLevel,
                    key3 = searchQuery,
                ) {
                    val q = searchQuery.trim()
                    entries.filter { entry ->
                        val noiseOk = !LogcatParser.isSystemNoise(entry = entry)
                        val levelOk = LogcatParser.matchesLevel(
                            entryLevel = entry.level,
                            tabLevel = pageLevel,
                        )
                        val queryOk = q.isEmpty() ||
                                entry.tag.containsIgnoreCase(other = q) ||
                                entry.message.containsIgnoreCase(other = q)
                        noiseOk && levelOk && queryOk
                    }
                }
                val listState = listStates[page]
                LaunchedEffect(key1 = pageLevel, key2 = searchQuery, key3 = groupEnabled) {
                    visibleCount = AppTraceConstants.DEFAULT_PAGE_SIZE
                }
                val pagedEntries = remember(key1 = filtered, key2 = visibleCount) {
                    filtered.take(n = visibleCount)
                }
                val groupedEntries = remember(key1 = pagedEntries, key2 = groupEnabled) {
                    if (groupEnabled) {
                        pagedEntries.groupBy { it.tag.ifBlank { "Logcat" } }.entries.toList()
                    } else {
                        emptyList()
                    }
                }
                val currentListSize = if (groupEnabled) groupedEntries.size else pagedEntries.size
                val shouldLoadMore by remember(
                    listState,
                    currentListSize,
                    pagedEntries.size,
                    filtered.size,
                ) {
                    derivedStateOf {
                        val lastVisible =
                            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        pagedEntries.size < filtered.size && currentListSize > 0 && lastVisible >= currentListSize - 3
                    }
                }
                LaunchedEffect(key1 = shouldLoadMore) {
                    if (shouldLoadMore) {
                        visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(all = 24.dp),
                    ) {
                        val emptySubtitle = if (packageName.isNotBlank()) {
                            stringResource(
                                id = R.string.apptrace_studio_logcat_empty_pkg,
                                packageName
                            )
                        } else {
                            stringResource(id = R.string.apptrace_studio_logcat_empty_default)
                        }
                        CommonEmptyState(
                            icon = Icons.Rounded.Terminal,
                            title = stringResource(id = R.string.apptrace_studio_logcat_empty_title),
                            subtitle = emptySubtitle,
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
                                key = { index, pair -> "${pair.key}_${pair.value.firstOrNull()?.raw?.hashCode() ?: index}" },
                            ) { _, (tag, groupList) ->
                                if (groupList.size > 1) {
                                    val isExpanded = expandedGroups[tag] ?: false
                                    LogcatGroupCard(
                                        tag = tag,
                                        entries = groupList,
                                        isExpanded = isExpanded,
                                        expandedEntryId = expandedId,
                                        palette = palette,
                                        onToggleGroupExpanded = {
                                            expandedGroups[tag] = !isExpanded
                                        },
                                        onToggleEntryExpanded = { id ->
                                            expandedId = if (expandedId == id) null else id
                                        },
                                        onCopy = { entry ->
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = "Logcat",
                                                    text = entry.raw
                                                )
                                            )
                                        },
                                    )
                                } else {
                                    val entry = groupList.firstOrNull() ?: return@itemsIndexed
                                    LogcatRow(
                                        entry = entry,
                                        expanded = expandedId == entry.id,
                                        palette = palette,
                                        onToggleExpand = {
                                            expandedId =
                                                if (expandedId == entry.id) null else entry.id
                                        },
                                        onCopy = {
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = "Logcat",
                                                    text = entry.raw,
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                        } else {
                            items(
                                items = pagedEntries,
                                key = { it.id },
                            ) { entry ->
                                LogcatRow(
                                    entry = entry,
                                    expanded = expandedId == entry.id,
                                    palette = palette,
                                    onToggleExpand = {
                                        expandedId = if (expandedId == entry.id) null else entry.id
                                    },
                                    onCopy = {
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = "Logcat",
                                                text = entry.raw
                                            )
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
}

private val previewLogcatEntries = listOf(
    LogcatEntry(
        1L,
        "19:14:22.104",
        "E",
        "OkHttp",
        "HTTP 406 Not Acceptable /oauth2/token",
        "12-23 19:14:22.104 E/OkHttp(1234): HTTP 406"
    ),
    LogcatEntry(
        2L,
        "19:14:21.840",
        "W",
        "AppTrace",
        "Slow request detected: 1,420 ms",
        "12-23 19:14:21.840 W/AppTrace(1234): Slow request"
    ),
    LogcatEntry(
        3L,
        "19:14:21.512",
        "I",
        "MainActivity",
        "App Trace initialized successfully",
        "12-23 19:14:21.512 I/MainActivity(1234): App Trace initialized"
    ),
)

@Preview(name = "LogcatContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LogcatContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LogcatContent(
            entries = previewLogcatEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}

@Preview(name = "LogcatContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LogcatContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LogcatContent(
            entries = previewLogcatEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
