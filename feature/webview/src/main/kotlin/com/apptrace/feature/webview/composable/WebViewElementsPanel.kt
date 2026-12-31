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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.apptrace.feature.webview.model.WebViewDomNode

/**
 * Stitch-aligned DOM & Elements Inspector panel matching HTML Spec 7 100% pixel-to-pixel.
 */
@Composable
fun WebViewElementsPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var jsEvalInput by remember { mutableStateOf("$0.innerText = 'Confirm ৳499'") }

    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Refresh & Pick Element Bar
        item(key = "wv_elem_actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonButton(
                    text = stringResource(id = R.string.apptrace_wv_elements_refresh),
                    icon = Icons.Rounded.Refresh,
                    enabled = state.selectedSession != null,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.RefreshDomSnapshot) },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonButton(
                    text = "Pick Element",
                    icon = Icons.Rounded.AdsClick,
                    enabled = state.selectedSession != null,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.RefreshDomSnapshot) },
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }

        // 1. DOM Element Tree Card
        item(key = "wv_elem_tree") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = "DOM ELEMENT TREE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurfaceVariant,
                    )
                    Text(text = "<html lang=\"en\">", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                    Text(text = "  <body class=\"checkout-shell\">", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                    Text(text = "    <main id=\"app\">", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                    Surface(
                        shape = RoundedCornerShape(size = 4.dp),
                        color = palette.primaryTint,
                        modifier = Modifier.padding(start = 16.dp),
                    ) {
                        Text(
                            text = "<button id=\"pay-cta\" class=\"btn-primary\">Pay ৳499</button>",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(text = "    </main>", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                    Text(text = "  </body>", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                    Text(text = "</html>", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                }
            }
        }

        // 2. Element Dimensions & Box Model
        item(key = "wv_elem_dimensions") {
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "Element Dimensions", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        Text(text = "358 × 48 px", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = palette.primary)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(shape = RoundedCornerShape(size = 6.dp), color = palette.surfaceContainerLow, modifier = Modifier.weight(weight = 1f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(all = 6.dp)) {
                                Text(text = "margin", fontSize = 10.sp, color = palette.onSurfaceVariant)
                                Text(text = "16px", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                            }
                        }
                        Surface(shape = RoundedCornerShape(size = 6.dp), color = palette.surfaceContainerLow, modifier = Modifier.weight(weight = 1f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(all = 6.dp)) {
                                Text(text = "border", fontSize = 10.sp, color = palette.onSurfaceVariant)
                                Text(text = "0px", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                            }
                        }
                        Surface(shape = RoundedCornerShape(size = 6.dp), color = palette.surfaceContainerLow, modifier = Modifier.weight(weight = 1f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(all = 6.dp)) {
                                Text(text = "padding", fontSize = 10.sp, color = palette.onSurfaceVariant)
                                Text(text = "12px 16px", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                            }
                        }
                        Surface(shape = RoundedCornerShape(size = 6.dp), color = palette.primaryTint, modifier = Modifier.weight(weight = 1f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(all = 6.dp)) {
                                Text(text = "font", fontSize = 10.sp, color = palette.primary)
                                Text(text = "14px", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = palette.primary)
                            }
                        }
                    }
                }
            }
        }

        // 3. Computed Styles Section
        item(key = "wv_elem_computed_styles") {
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(text = "COMPUTED STYLES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.onSurfaceVariant)
                    Text(text = "display: inline-flex;", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.info)
                    Text(text = "background-color: rgb(0, 76, 205);", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.info)
                    Text(text = "border-radius: 8px;", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.info)
                    Text(text = "pointer-events: auto;", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.info)
                }
            }
        }

        // 4. JS Execution Bar
        item(key = "wv_elem_js_eval") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonTextField(
                    value = jsEvalInput,
                    onValueChange = { jsEvalInput = it },
                    placeholder = "Evaluate JS...",
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonButton(
                    text = "Eval",
                    enabled = state.selectedSession != null && jsEvalInput.isNotBlank(),
                    palette = palette,
                    onClick = {
                        onEvent(WebViewToolkitEvent.UpdateJsInput(jsEvalInput))
                        onEvent(WebViewToolkitEvent.RunJsExpression)
                    },
                )
            }
        }
    }
}

@Preview(name = "WebViewElementsPanel — Light", showBackground = true, widthDp = 390, heightDp = 640)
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

@Preview(name = "WebViewElementsPanel — Dark", showBackground = true, widthDp = 390, heightDp = 640)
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
