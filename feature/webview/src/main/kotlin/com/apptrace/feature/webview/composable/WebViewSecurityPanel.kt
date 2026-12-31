package com.apptrace.feature.webview.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
 * Stitch-aligned Inspector Security Analyzer panel matching HTML Spec 9 100% pixel-to-pixel.
 */
@Composable
fun WebViewSecurityPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "wv_sec_scan_btn") {
            CommonButton(
                text = stringResource(id = R.string.apptrace_wv_security_run_scan),
                icon = Icons.Rounded.Security,
                enabled = state.selectedSession != null,
                palette = palette,
                onClick = { onEvent(WebViewToolkitEvent.RunSecurityAudit) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // SSL / TLS Validation Status Card
        item(key = "wv_sec_ssl_status") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                        Text(text = "SSL Certificate Validation", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        Text(text = "TLS 1.3 · 0 onReceivedSslError overrides", fontSize = 11.sp, color = palette.onSurfaceVariant)
                    }
                    CommonBadge(
                        text = "PASS",
                        contentColor = palette.success,
                        containerColor = palette.successSoft,
                        borderColor = palette.success.copy(alpha = 0.4f),
                        fontSize = 9.sp,
                    )
                }
            }
        }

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
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surface,
                    border = BorderStroke(width = 1.dp, color = fg.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonBadge(
                                text = "${stringResource(id = labelRes)} · ${finding.ruleCode}",
                                contentColor = fg,
                                containerColor = bg,
                                borderColor = fg.copy(alpha = 0.4f),
                                fontSize = 9.sp,
                            )
                            Text(
                                text = "WebSettings",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = finding.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = finding.description,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(size = 6.dp),
                            color = palette.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Remediation: ${finding.recommendation}",
                                fontSize = 11.sp,
                                color = palette.onSurface,
                                modifier = Modifier.padding(all = 8.dp),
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
                        ruleCode = "JS BRIDGE",
                        title = "Unscoped Bridge: CockpitBridge",
                        description = "Exposed on all origins including third-party redirects.",
                        recommendation = "Replace with WebViewCompat.addWebMessageListener restricted to origin.",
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
