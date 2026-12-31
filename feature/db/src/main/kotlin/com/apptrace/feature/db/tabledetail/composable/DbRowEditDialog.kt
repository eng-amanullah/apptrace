package com.apptrace.feature.db.tabledetail.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Dialog for editing a Local DB row snapshot's column values using standard AppTrace inputs.
 */
@Composable
internal fun DbRowEditDialog(
    rowIndex: Int,
    columns: List<String>,
    row: Map<String, String?>,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (updatedRow: Map<String, String?>) -> Unit,
) {
    val draft = remember(rowIndex, row) {
        mutableStateMapOf<String, String>().apply {
            columns.forEach { col -> put(col, row[col].orEmpty()) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = stringResource(id = R.string.apptrace_storage_edit_row_title, rowIndex + 1),
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(state = rememberScrollState()),
            ) {
                columns.forEach { col ->
                    CommonTextField(
                        value = draft[col].orEmpty(),
                        onValueChange = { updated -> draft[col] = updated },
                        label = col,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(id = R.string.apptrace_storage_cancel),
                    color = palette.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updated = LinkedHashMap<String, String?>(columns.size)
                    columns.forEach { col -> updated[col] = draft[col] }
                    onSave(updated)
                },
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_storage_pref_save),
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                )
            }
        },
    )
}

@Preview(name = "DbRowEditDialog — Light", showBackground = true)
@Composable
private fun DbRowEditDialogLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DbRowEditDialog(
            rowIndex = 0,
            columns = listOf("id", "userId", "partnerType"),
            row = mapOf("id" to "1", "userId" to "BD20008376", "partnerType" to "RET"),
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "DbRowEditDialog — Dark", showBackground = true)
@Composable
private fun DbRowEditDialogDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DbRowEditDialog(
            rowIndex = 0,
            columns = listOf("id", "userId", "partnerType"),
            row = mapOf("id" to "1", "userId" to "BD20008376", "partnerType" to "RET"),
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}
