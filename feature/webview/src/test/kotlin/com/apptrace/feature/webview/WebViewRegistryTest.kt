package com.apptrace.feature.webview

import com.apptrace.feature.webview.engine.WebViewRegistry
import com.apptrace.feature.webview.model.WebViewConsoleLevel
import com.apptrace.feature.webview.model.WebViewNetworkEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

/**
 * Unit tests for telemetry tracking and session lifecycle in [WebViewRegistry].
 */
class WebViewRegistryTest {

    @Before
    fun setUp() {
        WebViewRegistry.clearTelemetry()
        WebViewRegistry.setCaptureEnabled(true)
    }

    @Test
    fun setCaptureEnabled_togglesTelemetryCapture() {
        assertTrue(WebViewRegistry.captureEnabled.value)

        WebViewRegistry.recordConsole("s1", WebViewConsoleLevel.INFO, "Test message")
        assertEquals(1, WebViewRegistry.consoleEntries.value.size)

        WebViewRegistry.setCaptureEnabled(false)
        assertFalse(WebViewRegistry.captureEnabled.value)

        WebViewRegistry.recordConsole("s1", WebViewConsoleLevel.INFO, "Ignored message")
        assertEquals(1, WebViewRegistry.consoleEntries.value.size)
    }

    @Test
    fun recordConsole_recordsAndLimitsCapacity() {
        repeat(600) { idx ->
            WebViewRegistry.recordConsole("s1", WebViewConsoleLevel.INFO, "Msg #$idx")
        }
        assertTrue(WebViewRegistry.consoleEntries.value.size <= 500)
    }

    @Test
    fun recordNetwork_recordsNetworkEvents() {
        val event = WebViewNetworkEvent(
            id = UUID.randomUUID().toString(),
            sessionId = "s1",
            method = "GET",
            url = "https://api.test.com/data",
            statusCode = 200,
        )
        WebViewRegistry.recordNetwork(event)

        assertEquals(1, WebViewRegistry.networkEvents.value.size)
        assertEquals("https://api.test.com/data", WebViewRegistry.networkEvents.value.first().url)
    }

    @Test
    fun clearTelemetry_clearsAllListsAndMaps() {
        WebViewRegistry.recordConsole("s1", WebViewConsoleLevel.ERROR, "Fatal err")
        WebViewRegistry.recordNetwork(
            WebViewNetworkEvent(
                id = "n1",
                sessionId = "s1",
                method = "POST",
                url = "https://test.com",
            ),
        )
        WebViewRegistry.recordNavigation("s1", "PAGE_STARTED", "https://test.com")
        WebViewRegistry.recordPermission("s1", "https://test.com", listOf("CAMERA"), "ALLOWED")

        WebViewRegistry.clearTelemetry()

        assertTrue(WebViewRegistry.consoleEntries.value.isEmpty())
        assertTrue(WebViewRegistry.networkEvents.value.isEmpty())
        assertTrue(WebViewRegistry.navigationEvents.value.isEmpty())
        assertTrue(WebViewRegistry.permissionEvents.value.isEmpty())
    }
}
