package com.apptrace.sample.model

/** Top-level tab categories in the AppTrace sample showcase app. */
enum class SampleCategory(
    val key: String,
    val baseLabel: String,
) {
    ALL(key = "all", baseLabel = "All"),
    NETWORK(key = "network", baseLabel = "Network"),
    CRASH(key = "crash", baseLabel = "Crash & ANR"),
    STORAGE(key = "storage", baseLabel = "Storage"),
    PERF(key = "perf", baseLabel = "Perf & Leaks"),
    WEBVIEW(key = "webview", baseLabel = "WebView & Logs"),
    SDK(key = "sdk", baseLabel = "SDK & Providers"),
}
