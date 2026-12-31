package com.apptrace.feature.webview

import com.apptrace.feature.webview.engine.WebViewConsoleParser
import com.apptrace.feature.webview.model.WebViewStorageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests covering pure parsing logic in [WebViewConsoleParser].
 */
class WebViewConsoleParserTest {

    @Test
    fun unquoteJsString_handlesNullAndQuotes() {
        assertEquals("", WebViewConsoleParser.unquoteJsString(null))
        assertEquals("", WebViewConsoleParser.unquoteJsString("null"))
        assertEquals("hello", WebViewConsoleParser.unquoteJsString("\"hello\""))
        assertEquals("plain text", WebViewConsoleParser.unquoteJsString("plain text"))
    }

    @Test
    fun parseDomNodes_parsesValidJson() {
        val json = """[{"tag":"div","depth":1,"domId":"main","className":"container","text":"Content"}]"""
        val nodes = WebViewConsoleParser.parseDomNodes(json)
        assertEquals(1, nodes.size)
        assertEquals("div", nodes[0].tag)
        assertEquals(1, nodes[0].depth)
        assertEquals("main", nodes[0].domId)
        assertEquals("container", nodes[0].className)
        assertEquals("Content", nodes[0].textPreview)
    }

    @Test
    fun parseDomNodes_returnsEmptyOnInvalidOrEmptyInput() {
        assertTrue(WebViewConsoleParser.parseDomNodes("").isEmpty())
        assertTrue(WebViewConsoleParser.parseDomNodes("invalid json").isEmpty())
    }

    @Test
    fun parseStorageEntries_parsesLocalStorageAndSessionStorage() {
        val json = """{"origin":"https://example.com","local":[{"key":"user","value":"123"}],"session":[{"key":"token","value":"abc"}]}"""
        val entries = WebViewConsoleParser.parseStorageEntries("session1", json)
        assertEquals(2, entries.size)

        val local = entries.first { it.type == WebViewStorageType.LOCAL_STORAGE }
        assertEquals("user", local.key)
        assertEquals("123", local.value)
        assertEquals("https://example.com", local.origin)

        val session = entries.first { it.type == WebViewStorageType.SESSION_STORAGE }
        assertEquals("token", session.key)
        assertEquals("abc", session.value)
    }

    @Test
    fun parsePerformanceMetrics_calculatesJvmMemoryAndParsesJson() {
        val json = """{"ttfbMs":50,"domContentLoadedMs":120,"pageLoadMs":300,"resourceCount":15}"""
        val metrics = WebViewConsoleParser.parsePerformanceMetrics("session1", "https://example.com", 2, json)
        assertEquals("session1", metrics.sessionId)
        assertEquals("https://example.com", metrics.url)
        assertEquals(50L, metrics.ttfbMs)
        assertEquals(120L, metrics.domContentLoadedMs)
        assertEquals(300L, metrics.pageLoadMs)
        assertEquals(15, metrics.resourceCount)
        assertEquals(2, metrics.errorCount)
        assertTrue(metrics.jvmUsedMb > 0.0)
    }

    @Test
    fun parseHookedNetworkLog_parsesPrefixedConsoleLogs() {
        val validLog = "__APPTRACE_WV_NET__:{\"source\":\"fetch\",\"method\":\"GET\",\"url\":\"https://api.com/data\",\"status\":200,\"durationMs\":42}"
        val netEvent = WebViewConsoleParser.parseHookedNetworkLog("session1", validLog)
        assertNotNull(netEvent)
        assertEquals("GET", netEvent?.method)
        assertEquals("https://api.com/data", netEvent?.url)
        assertEquals(200, netEvent?.statusCode)
        assertEquals(42L, netEvent?.durationMs)

        val invalidLog = "Regular console message"
        assertNull(WebViewConsoleParser.parseHookedNetworkLog("session1", invalidLog))
    }
}
