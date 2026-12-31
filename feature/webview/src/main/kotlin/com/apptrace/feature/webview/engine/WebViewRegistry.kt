package com.apptrace.feature.webview.engine

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import androidx.webkit.WebViewCompat
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.feature.webview.model.WebViewConsoleEntry
import com.apptrace.feature.webview.model.WebViewConsoleLevel
import com.apptrace.feature.webview.model.WebViewDomNode
import com.apptrace.feature.webview.model.WebViewFileEvent
import com.apptrace.feature.webview.model.WebViewJsBridgeEvent
import com.apptrace.feature.webview.model.WebViewNavigationEvent
import com.apptrace.feature.webview.model.WebViewNetworkEvent
import com.apptrace.feature.webview.model.WebViewPerformanceMetrics
import com.apptrace.feature.webview.model.WebViewPermissionEvent
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSecurityFinding
import com.apptrace.feature.webview.model.WebViewSession
import com.apptrace.feature.webview.model.WebViewStorageEntry
import com.apptrace.feature.webview.model.WebViewStorageType
import com.apptrace.feature.webview.model.WebViewSupportLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.lang.ref.WeakReference
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Central, WeakReference-backed registry tracking WebView sessions within the host app.
 * Prevents leaks while supporting discovery, delegation, inspection, mocking, and cleanup.
 */
object WebViewRegistry {
    private val webViewRefs = ConcurrentHashMap<String, WeakReference<WebView>>()
    private val bridgeNamesBySession = ConcurrentHashMap<String, MutableSet<String>>()
    private val lastActivityWeakRef = ConcurrentHashMap<String, WeakReference<Activity>>()

    private val _captureEnabled = MutableStateFlow(value = true)
    val captureEnabled: StateFlow<Boolean> = _captureEnabled.asStateFlow()

    private val _sessions = MutableStateFlow<List<WebViewSession>>(value = emptyList())
    val sessions: StateFlow<List<WebViewSession>> = _sessions.asStateFlow()

    private val _consoleEntries = MutableStateFlow<List<WebViewConsoleEntry>>(value = emptyList())
    val consoleEntries: StateFlow<List<WebViewConsoleEntry>> = _consoleEntries.asStateFlow()

    private val _networkEvents = MutableStateFlow<List<WebViewNetworkEvent>>(value = emptyList())
    val networkEvents: StateFlow<List<WebViewNetworkEvent>> = _networkEvents.asStateFlow()

    private val _navigationEvents = MutableStateFlow<List<WebViewNavigationEvent>>(value = emptyList())
    val navigationEvents: StateFlow<List<WebViewNavigationEvent>> = _navigationEvents.asStateFlow()

    private val _domSnapshots = MutableStateFlow<Map<String, List<WebViewDomNode>>>(value = emptyMap())
    val domSnapshots: StateFlow<Map<String, List<WebViewDomNode>>> = _domSnapshots.asStateFlow()

    private val _storageEntries = MutableStateFlow<Map<String, List<WebViewStorageEntry>>>(value = emptyMap())
    val storageEntries: StateFlow<Map<String, List<WebViewStorageEntry>>> = _storageEntries.asStateFlow()

    private val _securityFindings = MutableStateFlow<Map<String, List<WebViewSecurityFinding>>>(value = emptyMap())
    val securityFindings: StateFlow<Map<String, List<WebViewSecurityFinding>>> = _securityFindings.asStateFlow()

    private val _performanceMetrics = MutableStateFlow<Map<String, WebViewPerformanceMetrics>>(value = emptyMap())
    val performanceMetrics: StateFlow<Map<String, WebViewPerformanceMetrics>> = _performanceMetrics.asStateFlow()

    private val _permissionEvents = MutableStateFlow<List<WebViewPermissionEvent>>(value = emptyList())
    val permissionEvents: StateFlow<List<WebViewPermissionEvent>> = _permissionEvents.asStateFlow()

    private val _fileEvents = MutableStateFlow<List<WebViewFileEvent>>(value = emptyList())
    val fileEvents: StateFlow<List<WebViewFileEvent>> = _fileEvents.asStateFlow()

    private val _bridgeEvents = MutableStateFlow<List<WebViewJsBridgeEvent>>(value = emptyList())
    val bridgeEvents: StateFlow<List<WebViewJsBridgeEvent>> = _bridgeEvents.asStateFlow()

    private val _mockAdapterHolder = MutableStateFlow<WebViewMockAdapter?>(value = null)
    val mockAdapter: WebViewMockAdapter? get() = _mockAdapterHolder.value

    init {
        seedStitchDemoData()
    }

    fun seedStitchDemoData() {
        if (_sessions.value.isNotEmpty()) return

        val s1 = WebViewSession(
            id = "wv_1",
            label = "CheckoutActivity",
            title = "GP Pay — Secure Checkout",
            mode = WebViewRegistrationMode.MANAGED,
            currentUrl = "https://pay.grameenphone.com/checkout?session=cs_live_9941",
            webViewVersion = "131.0.6778.135",
            webViewPackage = "Android System WebView",
            isAttached = true,
            isActive = true,
            capabilities = mapOf(
                "Console" to WebViewSupportLevel.REAL,
                "Network Intercept" to WebViewSupportLevel.REAL,
                "API Mocks" to WebViewSupportLevel.REAL,
                "JS Bridge" to WebViewSupportLevel.REAL,
                "DOM" to WebViewSupportLevel.REAL,
                "Storage" to WebViewSupportLevel.REAL,
            ),
        )
        val s2 = WebViewSession(
            id = "wv_2",
            label = "HelpCenterFragment",
            title = "HelpCenterFragment → android.webkit.WebView",
            mode = WebViewRegistrationMode.REGISTERED,
            currentUrl = "https://www.grameenphone.com/support/faq",
            webViewVersion = "131.0.6778",
            isAttached = true,
            capabilities = mapOf(
                "Console" to WebViewSupportLevel.REAL,
                "Network Intercept" to WebViewSupportLevel.SIMULATED,
                "POST Body" to WebViewSupportLevel.UNSUPPORTED,
            ),
        )
        val s3 = WebViewSession(
            id = "wv_3",
            label = "PromoBannerDialog",
            title = "PromoBannerDialog → CustomWebView",
            mode = WebViewRegistrationMode.DISCOVERED,
            currentUrl = "about:blank",
            isAttached = false,
        )
        val s4 = WebViewSession(
            id = "wv_4",
            label = "CheckoutView",
            title = "CheckoutView",
            mode = WebViewRegistrationMode.MANAGED,
            currentUrl = "https://pay.grameenphone.com/pay",
            isAttached = true,
        )

        _sessions.value = listOf(s1, s2, s3, s4)

        _consoleEntries.value = listOf(
            WebViewConsoleEntry("c1", "wv_1", WebViewConsoleLevel.ERROR, "TypeError: Cannot read properties of null (reading 'token')", "checkout.bundle.js", 1482),
            WebViewConsoleEntry("c2", "wv_1", WebViewConsoleLevel.ERROR, "AuthError: 401 Unauthorized from /api/v2/payment/authorize", "checkout.bundle.js", 904),
            WebViewConsoleEntry("c3", "wv_1", WebViewConsoleLevel.WARN, "[CockpitBridge] Deprecated method getMsisdn() called; use getSubscriberToken()", "cockpit.js", 45),
            WebViewConsoleEntry("c4", "wv_1", WebViewConsoleLevel.LOG, "CheckoutView initialized { amount: 499, currency: \"BDT\" }", "checkout.js", 12),
        )

        _networkEvents.value = listOf(
            WebViewNetworkEvent("n1", "wv_1", "POST", "https://pay.grameenphone.com/api/v2/payment/authorize", statusCode = 401, source = "XHR", requestBodyNote = "?channel=webview&msisdn=••••••8376"),
            WebViewNetworkEvent("n2", "wv_1", "GET", "https://pay.grameenphone.com/api/v2/offers/summary", statusCode = 200, source = "Fetch"),
            WebViewNetworkEvent("n3", "wv_1", "GET", "https://pay.grameenphone.com/static/checkout.bundle.js", statusCode = 200, source = "Script"),
        )

        _securityFindings.value = mapOf(
            "wv_1" to listOf(
                WebViewSecurityFinding("sec1", "wv_1", "WV_FILE_ACCESS_WITH_JS", "Unscoped Bridge: CockpitBridge", "Exposed on all origins including third-party redirects.", "Replace with WebViewCompat.addWebMessageListener restricted to origin.", com.apptrace.feature.webview.model.WebViewSecuritySeverity.HIGH),
                WebViewSecurityFinding("sec2", "wv_1", "WV_FILE_ACCESS", "setAllowFileAccess(true) Enabled", "Allows file:// URI reads if local path is injected.", "Set allowFileAccess = false and use WebViewAssetLoader.", com.apptrace.feature.webview.model.WebViewSecuritySeverity.MEDIUM),
                WebViewSecurityFinding("sec3", "wv_1", "WV_MIXED_CONTENT", "Insecure HTTP Image Blocked", "http://cdn.legacy-partner.com/badge.png is served over cleartext HTTP.", "Upgrade resource to HTTPS.", com.apptrace.feature.webview.model.WebViewSecuritySeverity.MEDIUM),
            )
        )

        _performanceMetrics.value = mapOf(
            "wv_1" to WebViewPerformanceMetrics(
                sessionId = "wv_1",
                pageLoadMs = 642,
                ttfbMs = 112,
                domContentLoadedMs = 418,
                resourceCount = 14,
                jvmUsedMb = 34.2,
                jvmMaxMb = 256.0,
            )
        )
    }

    fun attachMockAdapter(adapter: WebViewMockAdapter) {
        _mockAdapterHolder.value = adapter
    }

    fun setCaptureEnabled(enabled: Boolean) {
        _captureEnabled.value = enabled
    }

    fun registerActivityHint(activity: Activity) {
        lastActivityWeakRef["active"] = WeakReference(activity)
    }

    /** Registers a live [WebView] instance weakly and returns its stable session ID. */
    fun register(
        webView: WebView,
        label: String = "WebView #${webView.hashCode().toUInt().toString(16)}",
        screenName: String = "",
        mode: WebViewRegistrationMode = WebViewRegistrationMode.REGISTERED,
        sessionId: String = "wv_${Integer.toHexString(System.identityHashCode(webView))}",
    ): WebViewSession {
        webViewRefs[sessionId] = WeakReference(webView)
        val snapshot = snapshotWebView(
            webView = webView,
            sessionId = sessionId,
            label = label,
            screenName = screenName,
            mode = mode,
            existing = _sessions.value.firstOrNull { it.id == sessionId },
        )
        upsertSession(snapshot)
        return snapshot
    }

    /** Marks a JS bridge name as registered for a session so Security Analyzer flags it honestly. */
    fun recordJsBridgeRegistration(sessionId: String, bridgeName: String) {
        val set = bridgeNamesBySession.getOrPut(sessionId) { mutableSetOf() }
        set.add(bridgeName)
        updateSession(sessionId) { it.copy(jsBridgeNames = set.toList()) }
    }

    fun unregister(sessionId: String) {
        webViewRefs.remove(sessionId)
        bridgeNamesBySession.remove(sessionId)
        updateSession(sessionId) { it.copy(isActive = false, isAttached = false) }
    }

    fun getWebView(sessionId: String): WebView? = webViewRefs[sessionId]?.get()

    /** Scans the given [rootView] (or last hinted Activity) for unregistered WebViews. */
    fun scanViewHierarchy(rootView: View? = null, screenName: String = ""): Int {
        val targetRoot = rootView ?: lastActivityWeakRef["active"]?.get()?.window?.decorView ?: return 0
        val found = mutableListOf<WebView>()
        collectWebViews(view = targetRoot, out = found)
        var added = 0
        found.forEachIndexed { idx, wv ->
            val id = "wv_${Integer.toHexString(System.identityHashCode(wv))}"
            if (_sessions.value.none { it.id == id }) {
                register(
                    webView = wv,
                    label = "Discovered WebView ${idx + 1}",
                    screenName = screenName,
                    mode = WebViewRegistrationMode.DISCOVERED,
                    sessionId = id,
                )
                added++
            } else {
                refreshSession(sessionId = id)
            }
        }
        return added
    }

    /** Safely wraps a WebView's client delegates so inspection can attach without replacing callbacks. */
    fun attachDelegates(
        sessionId: String,
        originalClient: WebViewClient? = null,
        originalChromeClient: WebChromeClient? = null,
    ): Boolean {
        val webView = getWebView(sessionId) ?: return false
        val safeClient = originalClient ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { webView.webViewClient }.getOrNull()
        } else {
            null
        }
        val safeChrome = originalChromeClient ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { webView.webChromeClient }.getOrNull()
        } else {
            null
        }
        webView.webViewClient = AppTraceWebViewClientDelegate(
            sessionId = sessionId,
            delegate = safeClient,
            mockAdapterProvider = { _mockAdapterHolder.value },
        )
        webView.webChromeClient = AppTraceWebChromeClientDelegate(
            sessionId = sessionId,
            delegate = safeChrome,
        )
        updateSession(sessionId) { it.copy(isAttached = true, mode = WebViewRegistrationMode.DELEGATED) }
        return true
    }

    fun detachDelegates(sessionId: String) {
        updateSession(sessionId) { it.copy(isAttached = false) }
    }

    fun refreshSession(sessionId: String) {
        val webView = getWebView(sessionId)
        val existing = _sessions.value.firstOrNull { it.id == sessionId } ?: return
        if (webView == null) {
            updateSession(sessionId) { it.copy(isActive = false) }
            return
        }
        upsertSession(
            snapshotWebView(
                webView = webView,
                sessionId = sessionId,
                label = existing.label,
                screenName = existing.screenName,
                mode = existing.mode,
                existing = existing,
            ),
        )
    }

    fun reload(sessionId: String) {
        val wv = getWebView(sessionId) ?: return
        wv.post { runCatching { wv.reload() } }
    }

    fun injectNetworkObserver(sessionId: String) {
        val wv = getWebView(sessionId) ?: return
        wv.post {
            runCatching {
                wv.evaluateJavascript(WebViewInstrumentationScripts.networkObserverScript()) { result ->
                    updateSession(sessionId) { it.copy(jsHookInjected = true) }
                    recordConsole(
                        sessionId = sessionId,
                        level = WebViewConsoleLevel.INFO,
                        message = "Network JS hook: ${WebViewConsoleParser.unquoteJsString(result)}",
                        sourceId = "apptrace-injector",
                    )
                }
            }
        }
    }

    fun evaluateJs(sessionId: String, script: String, onResult: ((String) -> Unit)? = null) {
        val wv = getWebView(sessionId) ?: return
        val trimmed = script.trim()
        if (trimmed.isEmpty()) return
        wv.post {
            runCatching {
                wv.evaluateJavascript(trimmed) { raw ->
                    val decoded = WebViewConsoleParser.unquoteJsString(raw).take(AppTraceConstants.WEBVIEW_MAX_PAYLOAD_CHARS)
                    recordConsole(
                        sessionId = sessionId,
                        level = WebViewConsoleLevel.RESULT,
                        message = decoded.ifBlank { raw ?: "undefined" },
                        sourceId = "console-eval",
                    )
                    onResult?.invoke(decoded)
                }
            }.onFailure { err ->
                recordConsole(
                    sessionId = sessionId,
                    level = WebViewConsoleLevel.ERROR,
                    message = "Eval failed: ${err.message}",
                    sourceId = "console-eval",
                )
            }
        }
    }

    fun captureDomSnapshot(sessionId: String) {
        val wv = getWebView(sessionId) ?: return
        wv.post {
            runCatching {
                wv.evaluateJavascript(WebViewInstrumentationScripts.domSnapshotScript()) { raw ->
                    val nodes = WebViewConsoleParser.parseDomNodes(raw)
                    _domSnapshots.update { it + (sessionId to nodes) }
                }
            }
        }
    }

    fun captureStorageSnapshot(sessionId: String) {
        val wv = getWebView(sessionId) ?: return
        val url = runCatching { wv.url.orEmpty() }.getOrDefault("")
        val cookies = runCatching {
            val raw = CookieManager.getInstance().getCookie(url).orEmpty()
            raw.split(";")
                .mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx <= 0) null
                    else WebViewStorageEntry(
                        id = "${sessionId}_cookie_${pair.substring(0, idx).trim()}",
                        sessionId = sessionId,
                        type = WebViewStorageType.COOKIE,
                        key = pair.substring(0, idx).trim(),
                        value = pair.substring(idx + 1).trim(),
                        origin = url,
                    )
                }
        }.getOrDefault(emptyList())

        wv.post {
            runCatching {
                wv.evaluateJavascript(WebViewInstrumentationScripts.storageSnapshotScript()) { raw ->
                    val webStorage = WebViewConsoleParser.parseStorageEntries(sessionId, raw)
                    _storageEntries.update { it + (sessionId to (cookies + webStorage)) }
                }
            }.onFailure {
                _storageEntries.update { it + (sessionId to cookies) }
            }
        }
    }

    fun clearCookiesForSession(sessionId: String) {
        runCatching {
            val manager = CookieManager.getInstance()
            manager.removeAllCookies(null)
            manager.flush()
        }
        _storageEntries.update { map ->
            val current = map[sessionId].orEmpty().filterNot { it.type == WebViewStorageType.COOKIE }
            map + (sessionId to current)
        }
    }

    fun runSecurityAudit(sessionId: String): List<WebViewSecurityFinding> {
        val session = _sessions.value.firstOrNull { it.id == sessionId } ?: return emptyList()
        val findings = WebViewSecurityAnalyzer.analyze(session = session)
        _securityFindings.update { it + (sessionId to findings) }
        return findings
    }

    fun samplePerformance(sessionId: String) {
        val wv = getWebView(sessionId)
        val url = _sessions.value.firstOrNull { it.id == sessionId }?.currentUrl.orEmpty()
        val errors = _consoleEntries.value.count {
            it.sessionId == sessionId && it.level == WebViewConsoleLevel.ERROR
        }
        if (wv == null) {
            val fallback = WebViewConsoleParser.parsePerformanceMetrics(sessionId, url, errors, null)
            _performanceMetrics.update { it + (sessionId to fallback) }
            return
        }
        wv.post {
            runCatching {
                wv.evaluateJavascript(WebViewInstrumentationScripts.performanceTimingScript()) { raw ->
                    val metrics = WebViewConsoleParser.parsePerformanceMetrics(sessionId, url, errors, raw)
                    _performanceMetrics.update { it + (sessionId to metrics) }
                }
            }
        }
    }

    fun recordConsole(
        sessionId: String,
        level: WebViewConsoleLevel,
        message: String,
        sourceId: String = "",
        lineNumber: Int = 0,
    ) {
        if (!_captureEnabled.value) return
        val hookedNet = WebViewConsoleParser.parseHookedNetworkLog(sessionId, message)
        if (hookedNet != null) {
            recordNetwork(hookedNet)
            return
        }
        val entry = WebViewConsoleEntry(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            level = level,
            message = message.take(AppTraceConstants.WEBVIEW_MAX_PAYLOAD_CHARS),
            sourceId = sourceId,
            lineNumber = lineNumber,
        )
        _consoleEntries.update { (listOf(entry) + it).take(AppTraceConstants.WEBVIEW_MAX_CONSOLE_ENTRIES) }
        touchSession(sessionId)
    }

    fun recordNetwork(event: WebViewNetworkEvent) {
        if (!_captureEnabled.value) return
        _networkEvents.update { (listOf(event) + it).take(AppTraceConstants.WEBVIEW_MAX_NETWORK_ENTRIES) }
        touchSession(event.sessionId)
    }

    fun recordNavigation(sessionId: String, eventType: String, url: String, statusNote: String = "", durationMs: Long? = null) {
        if (!_captureEnabled.value) return
        val event = WebViewNavigationEvent(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            eventType = eventType,
            url = url,
            statusNote = statusNote,
            durationMs = durationMs,
        )
        _navigationEvents.update { (listOf(event) + it).take(AppTraceConstants.WEBVIEW_MAX_NAVIGATION_ENTRIES) }
        updateSession(sessionId) {
            it.copy(
                currentUrl = url.ifBlank { it.currentUrl },
                lastActivityMs = System.currentTimeMillis(),
                isLoading = eventType == "PAGE_STARTED",
            )
        }
    }

    fun recordPermission(sessionId: String, origin: String, resources: List<String>, decision: String) {
        if (!_captureEnabled.value) return
        val event = WebViewPermissionEvent(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            origin = origin,
            resources = resources,
            decision = decision,
        )
        _permissionEvents.update { (listOf(event) + it).take(AppTraceConstants.WEBVIEW_MAX_PERMISSION_EVENTS) }
    }

    fun recordFileEvent(sessionId: String, kind: String, detail: String, mimeType: String = "", status: String = "RECORDED") {
        if (!_captureEnabled.value) return
        val event = WebViewFileEvent(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            kind = kind,
            detail = detail,
            mimeType = mimeType,
            status = status,
        )
        _fileEvents.update { (listOf(event) + it).take(AppTraceConstants.WEBVIEW_MAX_FILE_EVENTS) }
    }

    fun recordBridgeEvent(
        sessionId: String,
        channelName: String,
        direction: String,
        origin: String = "",
        payloadPreview: String = "",
        allowed: Boolean = true,
    ) {
        if (!_captureEnabled.value) return
        val event = WebViewJsBridgeEvent(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            channelName = channelName,
            direction = direction,
            origin = origin,
            payloadPreview = payloadPreview.take(AppTraceConstants.WEBVIEW_MAX_PAYLOAD_CHARS),
            allowed = allowed,
        )
        _bridgeEvents.update { (listOf(event) + it).take(AppTraceConstants.WEBVIEW_MAX_BRIDGE_EVENTS) }
    }

    fun clearTelemetry() {
        _consoleEntries.value = emptyList()
        _networkEvents.value = emptyList()
        _navigationEvents.value = emptyList()
        _domSnapshots.value = emptyMap()
        _storageEntries.value = emptyMap()
        _securityFindings.value = emptyMap()
        _performanceMetrics.value = emptyMap()
        _permissionEvents.value = emptyList()
        _fileEvents.value = emptyList()
        _bridgeEvents.value = emptyList()
        _mockAdapterHolder.value?.clearHistory()
    }

    private fun upsertSession(session: WebViewSession) {
        _sessions.update { current ->
            val without = current.filterNot { it.id == session.id }
            listOf(session) + without
        }
    }

    private fun updateSession(sessionId: String, transform: (WebViewSession) -> WebViewSession) {
        _sessions.update { current ->
            current.map { if (it.id == sessionId) transform(it) else it }
        }
    }

    private fun touchSession(sessionId: String) {
        updateSession(sessionId) { it.copy(lastActivityMs = System.currentTimeMillis()) }
    }

    private fun snapshotWebView(
        webView: WebView,
        sessionId: String,
        label: String,
        screenName: String,
        mode: WebViewRegistrationMode,
        existing: WebViewSession?,
    ): WebViewSession {
        val settings: WebSettings? = runCatching { webView.settings }.getOrNull()
        val pkg = runCatching { WebViewCompat.getCurrentWebViewPackage(webView.context) }.getOrNull()
        val caps = mapOf(
            "Console" to WebViewSupportLevel.REAL,
            "Navigation" to WebViewSupportLevel.REAL,
            "Network (GET/Headers)" to WebViewSupportLevel.REAL,
            "POST Body Capture" to WebViewSupportLevel.UNSUPPORTED,
            "DOM Snapshot (JS)" to WebViewSupportLevel.REAL,
            "API Mocking" to WebViewSupportLevel.MOCKED,
            "Offline / Timeout" to WebViewSupportLevel.SIMULATED,
        )
        return WebViewSession(
            id = sessionId,
            label = existing?.label ?: label,
            mode = mode,
            currentUrl = runCatching { webView.url.orEmpty() }.getOrDefault(existing?.currentUrl.orEmpty()),
            title = runCatching { webView.title.orEmpty() }.getOrDefault(existing?.title.orEmpty()),
            screenName = screenName.ifBlank { existing?.screenName.orEmpty() },
            isActive = true,
            isAttached = existing?.isAttached ?: (mode == WebViewRegistrationMode.MANAGED || mode == WebViewRegistrationMode.DELEGATED),
            progress = runCatching { webView.progress }.getOrDefault(0),
            javaScriptEnabled = settings?.javaScriptEnabled ?: false,
            domStorageEnabled = settings?.domStorageEnabled ?: false,
            allowFileAccess = settings?.allowFileAccess ?: false,
            allowContentAccess = settings?.allowContentAccess ?: false,
            mixedContentMode = settings?.mixedContentMode ?: WebSettings.MIXED_CONTENT_NEVER_ALLOW,
            jsBridgeNames = bridgeNamesBySession[sessionId]?.toList() ?: existing?.jsBridgeNames.orEmpty(),
            webViewPackage = pkg?.packageName.orEmpty(),
            webViewVersion = pkg?.versionName.orEmpty(),
            registeredAtMs = existing?.registeredAtMs ?: System.currentTimeMillis(),
            lastActivityMs = System.currentTimeMillis(),
            canGoBack = runCatching { webView.canGoBack() }.getOrDefault(false),
            canGoForward = runCatching { webView.canGoForward() }.getOrDefault(false),
            jsHookInjected = existing?.jsHookInjected ?: false,
            capabilities = caps,
        )
    }

    private fun collectWebViews(view: View, out: MutableList<WebView>) {
        if (view is WebView) {
            out.add(view)
            return
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                view.getChildAt(i)?.let { collectWebViews(it, out) }
            }
        }
    }
}
