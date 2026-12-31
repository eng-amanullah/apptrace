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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewConsoleEntry
import com.apptrace.feature.webview.model.WebViewConsoleLevel

/**
 * Inspector Console panel with JS expression evaluator and filtered log stream.
 */
@Composable
fun WebViewConsolePanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sessionId = state.selectedSession?.id
    val entries = if (sessionId != null) {
        state.consoleEntries.filter { it.sessionId == sessionId }
    } else {
        state.consoleEntries
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            CommonTextField(
                value = state.jsInput,
                onValueChange = { onEvent(WebViewToolkitEvent.UpdateJsInput(it)) },
                placeholder = stringResource(id = R.string.apptrace_wv_console_placeholder),
                palette = palette,
                modifier = Modifier.weight(weight = 1f),
            )
            CommonButton(
                text = stringResource(id = R.string.apptrace_wv_eval_js),
                icon = Icons.Rounded.PlayArrow,
                enabled = sessionId != null && state.jsInput.isNotBlank(),
                palette = palette,
                onClick = { onEvent(WebViewToolkitEvent.RunJsExpression) },
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (entries.isEmpty()) {
                item(key = "wv_console_empty") {
                    CommonEmptyState(
                        icon = Icons.Rounded.Code,
                        title = stringResource(id = R.string.apptrace_wv_insp_console),
                        subtitle = stringResource(id = R.string.apptrace_wv_empty_console),
                        palette = palette,
                    )
                }
            } else {
                itemsIndexed(
                    items = entries,
                    key = { index, item -> "${item.id}_$index" },
                ) { _, entry ->
                    val (fg, bg) = when (entry.level) {
                        WebViewConsoleLevel.ERROR -> palette.error to palette.errorSoft
                        WebViewConsoleLevel.WARN -> palette.warning to palette.warningSoft
                        WebViewConsoleLevel.RESULT -> palette.success to palette.successSoft
                        WebViewConsoleLevel.INFO, WebViewConsoleLevel.DEBUG -> palette.info to palette.infoSoft
                        WebViewConsoleLevel.LOG -> palette.onSurfaceVariant to palette.surfaceContainer
                    }
                    CommonCard(palette = palette) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.padding(all = 10.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CommonBadge(
                                    text = entry.level.name,
                                    contentColor = fg,
                                    containerColor = bg,
                                    borderColor = fg.copy(alpha = 0.35f),
                                    fontSize = 9.sp,
                                )
                                if (entry.sourceId.isNotBlank()) {
                                    Text(
                                        text = "${entry.sourceId}:${entry.lineNumber}",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = entry.message,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewConsolePanel — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewConsolePanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewConsolePanel(
            state = WebViewToolkitState(
                consoleEntries = listOf(
                    WebViewConsoleEntry("c1", "wv_1", WebViewConsoleLevel.ERROR, "TypeError: Cannot read 'id'", "app.js", 42),
                    WebViewConsoleEntry("c2", "wv_1", WebViewConsoleLevel.RESULT, "\"AppTrace Demo\"", "console-eval", 0),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewConsolePanel — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewConsolePanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewConsolePanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
