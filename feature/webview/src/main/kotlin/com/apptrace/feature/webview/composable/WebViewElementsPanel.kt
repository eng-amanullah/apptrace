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
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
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
import com.apptrace.feature.webview.model.WebViewDomNode

/**
 * Inspector Elements panel displaying an indented DOM outline captured via JS snapshot.
 */
@Composable
fun WebViewElementsPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        CommonButton(
            text = stringResource(id = R.string.apptrace_wv_elements_refresh),
            icon = Icons.Rounded.Refresh,
            enabled = state.selectedSession != null,
            palette = palette,
            onClick = { onEvent(WebViewToolkitEvent.RefreshDomSnapshot) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (state.domNodes.isEmpty()) {
                item(key = "wv_dom_empty") {
                    CommonEmptyState(
                        icon = Icons.Rounded.AccountTree,
                        title = stringResource(id = R.string.apptrace_wv_insp_elements),
                        subtitle = stringResource(id = R.string.apptrace_wv_empty_elements),
                        palette = palette,
                    )
                }
            } else {
                itemsIndexed(
                    items = state.domNodes,
                    key = { index, node -> "${node.id}_$index" },
                ) { _, node ->
                    val indentDp = (node.depth.coerceIn(0, 8) * 10).dp
                    val descriptor = buildString {
                        append('<').append(node.tag)
                        if (node.domId.isNotBlank()) append(" id=\"").append(node.domId).append('"')
                        if (node.className.isNotBlank()) append(" class=\"").append(node.className.take(32)).append('"')
                        append('>')
                        if (node.textPreview.isNotBlank()) append(' ').append(node.textPreview)
                    }
                    CommonCard(palette = palette) {
                        Text(
                            text = descriptor,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                start = 10.dp + indentDp,
                                end = 10.dp,
                                top = 6.dp,
                                bottom = 6.dp,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewElementsPanel — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewElementsPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewElementsPanel(
            state = WebViewToolkitState(
                domNodes = listOf(
                    WebViewDomNode("d0", "html", 0),
                    WebViewDomNode("d1", "body", 1),
                    WebViewDomNode("d2", "h1", 2, domId = "title", textPreview = "Welcome"),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewElementsPanel — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewElementsPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewElementsPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
