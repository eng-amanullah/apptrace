package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/**
 * Extended metadata layered on top of AppTrace's shared [com.apptrace.domain.model.MockRule]
 * so WebView mocking supports priority, query/header matching, offline simulation,
 * sequential responses, and hit tracking without duplicating the core mock engine.
 */
@Serializable
data class WebViewMockRuleMeta(
    val ruleId: String,
    val priority: Int = 100,
    val queryContains: String = "",
    val requiredHeaderKey: String = "",
    val requiredHeaderValue: String = "",
    val simulateOffline: Boolean = false,
    val simulateTimeout: Boolean = false,
    val scenarioTag: String = "",
    val hitCount: Int = 0,
    val lastHitMs: Long? = null,
    val sequentialBodies: List<String> = emptyList(),
)
