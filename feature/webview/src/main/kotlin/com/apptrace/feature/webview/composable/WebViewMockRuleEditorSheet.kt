package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonDropdownField
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent

/**
 * Bottom sheet editor creating a unified AppTrace mock rule for WebView & OkHttp.
 */
@Composable
fun WebViewMockRuleEditorSheet(
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    var method by remember { mutableStateOf(value = AppTraceConstants.HTTP_METHOD_GET) }
    var pathPattern by remember { mutableStateOf(value = "/api/v1/") }
    var statusText by remember { mutableStateOf(value = AppTraceConstants.DEFAULT_MOCK_STATUS_TEXT) }
    var delayText by remember { mutableStateOf(value = AppTraceConstants.DEFAULT_MOCK_DELAY_TEXT) }
    var priorityText by remember { mutableStateOf(value = "100") }
    var bodyText by remember { mutableStateOf(value = """{"ok":true,"mocked":true}""") }
    var simulateOffline by remember { mutableStateOf(value = false) }

    CommonBottomSheet(
        title = stringResource(id = R.string.apptrace_wv_mock_add_rule),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            CommonDropdownField(
                label = "HTTP Method",
                selectedValue = method,
                options = AppTraceConstants.MOCK_HTTP_METHODS,
                onOptionSelected = { method = it },
                palette = palette,
            )
            CommonTextField(
                value = pathPattern,
                onValueChange = { pathPattern = it },
                label = "URL / Path Contains",
                placeholder = stringResource(id = R.string.apptrace_wv_mock_path_hint),
                palette = palette,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                CommonTextField(
                    value = statusText,
                    onValueChange = { statusText = it.filter(Char::isDigit) },
                    label = stringResource(id = R.string.apptrace_wv_mock_status_label),
                    keyboardType = KeyboardType.Number,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonTextField(
                    value = delayText,
                    onValueChange = { delayText = it.filter(Char::isDigit) },
                    label = stringResource(id = R.string.apptrace_wv_mock_delay_label),
                    keyboardType = KeyboardType.Number,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonTextField(
                    value = priorityText,
                    onValueChange = { priorityText = it.filter(Char::isDigit) },
                    label = stringResource(id = R.string.apptrace_wv_mock_priority_label),
                    keyboardType = KeyboardType.Number,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_wv_mock_simulate_offline),
                    fontSize = 12.sp,
                    color = palette.onSurface,
                )
                Switch(checked = simulateOffline, onCheckedChange = { simulateOffline = it })
            }
            CommonTextField(
                value = bodyText,
                onValueChange = { bodyText = it },
                label = stringResource(id = R.string.apptrace_wv_mock_body_label),
                singleLine = false,
                minLines = 3,
                maxLines = 5,
                palette = palette,
            )
            CommonButton(
                text = stringResource(id = R.string.apptrace_wv_mock_save),
                enabled = pathPattern.isNotBlank(),
                palette = palette,
                onClick = {
                    onEvent(
                        WebViewToolkitEvent.SaveMockRule(
                            method = method,
                            pathPattern = pathPattern,
                            statusCode = statusText.toIntOrNull() ?: AppTraceConstants.DEFAULT_MOCK_STATUS_CODE,
                            delayMs = delayText.toLongOrNull() ?: 0L,
                            priority = priorityText.toIntOrNull() ?: 100,
                            responseBody = bodyText,
                            simulateOffline = simulateOffline,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "WebViewMockRuleEditorSheet — Light", showBackground = true, widthDp = 390, heightDp = 580)
@Composable
private fun WebViewMockRuleEditorSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewMockRuleEditorSheet(
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "WebViewMockRuleEditorSheet — Dark", showBackground = true, widthDp = 390, heightDp = 580)
@Composable
private fun WebViewMockRuleEditorSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewMockRuleEditorSheet(
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onDismiss = {},
        )
    }
}
