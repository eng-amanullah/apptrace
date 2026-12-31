package com.apptrace.feature.db.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonCardListShimmer
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSummaryBar
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.feature.db.contract.DatabaseEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.DbTableDetailRoute
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Pure stateless UI for the Storage tab matching the AppTrace Minimal design:
 * 2-tab underline strip (`LOCAL DB (ROOM)` | `PREFERENCES`), summary header bar, flat hairline rows.
 */
@Composable
fun DatabaseContent(
    localDbTables: List<DbTable>,
    preferenceTables: List<DbTable>,
    initialTabIndex: Int = 0,
    dbSearch: String,
    isLoading: Boolean = false,
    palette: AppTracePalette,
    onRefreshDb: () -> Unit,
    onTabChanged: (index: Int) -> Unit = {},
    onEvent: (event: DatabaseEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val categoryPagerState = rememberPagerState(
        initialPage = initialTabIndex.coerceIn(minimumValue = 0, maximumValue = 1),
        pageCount = { 2 },
    )
    LaunchedEffect(key1 = categoryPagerState.currentPage) {
        onTabChanged(categoryPagerState.currentPage)
    }
    val tabs = listOf(
        stringResource(id = R.string.apptrace_storage_tab_local).uppercase(locale = Locale.US),
        stringResource(id = R.string.apptrace_storage_tab_preferences).uppercase(locale = Locale.US),
    )

    val listStates = listOf(rememberLazyListState(), rememberLazyListState())
    CommonScaffold(
        title = stringResource(id = R.string.apptrace_tab_db),
        palette = palette,
        showTopBar = false,
        showScrollbar = false,
        showScrollJumpControls = true,
        listState = listStates[categoryPagerState.currentPage.coerceIn(0, 1)],
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            CommonTabBar(
                tabs = tabs.map { label -> CommonTabItem(label = label) },
                selectedIndex = categoryPagerState.currentPage,
                palette = palette,
                onTabSelected = { index ->
                    scope.launch { categoryPagerState.scrollToPage(page = index) }
                },
            )

            HorizontalPager(
                state = categoryPagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { pageIndex ->
                val isPrefs = pageIndex == 1
                val tables = if (isPrefs) preferenceTables else localDbTables
                val visibleTables = remember(tables, dbSearch) {
                    val query = dbSearch.trim()
                    if (query.isEmpty()) {
                        tables
                    } else {
                        tables.filter { table ->
                            table.name.containsIgnoreCase(query) ||
                                table.effectiveColumns.any { it.containsIgnoreCase(query) } ||
                                table.rows.any { row ->
                                    row.any { (key, value) ->
                                        key.containsIgnoreCase(query) ||
                                            value?.containsIgnoreCase(query) == true
                                    }
                                }
                        }
                    }
                }

                if (tables.isEmpty() && isLoading) {
                    CommonCardListShimmer(palette = palette)
                } else if (visibleTables.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.surface),
                    ) {
                        CommonEmptyState(
                            icon = Icons.Rounded.Storage,
                            title = if (dbSearch.isNotBlank()) {
                                stringResource(id = R.string.apptrace_no_matching_actions)
                            } else if (isPrefs) {
                                stringResource(id = R.string.apptrace_db_no_preferences)
                            } else {
                                stringResource(id = R.string.apptrace_no_db_tables)
                            },
                            subtitle = if (dbSearch.isNotBlank()) {
                                stringResource(id = R.string.apptrace_db_empty_search_subtitle)
                            } else if (isPrefs) {
                                stringResource(id = R.string.apptrace_db_no_preferences_subtitle)
                            } else {
                                stringResource(id = R.string.apptrace_db_no_tables_subtitle)
                            },
                            palette = palette,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(onClick = onRefreshDb) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(size = 16.dp),
                            )
                            Text(text = stringResource(id = R.string.apptrace_refresh))
                        }
                    }
                } else {
                    val totalRows = visibleTables.sumOf { it.effectiveRowCount }
                    val listState = listStates[pageIndex]
                    var visibleCount by remember(key1 = pageIndex, key2 = visibleTables.size) {
                        mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
                    }
                    val pagedTables = remember(key1 = visibleTables, key2 = visibleCount) {
                        visibleTables.take(n = visibleCount)
                    }
                    val shouldLoadMore by remember(
                        key1 = listState,
                        key2 = pagedTables.size,
                        key3 = visibleTables.size,
                    ) {
                        derivedStateOf {
                            val lastVisible =
                                listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                            pagedTables.size < visibleTables.size && lastVisible >= pagedTables.size - 3
                        }
                    }
                    LaunchedEffect(key1 = shouldLoadMore) {
                        if (shouldLoadMore) {
                            visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.surface),
                    ) {
                        CommonSummaryBar(
                            modifier = Modifier
                                .fillMaxWidth(),
                            title = stringResource(
                                id = if (isPrefs) {
                                    R.string.apptrace_storage_prefs_summary_title
                                } else {
                                    R.string.apptrace_storage_local_summary_title
                                },
                            ),
                            subtitle = stringResource(
                                id = if (isPrefs) {
                                    R.string.apptrace_storage_summary_stores
                                } else {
                                    R.string.apptrace_storage_summary_tables
                                },
                                visibleTables.size,
                                totalRows,
                            ),
                            titleColor = palette.onSurface,
                            useMonospaceTitle = true,
                            verticalPadding = 12.dp,
                            palette = palette,
                            trailing = {
                                Text(
                                    text = stringResource(
                                        id = if (isPrefs) {
                                            R.string.apptrace_storage_badge_prefs
                                        } else {
                                            R.string.apptrace_storage_badge_sqlite
                                        },
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                )
                            },
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = palette.outlineVariant.copy(alpha = 0.6f),
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(weight = 1f),
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(all = 0.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(color = palette.surface)
                                    .verticalLazyScrollbar(
                                        state = listState,
                                        color = palette.primary,
                                        alignEnd = true,
                                    ),
                            ) {
                                itemsIndexed(
                                    items = pagedTables,
                                    key = { index, table -> "${pageIndex}_${table.name}_$index" },
                                ) { index, table ->
                                    val rowCount = table.effectiveRowCount
                                    val hasRows = rowCount > 0
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = hasRows) {
                                                onEvent(
                                                    DatabaseEvent.SelectTable(
                                                        isPreferenceTab = isPrefs,
                                                        index = index,
                                                    ),
                                                )
                                                onIntent(
                                                    InspectorIntent.PushRoute(
                                                        route = DbTableDetailRoute(
                                                            table = table,
                                                            isPreference = isPrefs,
                                                        ),
                                                    ),
                                                )
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                                            modifier = Modifier
                                                .weight(weight = 1f)
                                                .padding(end = 12.dp),
                                        ) {
                                            Text(
                                                modifier = Modifier
                                                    .fillMaxWidth(),
                                                text = table.name,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (hasRows) {
                                                    palette.onSurface
                                                } else {
                                                    palette.onSurfaceVariant.copy(alpha = 0.5f)
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = table.effectiveColumns.joinToString(separator = ", "),
                                                fontSize = 12.sp,
                                                color = palette.onSurfaceVariant,
                                                style = LocalTextStyle.current.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                            modifier = Modifier.padding(start = 4.dp),
                                        ) {
                                            Text(
                                                text = pluralStringResource(
                                                    id = R.plurals.apptrace_db_row_count,
                                                    count = rowCount,
                                                    rowCount,
                                                ),
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (hasRows) {
                                                    palette.primary
                                                } else {
                                                    palette.onSurfaceVariant.copy(alpha = 0.5f)
                                                },
                                                style = LocalTextStyle.current.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                            )

                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = if (hasRows) {
                                                    palette.primary
                                                } else {
                                                    palette.onSurfaceVariant.copy(alpha = 0.5f)
                                                },
                                                modifier = Modifier
                                                    .padding(start = 6.dp)
                                                    .size(size = 16.dp),
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = palette.outlineVariant.copy(alpha = 0.6f),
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

private val previewLocalTables = listOf(
    DbTable(
        name = "user_sessions",
        type = DbStoreType.ROOM,
        columns = listOf("userId", "tokenExpiry", "partnerType", "isMigrated"),
        rows = listOf(
            mapOf(
                "userId" to "BD20008376",
                "tokenExpiry" to "1798017600",
                "partnerType" to "RET",
                "isMigrated" to "1",
            ),
        ),
        updatedAtMillis = 0L,
    ),
    DbTable(
        name = "product_offerings",
        type = DbStoreType.ROOM,
        columns = listOf("offeringId", "category", "billingAccount", "cachedAt"),
        rows = listOf(
            mapOf(
                "offeringId" to "OFF-101",
                "category" to "data",
                "billingAccount" to "PREPAID",
                "cachedAt" to "1798014105",
            ),
        ),
        updatedAtMillis = 0L,
    ),
    DbTable(
        name = "feature_flags",
        type = DbStoreType.ROOM,
        columns = listOf("flagKey", "enabled", "environment"),
        rows = listOf(
            mapOf(
                "flagKey" to "mock_v2",
                "enabled" to "true",
                "environment" to "stage",
            ),
        ),
        updatedAtMillis = 0L,
    ),
)

private val previewPrefTables = listOf(
    DbTable(
        name = "cockpit_prefs.xml",
        type = DbStoreType.SHARED_PREFS,
        columns = listOf("key", "value"),
        rows = listOf(mapOf("key" to "environment", "value" to "stage")),
        updatedAtMillis = 0L,
    ),
)

@Preview(name = "StorageContent — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DatabaseContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DatabaseContent(
            localDbTables = previewLocalTables,
            preferenceTables = previewPrefTables,
            dbSearch = "",
            palette = LocalAppTracePalette.current,
            onRefreshDb = {},
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "StorageContent — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DatabaseContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DatabaseContent(
            localDbTables = previewLocalTables,
            preferenceTables = previewPrefTables,
            dbSearch = "",
            palette = LocalAppTracePalette.current,
            onRefreshDb = {},
            onEvent = {},
            onIntent = {},
        )
    }
}
