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
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.engine.WebViewAutomationRunner

/**
 * Automation scenario runner verifying URL, console errors, and mock hits with structured reports.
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
        item(key = "wv_auto_intro") {
            Text(
                text = stringResource(id = R.string.apptrace_wv_automation_empty),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
        itemsIndexed(
            items = state.scenarios,
            key = { index, sc -> "${sc.id}_$index" },
        ) { _, scenario ->
            CommonCard(title = scenario.name, palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = scenario.description,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                    CommonButton(
                        text = stringResource(id = R.string.apptrace_wv_automation_run),
                        icon = Icons.Rounded.PlayArrow,
                        enabled = state.selectedSession != null,
                        palette = palette,
                        onClick = { onEvent(WebViewToolkitEvent.RunScenario(scenario)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        val result = state.lastAutomationResult
        if (result != null) {
            item(key = "wv_auto_result") {
                val fg = if (result.passed) palette.success else palette.error
                val bg = if (result.passed) palette.successSoft else palette.errorSoft
                CommonCard(
                    title = result.scenarioName,
                    palette = palette,
                    trailing = {
                        CommonBadge(
                            text = stringResource(
                                id = if (result.passed) R.string.apptrace_wv_automation_pass else R.string.apptrace_wv_automation_fail,
                            ),
                            contentColor = fg,
                            containerColor = bg,
                            borderColor = fg.copy(alpha = 0.4f),
                            fontSize = 10.sp,
                        )
                    },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        result.stepResults.forEach { step ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (step.passed) "✓" else "✕",
                                    fontWeight = FontWeight.Bold,
                                    color = if (step.passed) palette.success else palette.error,
                                )
                                Column {
                                    Text(text = step.stepLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.onSurface)
                                    Text(text = step.detail, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                                }
                            }
                        }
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
