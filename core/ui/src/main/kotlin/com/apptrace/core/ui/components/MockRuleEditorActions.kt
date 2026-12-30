package com.apptrace.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

@Composable
fun MockRuleEditorActions(
    existingRule: MockRule?,
    palette: AppTracePalette,
    state: MockRuleEditorFormState,
    onDismiss: () -> Unit,
    onSave: (rule: MockRule) -> Unit,
    modifier: Modifier = Modifier,
    matchingRules: List<MockRule> = emptyList(),
    onUnsave: ((List<MockRule>) -> Unit)? = null,
) {
    val showUnsave = matchingRules.isNotEmpty() && onUnsave != null
    if (showUnsave) {
        OutlinedButton(
            onClick = { onUnsave(matchingRules) },
            shape = RoundedCornerShape(size = 8.dp),
            border = BorderStroke(width = 1.dp, color = palette.error),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = palette.error,
                containerColor = palette.error.copy(alpha = 0.08f),
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(size = 16.dp),
            )
            Text(
                text = stringResource(id = R.string.apptrace_unsave_rule),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    } else {
        CommonButton(
            text = if (existingRule == null) {
                stringResource(id = R.string.apptrace_save_rule)
            } else {
                stringResource(id = R.string.apptrace_update_rule)
            },
            palette = palette,
            enabled = state.isValid,
            onClick = { onSave(state.toRule(existingRule = existingRule)) },
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@Preview(name = "MockRuleEditorActions — Light", showBackground = true, widthDp = 360)
@Composable
private fun MockRuleEditorActionsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleEditorActions(
            existingRule = null,
            palette = LocalAppTracePalette.current,
            state = rememberMockRuleEditorFormState(existingRule = null),
            onDismiss = {},
            onSave = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "MockRuleEditorActions — Update Dark", showBackground = true, widthDp = 360)
@Composable
private fun MockRuleEditorActionsDarkPreview() {
    val rule = MockRule(id = "m1", method = "GET", pathPattern = "/api/v1/items", statusCode = 200)
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleEditorActions(
            existingRule = rule,
            palette = LocalAppTracePalette.current,
            state = rememberMockRuleEditorFormState(existingRule = rule),
            onDismiss = {},
            onSave = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "MockRuleEditorActions — Unsave Light", showBackground = true, widthDp = 360)
@Composable
private fun MockRuleEditorActionsUnsaveLightPreview() {
    val rule = MockRule(id = "m1", method = "GET", pathPattern = "/api/v1/items", statusCode = 200)
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleEditorActions(
            existingRule = null,
            palette = LocalAppTracePalette.current,
            state = rememberMockRuleEditorFormState(existingRule = rule),
            onDismiss = {},
            onSave = {},
            matchingRules = listOf(rule),
            onUnsave = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "MockRuleEditorActions — Unsave Dark", showBackground = true, widthDp = 360)
@Composable
private fun MockRuleEditorActionsUnsaveDarkPreview() {
    val rule = MockRule(id = "m1", method = "GET", pathPattern = "/api/v1/items", statusCode = 200)
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleEditorActions(
            existingRule = null,
            palette = LocalAppTracePalette.current,
            state = rememberMockRuleEditorFormState(existingRule = rule),
            onDismiss = {},
            onSave = {},
            matchingRules = listOf(rule),
            onUnsave = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
