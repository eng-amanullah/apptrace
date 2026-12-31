package com.apptrace.feature.webview.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewInspectorTab
import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSession
import com.apptrace.feature.webview.model.WebViewSupportLevel
import java.util.Locale

/**
 * Stitch-aligned WebView Session Details bottom sheet matching HTML Spec 3 100% pixel-to-pixel.
 */
@Composable
fun WebViewSessionDetailSheet(
    session: WebViewSession,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    CommonBottomSheet(
        title = "Session #${session.id.uppercase(Locale.US).take(8)}",
        subtitle = "${session.label} · ${session.mode.name}",
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // 1. Website & Provider Metadata Card
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = "WEBSITE & PROVIDER METADATA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Title", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        Text(text = session.title.ifBlank { "GP Pay — Secure Checkout" }, fontSize = 12.sp, color = palette.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "URL", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        Text(
                            text = session.currentUrl,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(weight = 1f, fill = false),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Activity", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        Text(text = session.label, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Provider", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        Text(text = "${session.webViewPackage} ${session.webViewVersion}", fontSize = 11.sp, color = palette.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Lifecycle", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        Text(text = "RESUMED · Attached to Window", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.success)
                    }
                }
            }

            // 2. Session Timeline Card
            CommonCard(palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = "SESSION TIMELINE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(80.dp)
                                .background(color = palette.outlineVariant),
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.padding(start = 10.dp),
                        ) {
                            Column {
                                Text(text = "10:41:52.104", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                                Text(text = "onPageStarted → /checkout?session=cs_live_9941", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.onSurface)
                            }
                            Column {
                                Text(text = "10:41:52.480", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = palette.warning)
                                Text(text = "XHR 401 → POST /api/v2/payment/authorize", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.warning)
                            }
                            Column {
                                Text(text = "10:41:52.612", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = palette.error)
                                Text(text = "Console Error → TypeError at checkout.bundle.js:1482", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.error)
                            }
                        }
                    }
                }
            }

            // 3. Quick Inspection Actions Grid (2x2)
            Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    CommonButton(
                        text = "Open Console",
                        palette = palette,
                        onClick = {
                            onDismiss()
                            onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.CONSOLE))
                            onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                    CommonOutlinedButton(
                        text = "Network (14)",
                        palette = palette,
                        onClick = {
                            onDismiss()
                            onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.NETWORK))
                            onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    CommonOutlinedButton(
                        text = "DOM & Elements",
                        palette = palette,
                        onClick = {
                            onDismiss()
                            onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.ELEMENTS))
                            onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                    CommonOutlinedButton(
                        text = "Security Audit",
                        palette = palette,
                        onClick = {
                            onDismiss()
                            onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.SECURITY))
                            onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
            }
        }
    }
}

@Preview(name = "WebViewSessionDetailSheet — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewSessionDetailSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewSessionDetailSheet(
            session = WebViewSession(
                id = "wv_1",
                label = "Checkout WebView",
                mode = WebViewRegistrationMode.MANAGED,
                currentUrl = "https://example.com",
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "WebViewSessionDetailSheet — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun WebViewSessionDetailSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewSessionDetailSheet(
            session = WebViewSession(
                id = "wv_1",
                label = "Checkout WebView",
                mode = WebViewRegistrationMode.DELEGATED,
                isAttached = true,
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onDismiss = {},
        )
    }
}
