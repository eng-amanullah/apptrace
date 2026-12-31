package com.apptrace.sample.model

enum class SampleCategory(
    val key: String,
    val label: String,
) {
    ALL(key = "all", label = "All (25)"),
    NETWORK(key = "network", label = "Network (11)"),
    CRASH(key = "crash", label = "Crash & ANR (3)"),
    STORAGE(key = "storage", label = "Storage (6)"),
    PERF(key = "perf", label = "Perf & Leaks (4)"),
    WEBVIEW(key = "webview", label = "WebView & Logs (2)"),
    SDK(key = "sdk", label = "SDK & Auth (2)"),
}
