package com.apptrace.feature.db.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
 * Dialog for adding a new key/value entry to the expanded Preferences view snapshot.
 */
@Composable
internal fun PreferenceAddKeyDialog(
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onAdd: (key: String, value: String) -> Unit,
) {
    var keyText by remember { mutableStateOf(value = "") }
    var valueText by remember { mutableStateOf(value = "") }
    val canSave = keyText.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = stringResource(id = R.string.apptrace_storage_add_key_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonTextField(
                    value = keyText,
                    onValueChange = { keyText = it },
                    label = stringResource(id = R.string.apptrace_storage_key_label),
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
                CommonTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = stringResource(id = R.string.apptrace_storage_value_label),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 5,
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                enabled = canSave,
                onClick = { onAdd(keyText.trim(), valueText) },
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_storage_pref_save),
                    fontWeight = FontWeight.SemiBold,
                    color = if (canSave) palette.primary else palette.onSurfaceVariant.copy(alpha = 0.4f),
                )
            }
        },
    )
}

@Preview(name = "PreferenceAddKeyDialog — Light", showBackground = true)
@Composable
private fun PreferenceAddKeyDialogLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PreferenceAddKeyDialog(
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onAdd = { _, _ -> },
        )
    }
}

@Preview(name = "PreferenceAddKeyDialog — Dark", showBackground = true)
@Composable
private fun PreferenceAddKeyDialogDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PreferenceAddKeyDialog(
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onAdd = { _, _ -> },
        )
    }
}
