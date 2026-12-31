package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Tune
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
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState

/**
 * API Mocking tab backed by AppTrace's shared [com.apptrace.domain.repository.MockRuleRepository].
 */
@Composable
fun WebViewMocksTab(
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
        item(key = "wv_mocks_header") {
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_wv_mock_shared_note),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = palette.onSurfaceVariant,
                    )
                    CommonButton(
                        text = stringResource(id = R.string.apptrace_wv_mock_add_rule),
                        icon = Icons.Rounded.Add,
                        palette = palette,
                        onClick = { onEvent(WebViewToolkitEvent.ShowMockEditor) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (state.mockRules.isEmpty()) {
            item(key = "wv_mocks_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(id = R.string.apptrace_wv_mock_empty_title),
                    subtitle = stringResource(id = R.string.apptrace_wv_mock_empty_subtitle),
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = state.mockRules,
                key = { index, rule -> "${rule.id}_$index" },
            ) { _, rule ->
                WebViewMockRuleCard(
                    rule = rule,
                    meta = state.mockRuleMeta[rule.id],
                    palette = palette,
                    onToggle = { onEvent(WebViewToolkitEvent.ToggleMockRule(rule.id)) },
                    onDelete = { onEvent(WebViewToolkitEvent.DeleteMockRule(rule.id)) },
                )
            }
        }

        if (state.mockHistory.isNotEmpty()) {
            item(key = "wv_mock_history_hdr") {
                WebViewSectionHeader(
                    title = stringResource(id = R.string.apptrace_wv_mock_history_title),
                    palette = palette,
                )
            }
            itemsIndexed(
                items = state.mockHistory.take(15),
                key = { index, item -> "${item.id}_$index" },
            ) { _, hit ->
                CommonCard(palette = palette) {
                    Text(
                        text = "${hit.method} ${hit.statusCode} · ${hit.outcome}\n${hit.url}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(all = 10.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "WebViewMocksTab — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewMocksTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewMocksTab(
            state = WebViewToolkitState(
                mockRules = listOf(MockRule(id = "r1", pathPattern = "/api/v1/user")),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewMocksTab — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewMocksTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewMocksTab(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
