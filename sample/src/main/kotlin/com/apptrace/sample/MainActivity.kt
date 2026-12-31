package com.apptrace.sample

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.apptrace.AppTrace
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.sample.data.SampleDataGenerator
import com.apptrace.sample.data.SampleTestCatalog
import com.apptrace.sample.model.SampleCategory
import com.apptrace.sample.model.SampleTestCaseSpec
import com.apptrace.sample.ui.SampleAppContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class MainActivity : FragmentActivity() {
    private val demoClient by lazy {
        SampleDataGenerator.createDemoOkHttpClient()
    }

    /** Retains one demo object briefly so LeakWatcher can monitor it safely. */
    private var lastWatchedLeakObject: Any? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AppTrace.init(context = this)
        SampleDataGenerator.seedDemoDatabases(context = this)

        setContent {
            var themeMode by remember { mutableStateOf(AppTraceThemeMode.SYSTEM) }

            AppTraceTheme(themeMode = themeMode) {
                val palette = LocalAppTracePalette.current
                SampleAppContent(
                    palette = palette,
                    onOpenInspector = { AppTrace.openInspector(context = this@MainActivity) },
                    onToggleTheme = {
                        themeMode = if (palette.isDark) AppTraceThemeMode.LIGHT else AppTraceThemeMode.DARK
                    },
                    onRunCase = { spec, onResult ->
                        lifecycleScope.launch {
                            val result = withContext(context = Dispatchers.IO) {
                                executeCase(spec = spec)
                            }
                            onResult(result.first, result.second)
                        }
                    },
                    onRunAll = { cases, onProgress, onComplete ->
                        lifecycleScope.launch {
                            var passed = 0
                            var errors = 0
                            cases.forEachIndexed { index, spec ->
                                val (ok, message) = withContext(context = Dispatchers.IO) {
                                    executeCase(spec = spec)
                                }
                                if (ok) passed += 1 else errors += 1
                                onProgress(
                                    passed,
                                    errors,
                                    "[${index + 1}/${cases.size}] $message",
                                )
                            }
                            onProgress(
                                passed,
                                errors,
                                "[DONE] Ran ${cases.size} cases → $passed passed, $errors error/alert cases captured",
                            )
                            onComplete()
                        }
                    },
                )
            }
        }
    }

    /**
     * Executes a single showcase case synchronously on a background dispatcher.
     * Returns `(succeeded, consoleMessage)`.
     */
    private fun executeCase(spec: SampleTestCaseSpec): Pair<Boolean, String> {
        return when (spec.category) {
            SampleCategory.NETWORK -> executeNetworkCase(spec = spec)
            SampleCategory.CRASH -> executeCrashCase(spec = spec)
            SampleCategory.STORAGE -> executeStorageCase(spec = spec)
            SampleCategory.PERF -> executePerfCase(spec = spec)
            SampleCategory.WEBVIEW -> executeWebViewCase(spec = spec)
            SampleCategory.SDK -> executeSdkCase(spec = spec)
            SampleCategory.ALL -> true to "[SKIP] ${spec.id}"
        }
    }

    private fun executeNetworkCase(spec: SampleTestCaseSpec): Pair<Boolean, String> {
        val request = SampleTestCatalog.buildRequest(caseId = spec.id)
        return try {
            demoClient.newCall(request = request).execute().use { response ->
                // Drain body so interceptor captures streamed/compressed/binary payloads cleanly.
                val byteCount = response.body?.use { body ->
                    body.source().use { source ->
                        var total = 0L
                        val sink = okio.Buffer()
                        while (true) {
                            val read = source.read(sink = sink, byteCount = 8192L)
                            if (read == -1L) break
                            total += read
                            sink.clear()
                        }
                        total
                    }
                } ?: 0L
                val grpcStatus = response.header(name = "grpc-status")
                val isError = !response.isSuccessful || (grpcStatus != null && grpcStatus != "0")
                val statusLabel = if (grpcStatus != null) "HTTP ${response.code} · grpc=$grpcStatus" else "HTTP ${response.code}"
                val message = "[LIVE] ${request.method} ${request.url.encodedPath} → $statusLabel ($byteCount B)"
                (!isError) to message
            }
        } catch (e: IOException) {
            SampleDataGenerator.safeLogIoError(error = e)
            false to "[ERROR] ${request.url.encodedPath} → ${e.message ?: "Network failure"}"
        }
    }

    private fun executeCrashCase(spec: SampleTestCaseSpec): Pair<Boolean, String> {
        return when (spec.id) {
            "crash_npe" -> {
                AppTrace.logCrash(
                    throwable = NullPointerException("Demo NullPointer in MainActivity (Play Store safe)"),
                    subtitle = "Simulated fatal crash showcase",
                )
                false to "[ALERT] Logged safe NullPointerException crash report"
            }
            "crash_nested" -> {
                val root = IOException("Socket reset by peer while refreshing token")
                val wrapped = IllegalStateException("Session refresh pipeline failed", root)
                AppTrace.logCrash(
                    throwable = wrapped,
                    subtitle = "Nested IllegalStateException caused by IOException",
                )
                false to "[ALERT] Logged nested chained exception crash report"
            }
            "crash_oom" -> {
                val simulatedOom = OutOfMemoryError("Simulated 256MB bitmap allocation failure (safe log)")
                AppTrace.logCrash(
                    throwable = simulatedOom,
                    subtitle = "Simulated OutOfMemoryError without crashing process",
                    meta = "OOM Simulation",
                )
                false to "[ALERT] Logged simulated OutOfMemoryError safely"
            }
            "crash_anr" -> {
                AppTrace.logAnr(
                    title = "Main Thread Stalled (Demo)",
                    blockedMs = 5500L,
                    subtitle = "Simulated watchdog stall (no UI freeze)",
                    stackTrace = Thread.currentThread().stackTrace.joinToString(separator = "\n"),
                )
                false to "[ALERT] Logged 5,500ms ANR watchdog event safely"
            }
            "crash_handled" -> {
                AppTrace.logEvent(
                    title = "HandledException",
                    subtitle = "Recoverable IOException caught in background sync",
                    meta = "Exception",
                    details = """{"recoverable":true,"retryInSec":5}""",
                )
                true to "[LIVE] Logged non-fatal HandledException event"
            }
            else -> true to "[LIVE] Triggered ${spec.title}"
        }
    }

    private fun executeStorageCase(spec: SampleTestCaseSpec): Pair<Boolean, String> {
        SampleDataGenerator.seedDemoDatabases(context = this)
        return when (spec.id) {
            "db_room" -> true to "[DB] Seeded ROOM table orders_cache (30 rows w/ JSON)"
            "db_sqlite" -> true to "[DB] Seeded SQLITE table feature_flags"
            "db_prefs" -> true to "[PREF] Seeded SharedPreferences XML (disk + inspector)"
            "db_datastore" -> true to "[PREF] Seeded DataStore app_prefs (JSON & encoded cursor)"
            "db_secure" -> true to "[PREF] Seeded SecureStorage auth_tokens (masked)"
            "db_large_pref" -> true to "[PREF] Seeded 12 kB JSON + Base64 PNG Data URI pref"
            "db_refresh" -> {
                AppTrace.refreshDbTables()
                true to "[DB] Triggered AppTrace.refreshDbTables() live rescan"
            }
            else -> true to "[DB] Seeded local storage demo records"
        }
    }

    private fun executePerfCase(spec: SampleTestCaseSpec): Pair<Boolean, String> {
        return when (spec.id) {
            "perf_recomp_1" -> {
                repeat(times = 5) { idx ->
                    AppTrace.trackRecomposition(name = "CheckoutScreen", tag = "CartSummary#$idx")
                }
                true to "[PERF] Tracked 5x recompositions on CheckoutScreen"
            }
            "perf_recomp_2" -> {
                repeat(times = 3) { idx ->
                    AppTrace.trackRecomposition(name = "ProductFeedTab", tag = "CardItem#$idx")
                }
                true to "[PERF] Tracked 3x recompositions on ProductFeedTab"
            }
            "perf_leak" -> {
                val target = object {
                    @Suppress("unused")
                    val label = "RetainedDemoObject@${System.currentTimeMillis()}"
                }
                lastWatchedLeakObject = target
                AppTrace.watchLeak(target = target, reason = "Demo retained fragment simulation")
                true to "[PERF] Registered object with AppTrace.watchLeak()"
            }
            "perf_lifecycle" -> {
                AppTrace.recordScreen(name = "CheckoutScreen", event = "RESUMED")
                AppTrace.recordScreen(name = "CheckoutScreen", event = "PAUSED", durationMs = 1420L)
                AppTrace.recordScreen(name = "CheckoutScreen", event = "DESTROYED", durationMs = 1450L)
                true to "[PERF] Recorded RESUMED → PAUSED → DESTROYED lifecycle"
            }
            else -> true to "[PERF] Recorded ${spec.title}"
        }
    }

    private fun executeWebViewCase(spec: SampleTestCaseSpec): Pair<Boolean, String> {
        val tag = "AppTraceDemo"
        return when (spec.id) {
            "wv_logcat" -> {
                Log.v(tag, "VERBOSE: Demo trace heartbeat")
                Log.d(tag, "DEBUG: Loaded showcase catalog (${SampleTestCatalog.allCases.size} cases)")
                Log.i(tag, "INFO: Network interceptor attached successfully")
                Log.w(tag, "WARN: Slow endpoint threshold exceeded in demo")
                Log.e(tag, "ERROR: Sample recoverable payment retry logged")
                Log.wtf(tag, "ASSERT: Play Store–safe WTF log verification")
                true to "[LOGCAT] Emitted V / D / I / W / E / WTF entries (tag=$tag)"
            }
            "wv_console" -> {
                AppTrace.logEvent(
                    title = "WebViewConsole",
                    subtitle = "WARN: Deprecated WebBridge.getToken() invoked from checkout.js",
                    meta = "WebView",
                    details = """{"level":"WARN","source":"https://example.com/checkout.js","line":42}""",
                )
                true to "[WEBVIEW] Logged JS console warning & bridge event"
            }
            "wv_fetch" -> {
                AppTrace.logEvent(
                    title = "WebViewFetch",
                    subtitle = "POST https://example.com/webview/analytics → 200 OK (184ms)",
                    meta = "WebView",
                    details = """{"method":"POST","status":200,"durationMs":184,"origin":"embedded-webview"}""",
                )
                true to "[WEBVIEW] Logged embedded WebView fetch sample"
            }
            else -> true to "[WEBVIEW] Recorded ${spec.title}"
        }
    }

    private fun executeSdkCase(spec: SampleTestCaseSpec): Pair<Boolean, String> {
        return when (spec.id) {
            "sdk_firebase" -> {
                AppTrace.logEvent(
                    title = "purchase",
                    subtitle = "order=ORD-99812 · value=499.0 BDT",
                    meta = "Firebase Analytics",
                    details = """{"currency":"BDT","value":499.0,"items":[{"id":"PACK-30GB","qty":1}]}""",
                )
                true to "[SDK] Emitted Firebase Analytics purchase event"
            }
            "sdk_mixpanel" -> {
                AppTrace.logEvent(
                    title = "screen_view",
                    subtitle = "screen=CheckoutScreen · source=cart",
                    meta = "Mixpanel",
                    details = """{"screen":"CheckoutScreen","referrer":"cart","ab_variant":"B"}""",
                )
                true to "[SDK] Emitted Mixpanel screen_view event"
            }
            "sdk_amplitude" -> {
                AppTrace.logEvent(
                    title = "signup_completed",
                    subtitle = "method=google · referral=DEMO2026",
                    meta = "Amplitude",
                    details = """{"auth_method":"google","referral_code":"DEMO2026"}""",
                )
                true to "[SDK] Emitted Amplitude signup_completed event"
            }
            "sdk_segment" -> {
                AppTrace.logEvent(
                    title = "identify",
                    subtitle = "userId=usr_402 · plan=PRO",
                    meta = "Segment",
                    details = """{"userId":"usr_402","traits":{"plan":"PRO","locale":"bn-BD"}}""",
                )
                true to "[SDK] Emitted Segment identify event"
            }
            "sdk_deeplink" -> {
                AppTrace.logEvent(
                    title = "deep_link_opened",
                    subtitle = "apptrace://promo?name=%E0%A6%86%E0%A6%AE%E0%A6%BF&utm=playstore",
                    meta = "DeepLink",
                    details = """{"uri":"apptrace://promo?name=%E0%A6%86%E0%A6%AE%E0%A6%BF&utm=playstore","decodedName":"আমি"}""",
                )
                true to "[SDK] Logged URL-encoded Bengali deep link event"
            }
            "sdk_listener" -> {
                var listenerFired = false
                AppTrace.setOnCrashListener { _, event ->
                    if (!listenerFired) {
                        listenerFired = true
                        AppTrace.logEvent(
                            title = "CrashListenerCallback",
                            subtitle = "Listener received ${event.title.take(n = 60)}",
                            meta = "SDK Hook",
                        )
                    }
                }
                AppTrace.logCrash(
                    throwable = RuntimeException("Crash listener verification hook (safe)"),
                    subtitle = "Triggered via SDK showcase",
                    meta = "Listener Test",
                )
                AppTrace.setOnCrashListener(null)
                val status = if (listenerFired) "callback fired" else "logged"
                true to "[SDK] Verified setOnCrashListener ($status)"
            }
            "sdk_prune" -> {
                AppTrace.pruneExpiredLogs()
                true to "[SDK] Ran AppTrace.pruneExpiredLogs()"
            }
            "sdk_notify" -> {
                AppTrace.refreshNotification()
                true to "[SDK] Ran AppTrace.refreshNotification()"
            }
            else -> true to "[SDK] Ran ${spec.title}"
        }
    }
}
