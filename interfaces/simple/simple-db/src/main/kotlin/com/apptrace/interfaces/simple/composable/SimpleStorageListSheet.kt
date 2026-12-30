package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbTable
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.model.SimpleStorageCategory
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimplePreviewData

/**
 * Bottom sheet listing SharedPrefs or SQLite tables from the AppTrace Simple Tools screen.
 */
@Composable
fun SimpleStorageListSheet(
    category: SimpleStorageCategory,
    tables: List<DbTable>,
    palette: AppTracePalette,
    onSelectTable: (DbTable) -> Unit,
    onDismiss: () -> Unit,
) {
    val titleRes = when (category) {
        SimpleStorageCategory.PREFS -> R.string.apptrace_simple_tools_shared_prefs
        SimpleStorageCategory.SQLITE -> R.string.apptrace_simple_tools_sqlite
    }

    CommonBottomSheet(
        title = stringResource(id = titleRes),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (tables.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_tools_storage_empty),
                    fontSize = 14.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                tables.forEach { table ->
                    Surface(
                        shape = RoundedCornerShape(size = 14.dp),
                        color = palette.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTable(table) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Column(modifier = Modifier.weight(weight = 1f)) {
                                Text(
                                    text = table.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.apptrace_simple_items_count,
                                        table.rowCount,
                                    ),
                                    fontSize = 12.sp,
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

@Preview(name = "SimpleStorageListSheet — Light", showBackground = true, backgroundColor = 0xFFF8FAF9, widthDp = 390, heightDp = 360)
@Composable
private fun SimpleStorageListSheetLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleStorageListSheet(
            category = SimpleStorageCategory.SQLITE,
            tables = SimplePreviewData.dbTables.drop(n = 1),
            palette = LocalAppTracePalette.current,
            onSelectTable = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "SimpleStorageListSheet — Dark", showBackground = true, backgroundColor = 0xFF111414, widthDp = 390, heightDp = 360)
@Composable
private fun SimpleStorageListSheetDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleStorageListSheet(
            category = SimpleStorageCategory.PREFS,
            tables = SimplePreviewData.dbTables.take(n = 1),
            palette = LocalAppTracePalette.current,
            onSelectTable = {},
            onDismiss = {},
        )
    }
}
