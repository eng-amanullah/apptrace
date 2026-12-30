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
    fun analyticsAutoCaptureIsEnabledByDefault() {
        assertTrue(
            "AppTraceConfig should enable analytics auto-capture by default for zero-config debug tracing",
            AppTraceConfig().analyticsAutoCaptureEnabled,
        )

        AppTrace.container.eventRepository.clear()
        AppTrace.logEvent(
            title = "checkout_tap",
            subtitle = """{"plan":"pro"}""",
            meta = AnalyticsIntegrations.MIXPANEL,
        )

        val events = AppTrace.container.eventRepository.events.value
        assertEquals(1, events.size)
        assertEquals("checkout_tap", events.first().title)
        assertEquals(AnalyticsIntegrations.MIXPANEL, events.first().meta)
    }

    @Test
    fun analyticsAutoCaptureCanBeDisabledViaConfig() {
        val field = AppTrace::class.java.getDeclaredField("config").apply { isAccessible = true }
        val previous = field.get(AppTrace)
        try {
            field.set(AppTrace, AppTraceConfig(analyticsAutoCaptureEnabled = false))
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
        } finally {
            field.set(AppTrace, previous)
        }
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
