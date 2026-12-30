package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbTable
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleSegmentedControl
import com.apptrace.interfaces.simple.model.SimpleStorageCategory
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleConstants
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData

/**
 * Calm Storage Browser matching Stitch AppTrace Simple "Storage Browser" with
 * SharedPrefs / SQLite segmented switcher, key-value copy rows, and table drill-down.
 */
@Composable
fun SimpleStorageBrowserScreen(
    tables: List<DbTable>,
    initialTab: Int,
    initialTable: DbTable?,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onCopyValue: (label: String, value: String) -> Unit,
    onClearTable: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    var selectedTab by rememberSaveable { mutableIntStateOf(value = initialTab) }
    var activeTableName by rememberSaveable { mutableStateOf(value = initialTable?.name) }

    val activeTable = remember(key1 = tables, key2 = activeTableName) {
        activeTableName?.let { name -> tables.firstOrNull { it.name == name } } ?: initialTable?.takeIf {
            activeTableName == it.name
        }
    }
    val prefsTables = remember(key1 = tables) {
        SimpleFormatters.tablesForCategory(tables = tables, category = SimpleStorageCategory.PREFS)
    }
    val sqliteTables = remember(key1 = tables) {
        SimpleFormatters.tablesForCategory(tables = tables, category = SimpleStorageCategory.SQLITE)
    }
    val visibleTables = if (selectedTab == SimpleConstants.STORAGE_TAB_PREFS) prefsTables else sqliteTables

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            SimpleCircularIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(id = R.string.apptrace_simple_detail_back_cd),
                palette = palette,
                onClick = {
                    if (activeTable != null && initialTable == null) {
                        activeTableName = null
                    } else {
                        onBack()
                    }
                },
            )
            Text(
                text = activeTable?.name ?: stringResource(id = R.string.apptrace_simple_storage_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            if (activeTable != null) {
                SimpleCircularIconButton(
                    icon = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(id = R.string.apptrace_simple_storage_clear_cd),
                    palette = palette,
                    onClick = { onClearTable(activeTable.name) },
                )
            } else {
                Spacer(modifier = Modifier.size(size = 40.dp))
            }
        }

        if (activeTable == null) {
            SimpleSegmentedControl(
                options = listOf(
                    SimpleConstants.STORAGE_TAB_PREFS to stringResource(id = R.string.apptrace_simple_tools_shared_prefs),
                    SimpleConstants.STORAGE_TAB_SQLITE to stringResource(id = R.string.apptrace_simple_tools_sqlite),
                ),
                selected = selectedTab,
                palette = palette,
                usePrimaryActive = false,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (activeTable != null) {
                if (activeTable.rows.isEmpty()) {
                    item(key = "storage_table_empty") {
                        CommonEmptyState(
                            icon = Icons.Rounded.Storage,
                            title = stringResource(id = R.string.apptrace_simple_storage_empty_table),
                            subtitle = activeTable.name,
                            palette = palette,
                        )
                    }
                } else {
                    items(items = activeTable.rows) { row ->
                        val keyText = row["key"] ?: row.entries.firstOrNull()?.key.orEmpty()
                        val valueText = row["value"] ?: row.entries.joinToString(separator = " · ") {
                            "${it.key}: ${it.value}"
                        }
                        Surface(
                            shape = RoundedCornerShape(size = 16.dp),
                            color = palette.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Column(modifier = Modifier.weight(weight = 1f)) {
                                    Text(
                                        text = keyText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = valueText,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(id = R.string.apptrace_simple_detail_copy_body_cd),
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(size = 18.dp)
                                        .clickable { onCopyValue(keyText, valueText) },
                                )
                            }
                        }
                    }
                }
            } else if (visibleTables.isEmpty()) {
                item(key = "storage_empty") {
                    CommonEmptyState(
                        icon = Icons.Rounded.Storage,
                        title = stringResource(id = R.string.apptrace_simple_tools_storage_empty),
                        subtitle = stringResource(id = R.string.apptrace_simple_storage_empty_table),
                        palette = palette,
                    )
                }
            } else {
                items(
                    items = visibleTables,
                    key = { it.name },
                ) { table ->
                    Surface(
                        onClick = { activeTableName = table.name },
                        shape = RoundedCornerShape(size = 18.dp),
                        color = palette.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Column(modifier = Modifier.weight(weight = 1f)) {
                                Text(
                                    text = table.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.apptrace_simple_storage_rows_count,
                                        table.rowCount,
                                    ),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(size = 20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "SimpleStorageBrowserScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleStorageBrowserScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleStorageBrowserScreen(
            tables = SimplePreviewData.dbTables,
            initialTab = SimpleConstants.STORAGE_TAB_SQLITE,
            initialTable = null,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onCopyValue = { _, _ -> },
            onClearTable = {},
        )
    }
}

@Preview(name = "SimpleStorageBrowserScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleStorageBrowserScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleStorageBrowserScreen(
            tables = SimplePreviewData.dbTables,
            initialTab = SimpleConstants.STORAGE_TAB_PREFS,
            initialTable = SimplePreviewData.dbTables.first(),
            palette = LocalAppTracePalette.current,
            onBack = {},
            onCopyValue = { _, _ -> },
            onClearTable = {},
        )
    }
}
