package com.apptrace.feature.webview.engine

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.apptrace.feature.webview.model.WebViewRegistrationMode

/**
 * Factory creating a managed [WebView] pre-configured with safe defaults,
 * delegating clients, download logging, and automatic registration in [WebViewRegistry].
 */
object AppTraceManagedWebView {

    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        label: String,
        screenName: String = "",
        enableJavaScript: Boolean = true,
        hostWebViewClient: WebViewClient? = null,
        hostWebChromeClient: WebChromeClient? = null,
    ): Pair<WebView, String> {
        val webView = WebView(context)
        webView.settings.apply {
            javaScriptEnabled = enableJavaScript
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportMultipleWindows(false)
        }
        val session = WebViewRegistry.register(
            webView = webView,
            label = label,
            screenName = screenName,
            mode = WebViewRegistrationMode.MANAGED,
        )
        webView.webViewClient = AppTraceWebViewClientDelegate(
            sessionId = session.id,
            delegate = hostWebViewClient,
            mockAdapterProvider = { WebViewRegistry.mockAdapter },
        )
        webView.webChromeClient = AppTraceWebChromeClientDelegate(
            sessionId = session.id,
            delegate = hostWebChromeClient,
        )
        webView.setDownloadListener { url, _, _, mimeType, contentLength ->
            WebViewRegistry.recordFileEvent(
                sessionId = session.id,
                kind = "DOWNLOAD",
                detail = "$url (${contentLength}B)",
                mimeType = mimeType.orEmpty(),
                status = "RECORDED",
            )
        }
        return webView to session.id
    }
}
