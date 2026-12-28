package com.apptrace.feature.lifecycle

import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LifecyclePluginTest {
    private val visitId = "lifecycle-${System.identityHashCode(this)}"

    @Before
    fun setUp() {
        ActivityLifecycleTracker.clearHistory()
        ActivityLifecycleTracker.startVisit(visitId, startedAtMillis = 10L)
    }

    @Test
    fun pluginMetadataMatchesExpectedSpec() {
        val plugin = LifecyclePlugin()
        assertEquals("lifecycle", plugin.key)
        assertEquals("Lifecycle", plugin.label)
        assertTrue(plugin.supportsSearch)
        assertTrue(plugin.supportsClear)
    }

    @Test
    fun recordScreenCapturesComposeScreenWithScreenKindAndVisit() {
        ActivityLifecycleTracker.recordScreen(
            name = "com.example.ui.HomeScreen",
            event = "resumed",
            durationMs = 120L,
        )
        val entry = ActivityLifecycleTracker.entries.value.first()
        assertEquals("HomeScreen", entry.activityName)
        assertEquals("com.example.ui.HomeScreen", entry.fullName)
        assertEquals("RESUMED", entry.event)
        assertEquals(120L, entry.durationMs)
        assertEquals(LifecycleEventEntry.KIND_SCREEN, entry.kind)
        assertEquals(visitId, entry.visitId)
    }

    @Test
    fun finishingVisitKeepsSnapshotAndDropsEventsOutsideNextVisit() {
        ActivityLifecycleTracker.recordScreen("FirstScreen")
        val completed = ActivityLifecycleTracker.finishVisit(visitId, endedAtMillis = 50L)!!
        ActivityLifecycleTracker.recordScreen("BetweenVisits")
        ActivityLifecycleTracker.startVisit("next", startedAtMillis = 60L)
        ActivityLifecycleTracker.recordScreen("SecondScreen")

        assertEquals(listOf("FirstScreen"), completed.entries.map { it.activityName })
        assertTrue(ActivityLifecycleTracker.history.value.any { it.visitId == visitId })
        assertEquals(listOf("SecondScreen"), ActivityLifecycleTracker.entries.value.map { it.activityName })
        assertFalse(ActivityLifecycleTracker.entries.value.any { it.activityName == "BetweenVisits" })
    }

    @Test
    fun completedVisitEventsAreChronological() {
        ActivityLifecycleTracker.recordScreen("Second", timestampMillis = 20L)
        ActivityLifecycleTracker.recordScreen("First", timestampMillis = 10L)
        val snapshot = ActivityLifecycleTracker.finishVisit(visitId, endedAtMillis = 30L)!!

        assertEquals(listOf("First", "Second"), snapshot.entries.map { it.activityName })
        assertEquals(listOf(10L, 20L), snapshot.entries.map { it.timestampMillis })
    }

    @Test
    fun eventBufferRemainsCappedAtTwoHundred() {
        repeat(250) { ActivityLifecycleTracker.recordScreen("Screen$it") }

        assertEquals(ActivityLifecycleTracker.MAX_ENTRIES, ActivityLifecycleTracker.entries.value.size)
        assertEquals("Screen249", ActivityLifecycleTracker.entries.value.first().activityName)
    }
}
