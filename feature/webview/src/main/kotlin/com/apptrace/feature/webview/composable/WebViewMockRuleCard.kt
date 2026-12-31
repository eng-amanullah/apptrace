package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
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
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.webview.model.WebViewMockRuleMeta

/**
 * Displays a shared AppTrace [MockRule] with WebView hit counts, priority, and controls.
 */
@Composable
fun WebViewMockRuleCard(
    rule: MockRule,
    meta: WebViewMockRuleMeta?,
    palette: AppTracePalette,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val methodColor = palette.methodColor(rule.method)
    CommonCard(palette = palette, modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonBadge(
                    text = rule.method,
                    contentColor = methodColor,
                    containerColor = methodColor.copy(alpha = 0.12f),
                    borderColor = methodColor.copy(alpha = 0.35f),
                    fontSize = 10.sp,
                )
                CommonBadge(
                    text = if (meta?.simulateOffline == true) "OFFLINE" else rule.statusCode.toString(),
                    contentColor = if (rule.statusCode in 200..299 && meta?.simulateOffline != true) palette.success else palette.warning,
                    containerColor = palette.surfaceContainer,
                    borderColor = palette.outlineVariant,
                    fontSize = 10.sp,
                )
                Text(
                    text = rule.pathPattern,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f),
                )
                Switch(checked = rule.enabled, onCheckedChange = { onToggle() })
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_wv_mock_hits_count, meta?.hitCount ?: 0) +
                        " · P${meta?.priority ?: 100} · ${rule.delayMs}ms",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(id = R.string.apptrace_studio_delete),
                        tint = palette.error,
                    )
                }
            }
        }
    }
}

@Preview(name = "WebViewMockRuleCard — Light", showBackground = true, widthDp = 360)
@Composable
private fun WebViewMockRuleCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewMockRuleCard(
            rule = MockRule(id = "r1", method = "GET", pathPattern = "/api/v1/profile"),
            meta = WebViewMockRuleMeta(ruleId = "r1", hitCount = 4, priority = 10),
            palette = LocalAppTracePalette.current,
            onToggle = {},
            onDelete = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "WebViewMockRuleCard — Dark", showBackground = true, widthDp = 360)
@Composable
private fun WebViewMockRuleCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewMockRuleCard(
            rule = MockRule(id = "r2", method = "POST", pathPattern = "/api/v1/pay", statusCode = 503, enabled = false),
            meta = WebViewMockRuleMeta(ruleId = "r2", simulateOffline = true),
            palette = LocalAppTracePalette.current,
            onToggle = {},
            onDelete = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
