package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewPerformanceMetrics
import java.util.Locale

/**
 * Inspector Performance Monitor displaying Navigation Timing metrics and JVM heap usage.
 */
@Composable
fun WebViewPerformancePanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = state.performanceMetrics
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(state = rememberScrollState())
            .padding(all = 12.dp),
    ) {
        CommonButton(
            text = stringResource(id = R.string.apptrace_wv_perf_refresh),
            icon = Icons.Rounded.Refresh,
            enabled = state.selectedSession != null,
            palette = palette,
            onClick = { onEvent(WebViewToolkitEvent.SamplePerformance) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (metrics == null) {
            CommonEmptyState(
                icon = Icons.Rounded.Speed,
                title = stringResource(id = R.string.apptrace_wv_insp_perf),
                subtitle = stringResource(id = R.string.apptrace_wv_empty_perf),
                palette = palette,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                WebViewMetricCard(
                    label = "Page Load",
                    value = metrics.pageLoadMs?.let { "${it}ms" } ?: "—",
                    icon = Icons.Rounded.Speed,
                    tint = palette.primary,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
                WebViewMetricCard(
                    label = "TTFB",
                    value = metrics.ttfbMs?.let { "${it}ms" } ?: "—",
                    icon = Icons.Rounded.Speed,
                    tint = palette.info,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
            }
            CommonCard(title = "Details", palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = "DOMContentLoaded: ${metrics.domContentLoadedMs?.let { "${it}ms" } ?: "—"}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "Resources: ${metrics.resourceCount ?: "—"} · Console Errors: ${metrics.errorCount}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurface,
                    )
                    Text(
                        text = String.format(Locale.US, "JVM Heap: %.1f / %.1f MB", metrics.jvmUsedMb, metrics.jvmMaxMb),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "WebViewPerformancePanel — Light", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun WebViewPerformancePanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewPerformancePanel(
            state = WebViewToolkitState(
                performanceMetrics = WebViewPerformanceMetrics(
                    sessionId = "wv_1",
                    pageLoadMs = 640,
                    ttfbMs = 120,
                    domContentLoadedMs = 390,
                    resourceCount = 14,
                    jvmUsedMb = 48.2,
                    jvmMaxMb = 256.0,
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewPerformancePanel — Dark", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun WebViewPerformancePanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewPerformancePanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
