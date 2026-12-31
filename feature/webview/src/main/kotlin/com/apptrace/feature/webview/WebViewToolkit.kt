package com.apptrace.feature.webview

import android.app.Activity
import android.content.Context
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.webview.engine.StandaloneMockRuleRepository
import com.apptrace.feature.webview.engine.AppTraceManagedWebView
import com.apptrace.feature.webview.engine.AppTraceWebChromeClientDelegate
import com.apptrace.feature.webview.engine.AppTraceWebViewClientDelegate
import com.apptrace.feature.webview.engine.WebViewMockAdapter
import com.apptrace.feature.webview.engine.WebViewRegistry
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSession

/**
 * Public optional entry point for the AppTrace WebView Toolkit module.
 * Allows host apps to register, wrap, manage, or scan WebViews without pulling
 * `androidx.webkit` or Mock Website Studio into unrelated SDK consumers.
 */
object WebViewToolkit {

    private var fallbackMockRepository: MockRuleRepository? = null
    private var cachedAdapter: WebViewMockAdapter? = null

    /** Returns a shared [WebViewMockAdapter] backed by AppTrace's live [MockRuleRepository]. */
    fun mockAdapter(): WebViewMockAdapter {
        val liveRepo = InspectorActivityHolder.mockRuleRepositoryProvider?.invoke()
            ?: fallbackMockRepository
            ?: StandaloneMockRuleRepository().also { fallbackMockRepository = it }
        val existing = cachedAdapter ?: WebViewMockAdapter(mockRuleRepository = liveRepo).also {
            cachedAdapter = it
        }
        WebViewRegistry.attachMockAdapter(existing)
        return existing
    }

    /** Creates a managed [WebView] pre-wired with safe settings and delegating clients. */
    fun createManagedWebView(
        context: Context,
        label: String,
        screenName: String = "",
        enableJavaScript: Boolean = true,
        hostWebViewClient: WebViewClient? = null,
        hostWebChromeClient: WebChromeClient? = null,
    ): Pair<WebView, String> {
        mockAdapter()
        return AppTraceManagedWebView.create(
            context = context,
            label = label,
            screenName = screenName,
            enableJavaScript = enableJavaScript,
            hostWebViewClient = hostWebViewClient,
            hostWebChromeClient = hostWebChromeClient,
        )
    }

    /** Explicitly registers an existing host [WebView] without altering its clients. */
    fun register(
        webView: WebView,
        label: String = "Registered WebView",
        screenName: String = "",
    ): WebViewSession {
        mockAdapter()
        return WebViewRegistry.register(
            webView = webView,
            label = label,
            screenName = screenName,
            mode = WebViewRegistrationMode.REGISTERED,
        )
    }

    /** Unregisters a previously registered session and releases its weak reference. */
    fun unregister(sessionId: String) {
        WebViewRegistry.unregister(sessionId = sessionId)
    }

    /** Wraps an existing [WebViewClient] with AppTrace observation and mocking. */
    fun wrapWebViewClient(sessionId: String, delegate: WebViewClient? = null): WebViewClient {
        mockAdapter()
        return AppTraceWebViewClientDelegate(
            sessionId = sessionId,
            delegate = delegate,
            mockAdapterProvider = { WebViewRegistry.mockAdapter },
        )
    }

    /** Wraps an existing [WebChromeClient] with AppTrace console, permission, and file logging. */
    fun wrapWebChromeClient(sessionId: String, delegate: WebChromeClient? = null): WebChromeClient {
        return AppTraceWebChromeClientDelegate(
            sessionId = sessionId,
            delegate = delegate,
        )
    }

    /** Hints the active Activity so Discovery can scan its view hierarchy safely. */
    fun hintActivity(activity: Activity) {
        WebViewRegistry.registerActivityHint(activity = activity)
    }

    /** Scans the provided [rootView] (or hinted Activity) for unregistered WebView instances. */
    fun scanViewHierarchy(rootView: View? = null, screenName: String = ""): Int {
        mockAdapter()
        return WebViewRegistry.scanViewHierarchy(rootView = rootView, screenName = screenName)
    }

    /** Enables or pauses WebView telemetry capture globally. */
    fun setCaptureEnabled(enabled: Boolean) {
        WebViewRegistry.setCaptureEnabled(enabled = enabled)
    }

    /** Records an exposed JS bridge interface name for security audit visibility. */
    fun recordJsBridge(sessionId: String, bridgeName: String) {
        WebViewRegistry.recordJsBridgeRegistration(sessionId = sessionId, bridgeName = bridgeName)
    }

    /** Checks whether the optional `:feature:mockstudio` module is present on classpath. */
    fun isMockWebsiteStudioInstalled(): Boolean = runCatching {
        Class.forName(AppTraceConstants.WEBVIEW_MOCK_STUDIO_PLUGIN_CLASS)
        true
    }.getOrDefault(defaultValue = false)
}
