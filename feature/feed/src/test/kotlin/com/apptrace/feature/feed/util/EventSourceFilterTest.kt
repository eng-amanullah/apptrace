package com.apptrace.feature.feed.util

import com.apptrace.core.config.AnalyticsIntegrations
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventSourceFilterTest {

    @Test
    fun eventMatchesSourceMatchesProviderNamesCorrectly() {
        val event = TraceEvent(
            id = "1",
            type = TraceEventType.EVENT,
            title = "purchase",
            meta = "Mixpanel",
            timestampMillis = 1L,
        )
        assertTrue(eventMatchesSource(event = event, source = "ALL"))
        assertTrue(eventMatchesSource(event = event, source = "Mixpanel"))
        assertFalse(eventMatchesSource(event = event, source = "Firebase"))
    }

    @Test
    fun normalizeEventSourceDetectsAllSupportedTrackersAndCustomNames() {
        assertEquals(AnalyticsIntegrations.MIXPANEL, normalizeEventSource("mixpanel_sdk"))
        assertEquals(AnalyticsIntegrations.FIREBASE, normalizeEventSource("Firebase"))
        assertEquals(AnalyticsIntegrations.FIREBASE, normalizeEventSource("firebase_analytics"))
        assertEquals(EVENT_SOURCE_CRASHLYTICS, normalizeEventSource("Firebase Crashlytics"))
        assertEquals(AnalyticsIntegrations.AMPLITUDE, normalizeEventSource("Amplitude Analytics"))
        assertEquals(AnalyticsIntegrations.SEGMENT, normalizeEventSource("segment"))
        assertEquals(AnalyticsIntegrations.APPSFLYER, normalizeEventSource("AppsFlyer SDK"))
        assertEquals(AnalyticsIntegrations.CLEVERTAP, normalizeEventSource("clevertap"))
        assertEquals(AnalyticsIntegrations.BRAZE, normalizeEventSource("Appboy"))
        assertEquals(AnalyticsIntegrations.BRAZE, normalizeEventSource("braze"))
        assertEquals(AnalyticsIntegrations.MOENGAGE, normalizeEventSource("moengage"))
        assertEquals("PostHog", normalizeEventSource("  PostHog  "))
        assertEquals(EVENT_SOURCE_OTHER, normalizeEventSource("   "))
    }

    @Test
    fun crashlyticsDoesNotMatchFirebaseAnalytics() {
        val crashlyticsEvent = TraceEvent(
            id = "c1",
            type = TraceEventType.EVENT,
            title = "non_fatal",
            meta = "Firebase Crashlytics",
            timestampMillis = 1L,
        )
        assertTrue(eventMatchesSource(event = crashlyticsEvent, source = EVENT_SOURCE_CRASHLYTICS))
        assertFalse(eventMatchesSource(event = crashlyticsEvent, source = AnalyticsIntegrations.FIREBASE))
    }

    @Test
    fun buildEventSourcesIncludesAllProvidersAndDetectedCustomSourcesWithoutDuplicates() {
        val counts = linkedMapOf(
            AnalyticsIntegrations.FIREBASE to 2,
            AnalyticsIntegrations.MIXPANEL to 1,
            "PostHog" to 3,
        )
        val sources = buildEventSources(counts = counts)
        assertEquals(EVENT_SOURCE_ALL, sources.first())
        assertTrue(sources.containsAll(DEFAULT_EVENT_PROVIDERS))
        assertTrue(sources.contains("PostHog"))
        assertEquals(sources.size, sources.distinct().size)
    }

    @Test
    fun eventSourceCountsGroupsByMeta() {
        val events = listOf(
            TraceEvent(id = "1", type = TraceEventType.EVENT, title = "a", meta = "Firebase Analytics", timestampMillis = 1L),
            TraceEvent(id = "2", type = TraceEventType.EVENT, title = "b", meta = "Firebase Analytics", timestampMillis = 2L),
            TraceEvent(id = "3", type = TraceEventType.CRASH, title = "c", meta = "Main", timestampMillis = 3L),
        )
        val counts = eventSourceCounts(events = events)
        assertEquals(
            mapOf(
                "Firebase Analytics" to 2,
                "Main" to 1,
            ),
            counts,
        )
        assertTrue(hasMultipleEventSources(counts = counts))
    }

    @Test
    fun multipleSourcesReturnCountsAndEnableFilter() {
        val events = listOf(
            TraceEvent(id = "1", type = TraceEventType.EVENT, title = "screen_view", meta = "Firebase Analytics", timestampMillis = 1L),
            TraceEvent(id = "2", type = TraceEventType.EVENT, title = "checkout_tap", meta = "Mixpanel", timestampMillis = 2L),
            TraceEvent(id = "3", type = TraceEventType.EVENT, title = "purchase", meta = "Mixpanel", timestampMillis = 3L),
            TraceEvent(id = "4", type = TraceEventType.EVENT, title = "custom", meta = "", timestampMillis = 4L),
        )
        val counts = eventSourceCounts(events = events)
        assertEquals(
            mapOf(
                "Firebase Analytics" to 1,
                "Mixpanel" to 2,
                "Other" to 1,
            ),
            counts,
        )
        assertTrue(hasMultipleEventSources(counts = counts))
    }
}
