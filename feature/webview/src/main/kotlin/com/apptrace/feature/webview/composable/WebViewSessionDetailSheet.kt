package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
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
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSession
import com.apptrace.feature.webview.model.WebViewSupportLevel

/**
 * Bottom sheet showing WebView Session Details, actions, and honest capability matrix.
 */
@Composable
fun WebViewSessionDetailSheet(
    session: WebViewSession,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    CommonBottomSheet(
        title = session.label,
        subtitle = session.currentUrl.ifBlank { session.id },
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                CommonButton(
                    text = stringResource(id = R.string.apptrace_wv_inspect_session),
                    palette = palette,
                    onClick = {
                        onDismiss()
                        onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonOutlinedButton(
                    text = stringResource(
                        id = if (session.isAttached) R.string.apptrace_wv_detach_inspector else R.string.apptrace_wv_attach_inspector,
                    ),
                    palette = palette,
                    onClick = {
                        onEvent(
                            if (session.isAttached) {
                                WebViewToolkitEvent.DetachDelegates(session.id)
                            } else {
                                WebViewToolkitEvent.AttachDelegates(session.id)
                            },
                        )
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                CommonOutlinedButton(
                    text = stringResource(id = R.string.apptrace_wv_reload_page),
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.ReloadSession(session.id)) },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonOutlinedButton(
                    text = "Inject JS Hook",
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.InjectNetworkHook(session.id)) },
                    modifier = Modifier.weight(weight = 1f),
                )
            }

            HorizontalDivider(color = palette.outlineVariant)
            Text(
                text = stringResource(id = R.string.apptrace_wv_capabilities_matrix),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            val caps = session.capabilities.ifEmpty {
                mapOf("Console" to WebViewSupportLevel.REAL, "POST Body" to WebViewSupportLevel.UNSUPPORTED)
            }
            caps.forEach { (feature, level) ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = feature,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                    WebViewStatusBadge(level = level, palette = palette)
                }
            }
        }
    }
}

@Preview(name = "WebViewSessionDetailSheet — Light", showBackground = true, widthDp = 390, heightDp = 520)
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

@Preview(name = "WebViewSessionDetailSheet — Dark", showBackground = true, widthDp = 390, heightDp = 520)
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
