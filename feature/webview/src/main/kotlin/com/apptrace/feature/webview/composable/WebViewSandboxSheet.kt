package com.apptrace.feature.webview.composable

import android.webkit.WebView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.WebViewToolkit
import com.apptrace.feature.webview.contract.WebViewToolkitEvent

/**
 * Built-in safe Sandbox WebView modal powered by [com.apptrace.feature.webview.engine.AppTraceManagedWebView]
 * so developers can immediately test console, network interception, DOM, storage, and mocks.
 */
@Composable
fun WebViewSandboxSheet(
    url: String,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    var liveWebView by remember { mutableStateOf<WebView?>(value = null) }
    var sessionId by remember { mutableStateOf<String?>(value = null) }

    DisposableEffect(Unit) {
        onDispose {
            sessionId?.let { WebViewToolkit.unregister(it) }
            liveWebView?.destroy()
        }
    }

    CommonBottomSheet(
        title = stringResource(id = R.string.apptrace_wv_create_sandbox),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonTextField(
                    value = url,
                    onValueChange = { onEvent(WebViewToolkitEvent.UpdateSandboxUrl(it)) },
                    placeholder = stringResource(id = R.string.apptrace_wv_sandbox_url_hint),
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonButton(
                    text = stringResource(id = R.string.apptrace_wv_sandbox_load),
                    palette = palette,
                    onClick = {
                        if (url.isNotBlank()) {
                            liveWebView?.loadUrl(url.trim())
                        }
                    },
                )
            }
            if (isPreview) {
                Text(
                    text = "Managed WebView preview surface ($url)",
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = 240.dp)
                        .padding(all = 12.dp),
                )
            } else {
                AndroidView(
                    factory = {
                        val (wv, id) = WebViewToolkit.createManagedWebView(
                            context = context,
                            label = "Toolkit Sandbox",
                            screenName = "WebViewSandboxSheet",
                        )
                        liveWebView = wv
                        sessionId = id
                        if (url.isNotBlank()) wv.loadUrl(url.trim())
                        wv
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = 360.dp),
                )
            }
        }
    }
}

@Preview(name = "WebViewSandboxSheet — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewSandboxSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewSandboxSheet(
            url = "https://example.com",
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "WebViewSandboxSheet — Dark", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun WebViewSandboxSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewSandboxSheet(
            url = "https://example.com",
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onDismiss = {},
        )
    }
}
