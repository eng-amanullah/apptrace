package com.apptrace.feature.webview.engine

import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.apptrace.feature.webview.model.WebViewConsoleLevel
import com.apptrace.feature.webview.model.WebViewNetworkEvent
import java.util.UUID

/**
 * Delegating [WebViewClient] wrapper that observes navigation, network requests,
 * HTTP/SSL errors, and applies matching AppTrace mock rules without silently
 * swallowing the host app's existing [delegate] callbacks.
 */
class AppTraceWebViewClientDelegate(
    private val sessionId: String,
    private val delegate: WebViewClient? = null,
    private val mockAdapterProvider: () -> WebViewMockAdapter? = { null },
) : WebViewClient() {

    private var pageStartMs: Long = 0L

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        pageStartMs = System.currentTimeMillis()
        WebViewRegistry.recordNavigation(
            sessionId = sessionId,
            eventType = "PAGE_STARTED",
            url = url.orEmpty(),
        )
        delegate?.onPageStarted(view, url, favicon)
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        val elapsed = if (pageStartMs > 0L) (System.currentTimeMillis() - pageStartMs).coerceAtLeast(0L) else null
        WebViewRegistry.recordNavigation(
            sessionId = sessionId,
            eventType = "PAGE_FINISHED",
            url = url.orEmpty(),
            durationMs = elapsed,
        )
        WebViewRegistry.refreshSession(sessionId = sessionId)
        delegate?.onPageFinished(view, url)
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url?.toString().orEmpty()
        WebViewRegistry.recordNavigation(
            sessionId = sessionId,
            eventType = "URL_OVERRIDE",
            url = url,
        )
        return delegate?.shouldOverrideUrlLoading(view, request) ?: false
    }

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?,
    ): WebResourceResponse? {
        if (request == null) return delegate?.shouldInterceptRequest(view, null as WebResourceRequest?)
        val url = request.url?.toString().orEmpty()
        val method = request.method.orEmpty().ifBlank { "GET" }
        val headers = request.requestHeaders ?: emptyMap()

        val mockAdapter = mockAdapterProvider()
        val mockMatch = mockAdapter?.matchRequest(
            sessionId = sessionId,
            method = method,
            url = url,
            headers = headers,
        )
        if (mockMatch != null) {
            WebViewRegistry.recordNetwork(
                WebViewNetworkEvent(
                    id = UUID.randomUUID().toString(),
                    sessionId = sessionId,
                    method = method,
                    url = url,
                    requestHeaders = headers,
                    statusCode = mockMatch.statusCode,
                    isMainFrame = request.isForMainFrame,
                    isMocked = true,
                    matchedMockRuleId = mockMatch.rule.id,
                    requestBodyNote = "Mocked via App Trace (${mockMatch.outcome})",
                    responseBodyPreview = mockMatch.resolvedBody.take(400),
                ),
            )
            return mockAdapter.toWebResourceResponse(resolution = mockMatch)
        }

        WebViewRegistry.recordNetwork(
            WebViewNetworkEvent(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                method = method,
                url = url,
                requestHeaders = headers,
                isMainFrame = request.isForMainFrame,
                requestBodyNote = if (method == "POST" || method == "PUT" || method == "PATCH") {
                    "Body unavailable via shouldInterceptRequest"
                } else {
                    "No request body"
                },
            ),
        )
        return delegate?.shouldInterceptRequest(view, request)
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?,
    ) {
        val url = request?.url?.toString().orEmpty()
        val desc = runCatching { error?.description?.toString().orEmpty() }.getOrDefault("")
        WebViewRegistry.recordNavigation(
            sessionId = sessionId,
            eventType = "LOAD_ERROR",
            url = url,
            statusNote = desc,
        )
        WebViewRegistry.recordConsole(
            sessionId = sessionId,
            level = WebViewConsoleLevel.ERROR,
            message = "Load error ($url): $desc",
            sourceId = "WebViewClient",
        )
        delegate?.onReceivedError(view, request, error)
    }

    override fun onReceivedHttpError(
        view: WebView?,
        request: WebResourceRequest?,
        errorResponse: WebResourceResponse?,
    ) {
        val url = request?.url?.toString().orEmpty()
        val code = errorResponse?.statusCode
        WebViewRegistry.recordNetwork(
            WebViewNetworkEvent(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                method = request?.method.orEmpty().ifBlank { "GET" },
                url = url,
                statusCode = code,
                mimeType = errorResponse?.mimeType.orEmpty(),
                isMainFrame = request?.isForMainFrame ?: false,
                error = errorResponse?.reasonPhrase,
            ),
        )
        delegate?.onReceivedHttpError(view, request, errorResponse)
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?,
    ) {
        WebViewRegistry.recordConsole(
            sessionId = sessionId,
            level = WebViewConsoleLevel.ERROR,
            message = "SSL error on ${error?.url.orEmpty()} (code=${error?.primaryError})",
            sourceId = "SslError",
        )
        if (delegate != null) {
            delegate.onReceivedSslError(view, handler, error)
        } else {
            // Safe default: never auto-proceed on untrusted SSL certificates.
            handler?.cancel()
        }
    }
}
