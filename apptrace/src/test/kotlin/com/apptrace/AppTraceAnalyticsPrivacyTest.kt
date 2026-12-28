package com.apptrace

import com.apptrace.core.config.AnalyticsIntegrations
import com.apptrace.core.config.AppTraceConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppTraceAnalyticsPrivacyTest {

    @Before
    fun setUp() {
        AppTrace.shutdown(clearData = true)
    }

    @After
    fun tearDown() {
        AppTrace.shutdown(clearData = true)
    }

    @Test
    fun analyticsAutoCaptureIsDisabledByDefault() {
        // AppTraceConfig() defaults to analyticsAutoCaptureEnabled = false
        AppTrace.container.eventRepository.clear()
        AppTrace.logEvent(
            title = "user_signup",
            subtitle = """{"email":"test@example.com"}""",
            meta = AnalyticsIntegrations.FIREBASE,
        )

        assertTrue(
            "Auto-captured analytics events must be ignored when analyticsAutoCaptureEnabled is false",
            AppTrace.container.eventRepository.events.value.isEmpty(),
        )

        // Custom non-analytics events should still be logged
        AppTrace.logEvent(
            title = "custom_event",
            subtitle = "info",
            meta = "CustomApp",
        )
        assertEquals(1, AppTrace.container.eventRepository.events.value.size)
        assertEquals("custom_event", AppTrace.container.eventRepository.events.value.first().title)
    }

    @Test
    fun eventPayloadIsRedactedAndBounded() {
        val config = AppTraceConfig(
            redactedJsonFields = setOf("password", "token"),
            maxEventPayloadLength = 50,
        )

        val rawPayload = """{"password":"super-secret","token":"abc12345","normal":"hello"}"""
        val sanitized = config.sanitizeAnalyticsPayload(rawPayload)

        assertTrue("Sensitive key 'password' must be redacted", sanitized?.contains("••••••") == true)
        assertFalse("Raw password must not be present", sanitized?.contains("super-secret") == true)
        assertTrue("Long payload must be truncated", sanitized?.contains("truncated") == true)
    }
}
