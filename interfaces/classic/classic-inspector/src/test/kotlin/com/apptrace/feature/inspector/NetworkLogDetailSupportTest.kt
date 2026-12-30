package com.apptrace.feature.inspector

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.inspector.utils.buildNetworkCurlText
import com.apptrace.feature.inspector.utils.buildNetworkShareText
import com.apptrace.feature.inspector.utils.redactNetworkLogHeaders
import com.apptrace.feature.inspector.utils.stripEndpointQuery
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying shared Classic & Simple network detail business logic.
 */
class NetworkLogDetailSupportTest {

    private fun sampleLog(
        responseBody: String? = """{"ok":true}""",
    ) = NetworkLog(
        id = "net_1",
        method = "POST",
        url = "https://api.example.com/v1/orders?page=2&sort=desc",
        requestTimeMillis = 1_000L,
        statusCode = 200,
        requestHeaders = mapOf(
            "Authorization" to "Bearer secret",
            "X-Custom-Secret" to "top-secret",
            "Content-Type" to "application/json",
        ),
        responseHeaders = mapOf(
            "Set-Cookie" to "sid=123",
            "X-Custom-Secret" to "resp-secret",
            "Cache-Control" to "no-store",
        ),
        responseBody = responseBody,
    )

    @Test
    fun redactNetworkLogHeadersRespectsCustomRedactedHeadersSet() {
        val redacted = redactNetworkLogHeaders(
            log = sampleLog(),
            redactSensitiveHeaders = true,
            redactedHeaders = setOf("x-custom-secret"),
        )
        assertEquals(AppTraceConstants.REDACTED_PLACEHOLDER, redacted.requestHeaders["X-Custom-Secret"])
        assertEquals(AppTraceConstants.REDACTED_PLACEHOLDER, redacted.responseHeaders["X-Custom-Secret"])
        assertEquals("Bearer secret", redacted.requestHeaders["Authorization"])
        assertEquals("sid=123", redacted.responseHeaders["Set-Cookie"])
        assertEquals("application/json", redacted.requestHeaders["Content-Type"])
    }

    @Test
    fun redactNetworkLogHeadersLeavesHeadersUntouchedWhenDisabledOrEmpty() {
        val raw = sampleLog()
        val disabled = redactNetworkLogHeaders(
            log = raw,
            redactSensitiveHeaders = false,
            redactedHeaders = AppTraceConstants.DEFAULT_REDACTED_HEADERS,
        )
        assertEquals(raw.requestHeaders, disabled.requestHeaders)
        assertEquals(raw.responseHeaders, disabled.responseHeaders)

        val emptySet = redactNetworkLogHeaders(
            log = raw,
            redactSensitiveHeaders = true,
            redactedHeaders = emptySet(),
        )
        assertEquals(raw.requestHeaders, emptySet.requestHeaders)
    }

    @Test
    fun stripEndpointQueryRemovesQueryParameters() {
        val log = sampleLog()
        assertEquals("/v1/orders", stripEndpointQuery(log = log))
    }

    @Test
    fun buildShareAndCurlTextHandleLargeJsonOffMainThread() = runTest {
        val repeated = """{"id":1,"name":"AppTrace","payload":"abcdefghijklmnopqrstuvwxyz0123456789"}"""
        val count = (AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS / repeated.length) + 200
        val largeJson = "[" + List(size = count) { repeated }.joinToString(separator = ",") + "]"
        assertTrue(largeJson.length > AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS)

        val log = sampleLog(responseBody = largeJson)
        val shareText = buildNetworkShareText(log = log)
        val curlText = buildNetworkCurlText(log = log)

        assertTrue(shareText.contains("POST"))
        assertTrue(shareText.contains("/v1/orders"))
        assertTrue(curlText.contains("curl"))
        assertTrue(curlText.contains("https://api.example.com/v1/orders"))
    }
}
