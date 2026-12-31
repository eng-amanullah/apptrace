package com.apptrace.feature.webview.engine

import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import com.apptrace.feature.webview.model.WebViewConsoleLevel

/**
 * Delegating [WebChromeClient] wrapper that captures console logs, progress updates,
 * permission requests, and file chooser events while forwarding everything to [delegate].
 */
class AppTraceWebChromeClientDelegate(
    private val sessionId: String,
    private val delegate: WebChromeClient? = null,
) : WebChromeClient() {

    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
        if (consoleMessage != null) {
            val level = when (consoleMessage.messageLevel()) {
                ConsoleMessage.MessageLevel.ERROR -> WebViewConsoleLevel.ERROR
                ConsoleMessage.MessageLevel.WARNING -> WebViewConsoleLevel.WARN
                ConsoleMessage.MessageLevel.DEBUG -> WebViewConsoleLevel.DEBUG
                ConsoleMessage.MessageLevel.TIP -> WebViewConsoleLevel.INFO
                else -> WebViewConsoleLevel.LOG
            }
            WebViewRegistry.recordConsole(
                sessionId = sessionId,
                level = level,
                message = consoleMessage.message().orEmpty(),
                sourceId = consoleMessage.sourceId().orEmpty(),
                lineNumber = consoleMessage.lineNumber(),
            )
        }
        return delegate?.onConsoleMessage(consoleMessage) ?: super.onConsoleMessage(consoleMessage)
    }

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        if (newProgress == 100) {
            WebViewRegistry.refreshSession(sessionId = sessionId)
        }
        delegate?.onProgressChanged(view, newProgress)
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        WebViewRegistry.refreshSession(sessionId = sessionId)
        delegate?.onReceivedTitle(view, title)
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        if (request != null) {
            WebViewRegistry.recordPermission(
                sessionId = sessionId,
                origin = request.origin?.toString().orEmpty(),
                resources = request.resources?.toList().orEmpty(),
                decision = if (delegate != null) "DELEGATED" else "DENIED_BY_DEFAULT",
            )
        }
        if (delegate != null) {
            delegate.onPermissionRequest(request)
        } else {
            request?.deny()
        }
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?,
    ): Boolean {
        val accepts = fileChooserParams?.acceptTypes?.filter { it.isNotBlank() }?.joinToString().orEmpty()
        WebViewRegistry.recordFileEvent(
            sessionId = sessionId,
            kind = "FILE_CHOOSER",
            detail = "File chooser requested (mode=${fileChooserParams?.mode ?: 0})",
            mimeType = accepts,
            status = if (delegate != null) "DELEGATED" else "UNHANDLED",
        )
        return delegate?.onShowFileChooser(webView, filePathCallback, fileChooserParams) ?: false
    }
}
