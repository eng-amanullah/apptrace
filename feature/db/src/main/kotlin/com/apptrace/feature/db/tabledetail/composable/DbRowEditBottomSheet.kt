package com.apptrace.feature.db.tabledetail.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * BottomSheet for editing a Local DB row snapshot's column values using standard AppTrace inputs.
 */
@Composable
internal fun DbRowEditBottomSheet(
    rowIndex: Int,
    columns: List<String>,
    row: Map<String, String?>,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (updatedRow: Map<String, String?>) -> Unit,
) {
    val draft = remember(key1 = rowIndex, key2 = row) {
        mutableStateMapOf<String, String>().apply {
            columns.forEach { col -> put(col, row[col].orEmpty()) }
        }
    }

    CommonBottomSheet(
        title = stringResource(id = R.string.apptrace_storage_edit_row_title, rowIndex + 1),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(state = rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            columns.forEach { col ->
                val value = draft[col].orEmpty()
                val isMultiline = remember(rowIndex, row, col) {
                    val trimmed = row[col].orEmpty().trim()
                    trimmed.contains('\n') ||
                        trimmed.length > 80 ||
                        (trimmed.startsWith('{') && trimmed.endsWith('}')) ||
                        (trimmed.startsWith('[') && trimmed.endsWith(']'))
                }
                CommonTextField(
                    value = value,
                    onValueChange = { updated -> draft[col] = updated },
                    label = col,
                    singleLine = !isMultiline,
                    minLines = if (isMultiline) 3 else 1,
                    maxLines = if (isMultiline) 8 else 1,
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                CommonOutlinedButton(
                    text = stringResource(id = R.string.apptrace_storage_cancel),
                    palette = palette,
                    onClick = onDismiss,
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonButton(
                    text = stringResource(id = R.string.apptrace_storage_pref_save),
                    palette = palette,
                    onClick = {
                        val updated = LinkedHashMap<String, String?>(columns.size)
                        columns.forEach { col -> updated[col] = draft[col] }
                        onSave(updated)
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }
    }
}

@Preview(name = "DbRowEditBottomSheet — Light", showBackground = true)
@Composable
private fun DbRowEditBottomSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DbRowEditBottomSheet(
            rowIndex = 0,
            columns = listOf("id", "userId", "partnerType"),
            row = mapOf("id" to "1", "userId" to "BD20008376", "partnerType" to "RET"),
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "DbRowEditBottomSheet — Dark", showBackground = true)
@Composable
private fun DbRowEditBottomSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DbRowEditBottomSheet(
            rowIndex = 0,
            columns = listOf("id", "userId", "partnerType"),
            row = mapOf("id" to "1", "userId" to "BD20008376", "partnerType" to "RET"),
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}
