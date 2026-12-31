package com.apptrace.feature.curl.util

import com.apptrace.core.network.NetworkReplayResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurlResponseFormatterTest {

    @Test
    fun formatBody_handlesPlainEmptyInvalidAndOversizeText() {
        assertEquals("", CurlResponseFormatter.formatBody(raw = ""))
        assertEquals("plain ok", CurlResponseFormatter.formatBody(raw = "plain ok"))
        assertEquals("{bad json", CurlResponseFormatter.formatBody(raw = "{bad json"))
        val oversized = "{\"a\":\"" + "x".repeat(50_010) + "\"}"
        assertEquals(oversized, CurlResponseFormatter.formatBody(raw = oversized))
    }

    @Test
    fun toCopyText_formatsStatusHeadersAndBody() {
        val result = NetworkReplayResult(
            statusCode = 200,
            statusMessage = "OK",
            durationMs = 123L,
            responseHeaders = mapOf("Content-Type" to "application/json"),
            responseBody = """{"ok":true}""",
            responseBytes = 11L,
        )

        val copied = CurlResponseFormatter.toCopyText(result = result)
        assertTrue(copied.contains("HTTP 200 OK (123ms)"))
        assertTrue(copied.contains("Content-Type: application/json"))
        assertTrue(copied.contains("ok"))
    }

    @Test
    fun toCopyText_returnsErrorSummaryOnFailure() {
        val result = NetworkReplayResult(
            durationMs = 50L,
            error = "timeout",
        )
        assertEquals("Replay failed: timeout", CurlResponseFormatter.toCopyText(result = result))
    }

    @Test
    fun toCopyTextForTab_copiesOnlySelectedTabContent() {
        val result = NetworkReplayResult(
            statusCode = 200,
            statusMessage = "OK",
            durationMs = 123L,
            responseHeaders = mapOf(
                "Content-Type" to "application/json",
                "X-Trace" to "abc",
            ),
            responseBody = """{"ok":true}""",
            responseBytes = 11L,
        )

        val bodyOnly = CurlResponseFormatter.toCopyTextForTab(result = result, tabIndex = 0)
        assertTrue(bodyOnly.contains("\"ok\""))
        assertTrue(bodyOnly.contains("true"))
        assertTrue(!bodyOnly.contains("Content-Type"))
        assertTrue(!bodyOnly.contains("HTTP 200"))

        val headersOnly = CurlResponseFormatter.toCopyTextForTab(result = result, tabIndex = 1)
        assertEquals("Content-Type: application/json\nX-Trace: abc", headersOnly)
        assertTrue(!headersOnly.contains("\"ok\""))
        assertTrue(!headersOnly.contains("HTTP 200"))

        val errorResult = NetworkReplayResult(durationMs = 50L, error = "timeout")
        assertEquals(
            "Replay failed: timeout",
            CurlResponseFormatter.toCopyTextForTab(result = errorResult, tabIndex = 1),
        )
    }
}
