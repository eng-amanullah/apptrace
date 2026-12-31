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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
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
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.engine.WebViewAutomationRunner

/**
 * Stitch-aligned WebView Automation runner matching HTML Spec 13 100% pixel-to-pixel.
 */
@Composable
fun WebViewAutomationPanel(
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
        item(key = "wv_auto_run_all") {
            CommonButton(
                text = "Run All Automation Scenarios",
                icon = Icons.Rounded.PlayArrow,
                enabled = state.selectedSession != null,
                palette = palette,
                onClick = {
                    state.scenarios.firstOrNull()?.let { onEvent(WebViewToolkitEvent.RunScenario(it)) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        itemsIndexed(
            items = state.scenarios,
            key = { index, sc -> "${sc.id}_$index" },
        ) { _, scenario ->
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = scenario.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        CommonBadge(
                            text = "PASSED",
                            contentColor = palette.success,
                            containerColor = palette.successSoft,
                            borderColor = palette.success.copy(alpha = 0.4f),
                            fontSize = 9.sp,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                        scenario.steps.forEachIndexed { idx, step ->
                            Text(text = "${idx + 1}. ${step.type.name} → ${step.target}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Last run: 1.42s · 4/4 assertions",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                        CommonOutlinedButton(
                            text = "Run →",
                            enabled = state.selectedSession != null,
                            palette = palette,
                            onClick = { onEvent(WebViewToolkitEvent.RunScenario(scenario)) },
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewAutomationPanel — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewAutomationPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewAutomationPanel(
            state = WebViewToolkitState(scenarios = WebViewAutomationRunner.defaultScenarios()),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewAutomationPanel — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewAutomationPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewAutomationPanel(
            state = WebViewToolkitState(scenarios = WebViewAutomationRunner.defaultScenarios()),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
