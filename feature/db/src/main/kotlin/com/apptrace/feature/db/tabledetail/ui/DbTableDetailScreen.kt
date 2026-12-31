package com.apptrace.feature.db.tabledetail.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.extensions.labelResId
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.DbTablePage
import com.apptrace.feature.db.tabledetail.composable.DbRowAccordionItem
import com.apptrace.feature.db.tabledetail.composable.DbRowEditBottomSheet
import com.apptrace.feature.db.tabledetail.composable.DbTablePaginationFooter
import com.apptrace.feature.db.tabledetail.composable.PreferenceAddKeyBottomSheet
import com.apptrace.feature.db.tabledetail.composable.PreferenceDetailRow
import com.apptrace.feature.db.tabledetail.model.DbTablePaginationState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.PreferenceValueDetailRoute
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

private val rowPrettyJson = Json { prettyPrint = true }

private fun rowToJson(row: Map<String, String?>): String = runCatching {
    val obj = buildJsonObject {
        row.forEach { (k, v) -> put(key = k, element = JsonPrimitive(value = v)) }
    }
    rowPrettyJson.encodeToString(serializer = JsonObject.serializer(), value = obj)
}.getOrDefault(defaultValue = row.toString())

private fun inferValueType(raw: String?): String = when {
    raw == null -> "Null"
    raw.equalsIgnoreCase("true") || raw.equalsIgnoreCase("false") -> "Boolean"
    raw.toLongOrNull() != null -> "Long"
    raw.toDoubleOrNull() != null -> "Double"
    else -> "String"
}

/**
 * Full-screen expanded detail view for a local DB table or SharedPreferences/DataStore entry,
 * supporting scroll-triggered storage pagination for both Local DB rows and Preference keys.
 */
@Composable
fun DbTableDetailScreen(
    table: DbTable,
    isPreference: Boolean,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
    onLoadMorePage: (suspend (offset: Int, limit: Int) -> DbTablePage?)? = null,
) {
    val scope = rememberCoroutineScope()
    var searchVisible by remember { mutableStateOf(value = false) }
    var searchQuery by remember { mutableStateOf(value = "") }
    LaunchedEffect(key1 = searchVisible) {
        if (!searchVisible && searchQuery.isNotEmpty()) {
            searchQuery = ""
        }
    }
    var pagination by remember(key1 = table, key2 = onLoadMorePage != null) {
        mutableStateOf(
            value = DbTablePaginationState.fromTable(
                table = table,
                storagePaginationAvailable = onLoadMorePage != null,
            ),
        )
    }
    var expandedIndex by rememberSaveable(table.name) { mutableIntStateOf(value = 0) }
    var editingTarget by remember { mutableStateOf<Pair<Int, Map<String, String?>>?>(value = null) }
    var showAddKeyDialog by remember { mutableStateOf(value = false) }

    val loadNextPage: () -> Unit = {
        if (!pagination.isLoadingNextPage) {
            if ((!pagination.shouldFetchFromStorage) || (onLoadMorePage == null)) {
                pagination = pagination.revealNextInMemory()
            } else {
                val requestOffset = pagination.nextStorageOffset
                pagination = pagination.setLoading(loading = true)
                scope.launch {
                    val page = runCatching {
                        onLoadMorePage(requestOffset, AppTraceConstants.DB_TABLE_PAGE_SIZE)
                    }.getOrNull()
                    pagination = pagination.applyStoragePage(page = page)
                }
            }
        }
    }

    val displayRows = pagination.rows
    val indexedFilteredRows = remember(key1 = displayRows, key2 = searchQuery) {
        val q = searchQuery.trim()
        val indexed = displayRows.withIndex().toList()
        if (q.isEmpty()) {
            indexed
        } else {
            indexed.filter { (_, row) ->
                row.any { (k, v) ->
                    k.containsIgnoreCase(other = q) || (v?.containsIgnoreCase(other = q) == true)
                }
            }
        }
    }
    val pageRows = remember(key1 = indexedFilteredRows, key2 = pagination.visibleCount) {
        indexedFilteredRows.take(n = pagination.visibleCount)
    }
    val hasMore = pagination.hasMore(
        filteredCount = indexedFilteredRows.size,
        shownCount = pageRows.size,
    )
    val columns = remember(key1 = table) { table.effectiveColumns }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
    val totalKnownCount = maxOf(displayRows.size, pagination.totalRowCount)
    val subtitle = if (isPreference) {
        stringResource(id = R.string.apptrace_db_table_meta_keys, table.type.name, totalKnownCount)
    } else {
        stringResource(id = R.string.apptrace_db_table_meta_rows, table.type.name, totalKnownCount)
    }

    val listState = rememberLazyListState()
    val shouldLoadMore by remember(
        key1 = listState,
        key2 = pageRows.size,
        key3 = hasMore,
    ) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            searchQuery.isBlank() &&
                hasMore &&
                !pagination.isLoadingNextPage &&
                pageRows.isNotEmpty() &&
                lastVisible >= pageRows.size - 3
        }
    }
    LaunchedEffect(key1 = shouldLoadMore, key2 = pagination.isLoadingNextPage, key3 = pagination.nextStorageOffset) {
        if (shouldLoadMore) {
            loadNextPage()
        }
    }

    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary

    editingTarget?.let { (sourceIdx, rowData) ->
        DbRowEditBottomSheet(
            rowIndex = sourceIdx,
            columns = columns,
            row = rowData,
            palette = palette,
            onDismiss = { editingTarget = null },
            onSave = { updated ->
                pagination = pagination.updateRow(index = sourceIdx, updated = updated)
                editingTarget = null
            },
        )
    }

    var pendingDeleteRowIndex by remember { mutableStateOf<Int?>(null) }

    if (showAddKeyDialog) {
        PreferenceAddKeyBottomSheet(
            palette = palette,
            onDismiss = { showAddKeyDialog = false },
            onAdd = { newKey, newValue ->
                val newRow = mapOf("key" to newKey, "value" to newValue)
                pagination = pagination.prependRow(row = newRow)
                expandedIndex = 0
                showAddKeyDialog = false
            },
        )
    }

    pendingDeleteRowIndex?.let { targetIdx ->
        val rowKey = displayRows.getOrNull(targetIdx)?.get("key") ?: "row #${targetIdx + 1}"
        DeleteConfirmBottomSheet(
            title = if (isPreference) "Delete preference '$rowKey'?" else "Delete row #${targetIdx + 1}?",
            message = "This action will permanently delete this entry.",
            palette = palette,
            onConfirm = {
                pendingDeleteRowIndex = null
                pagination = pagination.removeRow(index = targetIdx)
                if (expandedIndex == targetIdx) expandedIndex = -1
            },
            onDismissRequest = { pendingDeleteRowIndex = null },
        )
    }

    CommonScaffold(
        title = table.name,
        subtitle = subtitle,
        palette = palette,
        onBackClick = onBack,
        showScrollJumpControls = indexedFilteredRows.isNotEmpty(),
        listState = listState,
        actions = {
            IconButton(
                onClick = {
                    val next = !searchVisible
                    searchVisible = next
                    if (!next) searchQuery = ""
                },
            ) {
                Icon(
                    imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(
                        id = if (searchVisible) {
                            R.string.apptrace_studio_close_search
                        } else {
                            R.string.apptrace_studio_search
                        },
                    ),
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            if (isPreference) {
                IconButton(onClick = { showAddKeyDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(id = R.string.apptrace_storage_add_pref_cd),
                        tint = headerIconTint,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        onIntent(
                            InspectorIntent.CopyText(
                                label = table.name,
                                text = table.copy(rows = displayRows).toPrettyJson(),
                            ),
                        )
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(id = R.string.apptrace_storage_export_cd),
                        tint = headerIconTint,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            }
        },
        headerBottomContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = if (palette.isDark) palette.surface else palette.primary),
            ) {
                AnimatedVisibility(visible = searchVisible) {
                    CommonSearchField(
                        value = searchQuery,
                        onValueChange = { query -> searchQuery = query },
                        placeholder = stringResource(
                            id = if (isPreference) {
                                R.string.apptrace_db_search_keys_hint
                            } else {
                                R.string.apptrace_db_filter_rows_hint
                            },
                        ),
                        palette = palette,
                        autoFocus = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (isPreference) {
                            stringResource(id = R.string.apptrace_storage_tap_key_edit_hint)
                        } else {
                            stringResource(
                                id = R.string.apptrace_storage_sql_preview,
                                table.name,
                                AppTraceConstants.DB_TABLE_PAGE_SIZE,
                            )
                        },
                        fontFamily = if (isPreference) FontFamily.Default else FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = if (isPreference) {
                            stringResource(id = table.type.labelResId())
                        } else {
                            stringResource(id = R.string.apptrace_storage_cols_count, columns.size)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
            }
        },
    ) { innerPadding ->
        if (indexedFilteredRows.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = palette.surface)
                    .padding(paddingValues = innerPadding)
                    .padding(all = 24.dp),
            ) {
                CommonEmptyState(
                    icon = Icons.Rounded.Storage,
                    title = stringResource(
                        id = when {
                            searchQuery.isNotBlank() && isPreference -> R.string.apptrace_storage_no_matching_keys
                            searchQuery.isNotBlank() -> R.string.apptrace_storage_no_matching_rows
                            isPreference -> R.string.apptrace_storage_no_keys_stored
                            else -> R.string.apptrace_storage_no_rows_in_table
                        },
                    ),
                    subtitle = stringResource(
                        id = when {
                            searchQuery.isNotBlank() -> R.string.apptrace_db_empty_search_subtitle
                            isPreference -> R.string.apptrace_storage_empty_pref_store
                            else -> R.string.apptrace_storage_empty_table
                        },
                    ),
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            val footerTotalCount = if (searchQuery.isNotBlank()) {
                indexedFilteredRows.size
            } else {
                totalKnownCount
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = palette.surface)
                    .padding(paddingValues = innerPadding),
            ) {
                if (isPreference) {
                    itemsIndexed(
                        items = pageRows,
                        key = { index, (srcIdx, row) -> "pref_${srcIdx}_${index}_${row["key"] ?: index}" },
                    ) { index, (srcIdx, row) ->
                        val prefKey = row["key"] ?: columns.firstOrNull()?.let { row[it] } ?: "key_$srcIdx"
                        val prefValue = row["value"] ?: columns.getOrNull(index = 1)?.let { row[it] }.orEmpty()
                        val valueType = inferValueType(raw = prefValue)
                        val isExpanded = index == expandedIndex

                        PreferenceDetailRow(
                            prefKey = prefKey,
                            prefValue = prefValue,
                            valueType = valueType,
                            expanded = isExpanded,
                            palette = palette,
                            onToggleExpand = {
                                expandedIndex = if (isExpanded) -1 else index
                            },
                            onCopy = {
                                onIntent(
                                    InspectorIntent.CopyText(
                                        label = prefKey,
                                        text = prefValue,
                                    ),
                                )
                            },
                            onOpenDetails = {
                                onIntent(
                                    InspectorIntent.PushRoute(
                                        route = PreferenceValueDetailRoute(
                                            storeName = table.name,
                                            prefKey = prefKey,
                                            prefValue = prefValue,
                                            valueType = valueType,
                                        ),
                                    ),
                                )
                            },
                            onSave = { updatedValue ->
                                val existing = displayRows.getOrNull(srcIdx) ?: return@PreferenceDetailRow
                                val updated = LinkedHashMap(existing)
                                updated["value"] = updatedValue
                                pagination = pagination.updateRow(index = srcIdx, updated = updated)
                            },
                            onDelete = {
                                pendingDeleteRowIndex = srcIdx
                            },
                            onToggleBoolean = { checked ->
                                val existing = displayRows.getOrNull(srcIdx) ?: return@PreferenceDetailRow
                                val updated = LinkedHashMap(existing)
                                updated["value"] = checked.toString()
                                pagination = pagination.updateRow(index = srcIdx, updated = updated)
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = dividerColor)
                    }
                } else {
                    itemsIndexed(
                        items = pageRows,
                        key = { index, (srcIdx, _) -> "row_${srcIdx}_$index" },
                    ) { index, (srcIdx, row) ->
                        val isExpanded = index == expandedIndex
                        DbRowAccordionItem(
                            rowIndex = srcIdx,
                            columns = columns,
                            row = row,
                            expanded = isExpanded,
                            palette = palette,
                            onToggleExpand = {
                                expandedIndex = if (isExpanded) -1 else index
                            },
                            onCopyJson = {
                                onIntent(
                                    InspectorIntent.CopyText(
                                        label = "${table.name} #${srcIdx + 1}",
                                        text = rowToJson(row = row),
                                    ),
                                )
                            },
                            onCopyValue = { label, value ->
                                onIntent(
                                    InspectorIntent.CopyText(
                                        label = "${table.name} #${srcIdx + 1} · $label",
                                        text = value,
                                    ),
                                )
                            },
                            onEditRow = {
                                editingTarget = srcIdx to row
                            },
                            onDeleteRow = {
                                pendingDeleteRowIndex = srcIdx
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = dividerColor)
                    }
                }

                item(key = "pagination_footer") {
                    DbTablePaginationFooter(
                        isPreference = isPreference,
                        shownCount = pageRows.size,
                        totalCount = footerTotalCount,
                        hasMore = hasMore,
                        isLoading = pagination.isLoadingNextPage,
                        palette = palette,
                        onLoadNext = loadNextPage,
                    )
                }
            }
        }
    }
}

private val previewLocalTable = DbTable(
    name = "user_sessions",
    type = DbStoreType.ROOM,
    columns = listOf("id", "userId", "tokenExpiry", "partnerType", "isMigrated"),
    rows = listOf(
        mapOf("id" to "1", "userId" to "BD20008376", "tokenExpiry" to "1798017600", "partnerType" to "RET", "isMigrated" to "1"),
        mapOf("id" to "2", "userId" to "BD20004190", "tokenExpiry" to "1797992400", "partnerType" to "RET", "isMigrated" to "1"),
        mapOf("id" to "3", "userId" to "BD10009211", "tokenExpiry" to "1797951000", "partnerType" to "DIST", "isMigrated" to "0"),
    ),
    updatedAtMillis = 0L,
)

private val previewPrefsTable = DbTable(
    name = "cockpit_prefs.xml",
    type = DbStoreType.SHARED_PREFS,
    columns = listOf("key", "value"),
    rows = listOf(
        mapOf("key" to "cached_auth_jwt", "value" to "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJCRDIwMDA4Mzc2In0.k9vX2mP8qL4wN7rT1yZ6"),
        mapOf("key" to "user_id", "value" to "BD20008376"),
        mapOf("key" to "is_migrated", "value" to "true"),
        mapOf("key" to "last_sync_epoch", "value" to "1798014105"),
    ),
    updatedAtMillis = 0L,
)

@Preview(name = "DbTableDetail — Local DB Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DbTableDetailLocalLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DbTableDetailScreen(
            table = previewLocalTable,
            isPreference = false,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onIntent = {},
        )
    }
}

@Preview(name = "DbTableDetail — Prefs Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DbTableDetailPrefsDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DbTableDetailScreen(
            table = previewPrefsTable,
            isPreference = true,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onIntent = {},
        )
    }
}
