package com.apptrace.feature.db.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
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
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Collapsible accordion row displaying a single Local DB record matching the
 * flat key-value grid and action bar layout.
 */
@Composable
internal fun DbRowAccordionItem(
    rowIndex: Int,
    columns: List<String>,
    row: Map<String, String?>,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onCopyJson: () -> Unit,
    onEditRow: () -> Unit = {},
    onDeleteRow: () -> Unit = {},
) {
    val primaryCol = columns.firstOrNull { col -> !col.equalsIgnoreCase("id") } ?: columns.firstOrNull()
    val primaryValue = primaryCol?.let { row[it] }.orEmpty().ifEmpty { "—" }

    if (expanded) {
        val containerColor = if (palette.isDark) {
            palette.surfaceContainerLow
        } else {
            palette.surfaceContainerLow.copy(alpha = 0.6f)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(color = containerColor)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(
                        text = "#${rowIndex + 1}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = primaryValue,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                columns.forEach { col ->
                    val rawVal = row[col]
                    val isBoolLike = rawVal != null && (
                        rawVal.equalsIgnoreCase("true") ||
                            rawVal.equalsIgnoreCase("false") ||
                            (col.startsWith("is", ignoreCase = true) && (rawVal == "1" || rawVal == "0"))
                        )
                    val isNumeric = rawVal != null && (rawVal.toLongOrNull() != null || rawVal.toDoubleOrNull() != null)
                    val isIdColumn = col.equalsIgnoreCase("id")

                    val formattedVal = when {
                        rawVal == null -> "null"
                        isBoolLike && (rawVal == "1" || rawVal.equalsIgnoreCase("true")) -> {
                            if (rawVal == "1") stringResource(id = R.string.apptrace_storage_bool_true_label) else rawVal
                        }
                        isBoolLike && (rawVal == "0" || rawVal.equalsIgnoreCase("false")) -> {
                            if (rawVal == "0") stringResource(id = R.string.apptrace_storage_bool_false_label) else rawVal
                        }
                        isNumeric -> rawVal
                        else -> "\"$rawVal\""
                    }
                    val valueColor = when {
                        rawVal == null -> palette.onSurfaceVariant
                        isBoolLike -> if (rawVal == "1" || rawVal.equalsIgnoreCase("true")) {
                            palette.success
                        } else {
                            palette.error
                        }
                        isIdColumn -> palette.onSurface
                        isNumeric -> palette.warning
                        else -> palette.primary
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = col,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .width(width = 112.dp)
                                .padding(end = 12.dp),
                        )
                        SelectionContainer(modifier = Modifier.weight(weight = 1f)) {
                            Text(
                                text = formattedVal,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = valueColor,
                                style = if (isNumeric) {
                                    LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                } else {
                                    LocalTextStyle.current
                                },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.clickable { onEditRow() },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_storage_edit_row),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.clickable { onCopyJson() },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_copy_json),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.clickable { onDeleteRow() },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = palette.error,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_action_delete),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.error,
                    )
                }
            }
        }
    } else {
        val hasData = row.values.any { !it.isNullOrBlank() }
        val summary = columns
            .filterNot { col -> col == primaryCol || col.equalsIgnoreCase("id") }
            .take(n = 3)
            .joinToString(separator = " • ") { col ->
                val value = row[col] ?: "null"
                if (col.startsWith("is", ignoreCase = true) || col.contains("expiry", ignoreCase = true)) {
                    "$col $value"
                } else {
                    value
                }
            }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = hasData) { onToggleExpand() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                modifier = Modifier
                    .weight(weight = 1f)
                    .padding(end = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    Text(
                        text = "#${rowIndex + 1}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = if (hasData) {
                            palette.onSurfaceVariant
                        } else {
                            palette.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = primaryValue,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (hasData) {
                            palette.onSurface
                        } else {
                            palette.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = if (hasData) palette.primary else palette.onSurfaceVariant.copy(alpha = 0.38f),
            )
        }
    }
}

@Preview(name = "DbRowAccordionItem — Collapsed", showBackground = true, widthDp = 390)
@Composable
private fun DbRowAccordionItemCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DbRowAccordionItem(
            rowIndex = 1,
            columns = listOf("id", "userId", "tokenExpiry", "partnerType", "isMigrated"),
            row = mapOf(
                "id" to "2",
                "userId" to "BD20004190",
                "tokenExpiry" to "1797992400",
                "partnerType" to "RET",
                "isMigrated" to "1",
            ),
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopyJson = {},
        )
    }
}

@Preview(name = "DbRowAccordionItem — Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun DbRowAccordionItemExpandedDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DbRowAccordionItem(
            rowIndex = 0,
            columns = listOf("id", "userId", "tokenExpiry", "partnerType", "isMigrated"),
            row = mapOf(
                "id" to "1",
                "userId" to "BD20008376",
                "tokenExpiry" to "1798017600",
                "partnerType" to "RET",
                "isMigrated" to "1",
            ),
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopyJson = {},
        )
    }
}
