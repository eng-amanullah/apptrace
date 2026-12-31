package com.apptrace.feature.webview.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewConsoleEntry
import com.apptrace.feature.webview.model.WebViewConsoleLevel
import java.util.Locale

/**
 * Stitch-aligned Inspector Console panel with log level filter chips and JS expression evaluator.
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

    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }

    val filterOptions = listOf("ALL", "ERRORS", "WARNINGS", "LOG")

    val filteredEntries = remember(entries, selectedFilter) {
        when (selectedFilter) {
            "ERRORS" -> entries.filter { it.level == WebViewConsoleLevel.ERROR }
            "WARNINGS" -> entries.filter { it.level == WebViewConsoleLevel.WARN }
            "LOG" -> entries.filter { it.level == WebViewConsoleLevel.LOG || it.level == WebViewConsoleLevel.INFO || it.level == WebViewConsoleLevel.DEBUG }
            else -> entries
        }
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

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            itemsIndexed(
                items = filterOptions,
                key = { index, item -> "cons_chip_${item}_$index" },
            ) { _, option ->
                val isSelected = selectedFilter == option
                val count = when (option) {
                    "ERRORS" -> entries.count { it.level == WebViewConsoleLevel.ERROR }
                    "WARNINGS" -> entries.count { it.level == WebViewConsoleLevel.WARN }
                    "LOG" -> entries.count { it.level == WebViewConsoleLevel.LOG || it.level == WebViewConsoleLevel.INFO || it.level == WebViewConsoleLevel.DEBUG }
                    else -> entries.size
                }

                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = if (isSelected) palette.primary else palette.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) palette.primary else palette.outlineVariant,
                    ),
                    modifier = Modifier.clickable { selectedFilter = option },
                ) {
                    Text(
                        text = if (option == "ALL") "All ($count)" else "${option.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) }} ($count)",
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) palette.onPrimary else palette.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (filteredEntries.isEmpty()) {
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
                    items = filteredEntries,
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
                    WebViewConsoleEntry("c2", "wv_1", WebViewConsoleLevel.RESULT, "\"App Trace Demo\"", "console-eval", 0),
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
