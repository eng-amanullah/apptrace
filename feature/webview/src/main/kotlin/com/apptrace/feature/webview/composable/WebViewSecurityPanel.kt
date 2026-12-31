package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewSecurityFinding
import com.apptrace.feature.webview.model.WebViewSecuritySeverity

/**
 * Inspector Security Analyzer panel auditing WebSettings, cleartext URLs, and JS bridges.
 */
@Composable
fun WebViewSecurityPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        CommonButton(
            text = stringResource(id = R.string.apptrace_wv_security_run_scan),
            icon = Icons.Rounded.Security,
            enabled = state.selectedSession != null,
            palette = palette,
            onClick = { onEvent(WebViewToolkitEvent.RunSecurityAudit) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (state.securityFindings.isEmpty()) {
                item(key = "wv_sec_empty") {
                    CommonEmptyState(
                        icon = Icons.Rounded.Security,
                        title = stringResource(id = R.string.apptrace_wv_insp_security),
                        subtitle = stringResource(id = R.string.apptrace_wv_empty_security),
                        palette = palette,
                    )
                }
            } else {
                itemsIndexed(
                    items = state.securityFindings,
                    key = { index, item -> "${item.id}_$index" },
                ) { _, finding ->
                    val (fg, bg, labelRes) = when (finding.severity) {
                        WebViewSecuritySeverity.HIGH -> Triple(palette.error, palette.errorSoft, R.string.apptrace_wv_badge_high)
                        WebViewSecuritySeverity.MEDIUM -> Triple(palette.warning, palette.warningSoft, R.string.apptrace_wv_badge_medium)
                        WebViewSecuritySeverity.LOW -> Triple(palette.success, palette.successSoft, R.string.apptrace_wv_badge_low)
                        WebViewSecuritySeverity.INFO -> Triple(palette.info, palette.infoSoft, R.string.apptrace_wv_badge_info)
                    }
                    CommonCard(palette = palette) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.padding(all = 12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CommonBadge(
                                    text = stringResource(id = labelRes),
                                    contentColor = fg,
                                    containerColor = bg,
                                    borderColor = fg.copy(alpha = 0.4f),
                                    fontSize = 9.sp,
                                )
                                Text(
                                    text = finding.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                    modifier = Modifier.weight(weight = 1f),
                                )
                            }
                            Text(
                                text = finding.description,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                            Text(
                                text = "Fix: ${finding.recommendation}",
                                fontSize = 11.sp,
                                color = palette.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewSecurityPanel — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewSecurityPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewSecurityPanel(
            state = WebViewToolkitState(
                securityFindings = listOf(
                    WebViewSecurityFinding(
                        id = "f1",
                        sessionId = "wv_1",
                        ruleCode = "WV_FILE_ACCESS_WITH_JS",
                        title = "File access enabled with JavaScript",
                        description = "allowFileAccess=true combined with JS exposes local files.",
                        recommendation = "Use WebViewAssetLoader instead.",
                        severity = WebViewSecuritySeverity.HIGH,
                    ),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewSecurityPanel — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewSecurityPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewSecurityPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
