package com.apptrace.feature.db.tabledetail.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * BottomSheet for adding a new key/value entry to the Preferences view.
 */
@Composable
internal fun PreferenceAddKeyBottomSheet(
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onAdd: (key: String, value: String) -> Unit,
) {
    var keyText by remember { mutableStateOf(value = "") }
    var valueText by remember { mutableStateOf(value = "") }
    val canSave = keyText.isNotBlank()

    CommonBottomSheet(
        title = stringResource(id = R.string.apptrace_storage_add_key_title),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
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
            CommonButton(
                text = stringResource(id = R.string.apptrace_storage_pref_save),
                enabled = canSave,
                palette = palette,
                onClick = {
                    onAdd(keyText.trim(), valueText)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "PreferenceAddKeyBottomSheet — Light", showBackground = true)
@Composable
private fun PreferenceAddKeyBottomSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PreferenceAddKeyBottomSheet(
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onAdd = { _, _ -> },
        )
    }
}

@Preview(name = "PreferenceAddKeyBottomSheet — Dark", showBackground = true)
@Composable
private fun PreferenceAddKeyBottomSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PreferenceAddKeyBottomSheet(
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onAdd = { _, _ -> },
        )
    }
}
