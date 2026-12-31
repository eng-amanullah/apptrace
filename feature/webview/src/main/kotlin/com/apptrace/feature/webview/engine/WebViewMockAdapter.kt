package com.apptrace.feature.webview.engine

import android.net.Uri
import android.webkit.WebResourceResponse
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.feature.webview.model.WebViewMockExecution
import com.apptrace.feature.webview.model.WebViewMockRuleMeta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.ByteArrayInputStream
import java.util.Locale
import java.util.UUID

/** Resolved mock decision for a single intercepted WebView request. */
data class WebViewMockResolution(
    val rule: MockRule,
    val meta: WebViewMockRuleMeta,
    val resolvedBody: String,
    val statusCode: Int,
    val outcome: String,
    val simulateOffline: Boolean,
    val simulateTimeout: Boolean,
)

/**
 * Adapter layered directly on top of AppTrace's shared [MockRuleRepository].
 * Reuses existing [MockRule] persistence and matching while adding WebView-specific
 * metadata (priority, query/header matching, offline/timeout flags, sequential bodies,
 * hit counts, and bounded execution history).
 */
class WebViewMockAdapter(
    private val mockRuleRepository: MockRuleRepository,
) {
    private val _ruleMeta = MutableStateFlow<Map<String, WebViewMockRuleMeta>>(value = emptyMap())
    val ruleMeta: StateFlow<Map<String, WebViewMockRuleMeta>> = _ruleMeta.asStateFlow()

    private val _history = MutableStateFlow<List<WebViewMockExecution>>(value = emptyList())
    val history: StateFlow<List<WebViewMockExecution>> = _history.asStateFlow()

    private val _activeScenarioTag = MutableStateFlow<String?>(value = null)
    val activeScenarioTag: StateFlow<String?> = _activeScenarioTag.asStateFlow()

    val rules: StateFlow<List<MockRule>> get() = mockRuleRepository.rules

    /** Sets an optional active scenario tag; rules with another non-blank tag are skipped. */
    fun setActiveScenario(tag: String?) {
        _activeScenarioTag.value = tag?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Saves or updates a shared [MockRule] alongside optional WebView [meta]. */
    fun saveRule(rule: MockRule, meta: WebViewMockRuleMeta? = null) {
        mockRuleRepository.add(rule = rule)
        if (meta != null) {
            _ruleMeta.update { current -> current + (rule.id to meta.copy(ruleId = rule.id)) }
        }
    }

    fun toggleRule(ruleId: String) = mockRuleRepository.toggle(id = ruleId)

    fun removeRule(ruleId: String) {
        mockRuleRepository.remove(id = ruleId)
        _ruleMeta.update { current -> current - ruleId }
    }

    fun clearHistory() {
        _history.value = emptyList()
    }

    /**
     * Evaluates all enabled [MockRule]s sorted by ascending [WebViewMockRuleMeta.priority].
     * Records hit counts and bounded execution history when a rule matches.
     */
    fun matchRequest(
        sessionId: String,
        method: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): WebViewMockResolution? {
        val activeTag = _activeScenarioTag.value
        val candidates = mockRuleRepository.rules.value
            .filter { it.enabled }
            .map { rule ->
                val meta = _ruleMeta.value[rule.id] ?: WebViewMockRuleMeta(ruleId = rule.id)
                rule to meta
            }
            .sortedBy { (_, meta) -> meta.priority }

        for ((rule, meta) in candidates) {
            if (!rule.matches(requestMethod = method, requestUrl = url)) continue
            if (meta.scenarioTag.isNotBlank() && activeTag != null &&
                !meta.scenarioTag.equalsIgnoreCase(other = activeTag)
            ) {
                continue
            }
            if (meta.queryContains.isNotBlank() && !url.containsIgnoreCase(other = meta.queryContains)) {
                continue
            }
            if (meta.requiredHeaderKey.isNotBlank()) {
                val actual = headers.entries.firstOrNull { (k, _) ->
                    k.equalsIgnoreCase(other = meta.requiredHeaderKey)
                }?.value ?: continue
                if (meta.requiredHeaderValue.isNotBlank() &&
                    !actual.containsIgnoreCase(other = meta.requiredHeaderValue)
                ) {
                    continue
                }
            }

            val nextHitCount = meta.hitCount + 1
            val updatedMeta = meta.copy(
                hitCount = nextHitCount,
                lastHitMs = System.currentTimeMillis(),
            )
            _ruleMeta.update { current -> current + (rule.id to updatedMeta) }

            val resolvedBody = if (meta.sequentialBodies.isNotEmpty()) {
                meta.sequentialBodies[(nextHitCount - 1) % meta.sequentialBodies.size]
            } else {
                rule.responseBody
            }

            val outcome = when {
                meta.simulateOffline -> "SIMULATED_OFFLINE"
                meta.simulateTimeout -> "SIMULATED_TIMEOUT"
                else -> "MOCKED"
            }
            val effectiveStatus = when {
                meta.simulateOffline -> 503
                meta.simulateTimeout -> 504
                else -> rule.statusCode
            }

            recordExecution(
                WebViewMockExecution(
                    id = UUID.randomUUID().toString(),
                    sessionId = sessionId,
                    ruleId = rule.id,
                    method = method.uppercase(Locale.US),
                    url = url,
                    statusCode = effectiveStatus,
                    outcome = outcome,
                    delayMs = rule.delayMs,
                ),
            )

            return WebViewMockResolution(
                rule = rule,
                meta = updatedMeta,
                resolvedBody = resolvedBody,
                statusCode = effectiveStatus,
                outcome = outcome,
                simulateOffline = meta.simulateOffline,
                simulateTimeout = meta.simulateTimeout,
            )
        }
        return null
    }

    /** Converts a [WebViewMockResolution] into an Android [WebResourceResponse]. */
    fun toWebResourceResponse(resolution: WebViewMockResolution): WebResourceResponse {
        val delayMs = resolution.rule.delayMs.coerceIn(0L, 15_000L)
        if (delayMs > 0L) {
            runCatching { Thread.sleep(delayMs) }
        }
        val contentType = resolution.rule.responseHeaders.entries
            .firstOrNull { (k, _) -> k.equalsIgnoreCase(other = AppTraceConstants.HEADER_CONTENT_TYPE) }
            ?.value
            ?: AppTraceConstants.MIME_JSON
        val mime = contentType.substringBefore(';').trim().ifBlank { AppTraceConstants.MIME_JSON }
        val bodyBytes = when {
            resolution.simulateOffline -> """{"error":"Simulated offline by App Trace"}""".toByteArray(Charsets.UTF_8)
            resolution.simulateTimeout -> """{"error":"Simulated timeout by App Trace"}""".toByteArray(Charsets.UTF_8)
            else -> resolution.resolvedBody.toByteArray(Charsets.UTF_8)
        }
        val responseHeaders = resolution.rule.responseHeaders.toMutableMap().apply {
            putIfAbsent("Access-Control-Allow-Origin", "*")
            putIfAbsent("X-AppTrace-Mock", resolution.outcome)
        }
        val reasonPhrase = reasonPhraseFor(statusCode = resolution.statusCode)
        return WebResourceResponse(
            mime,
            "UTF-8",
            resolution.statusCode.coerceIn(100, 599),
            reasonPhrase,
            responseHeaders,
            ByteArrayInputStream(bodyBytes),
        )
    }

    /** Convenience helper for building a rule directly from a captured WebView URL. */
    fun createRuleFromUrl(url: String, method: String = AppTraceConstants.HTTP_METHOD_GET): MockRule {
        val path = runCatching { java.net.URI(url).rawPath }.getOrNull()
            ?.ifBlank { null }
            ?: runCatching { Uri.parse(url).encodedPath }.getOrNull().orEmpty().ifBlank { url }
        return MockRule(
            id = UUID.randomUUID().toString(),
            method = method.uppercase(Locale.US),
            pathPattern = path,
            statusCode = AppTraceConstants.DEFAULT_MOCK_STATUS_CODE,
            responseBody = """{"mocked":true,"source":"apptrace-webview"}""",
        )
    }

    private fun recordExecution(execution: WebViewMockExecution) {
        _history.update { current ->
            (listOf(execution) + current).take(AppTraceConstants.WEBVIEW_MAX_MOCK_HISTORY)
        }
    }

    private fun reasonPhraseFor(statusCode: Int): String = when (statusCode) {
        200 -> "OK"
        201 -> "Created"
        204 -> "No Content"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        404 -> "Not Found"
        429 -> "Too Many Requests"
        500 -> "Internal Server Error"
        503 -> "Service Unavailable"
        504 -> "Gateway Timeout"
        else -> "Mock"
    }
}
