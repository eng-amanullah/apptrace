package com.apptrace.feature.recomposition.tracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecompositionTrackerTest {
    private var visitId = "visit"

    @Before
    fun setUp() {
        RecompositionTracker.clear()
        visitId = "visit-${System.nanoTime()}"
        RecompositionTracker.startVisit(visitId, startedAtMillis = 10L)
        RecompositionTracker.clearHistory()
    }

    @Test
    fun record_ignoresBlankNamesAndTrimsWhitespace() {
        RecompositionTracker.record(name = "")
        RecompositionTracker.record(name = "   ")
        RecompositionTracker.record(name = "  ProductCard  ", tag = "  Home  ")

        val entries = RecompositionTracker.entries.value
        assertEquals(1, entries.size)
        assertEquals("ProductCard", entries.first().name)
        assertEquals("Home", entries.first().tag)
        assertEquals(1, entries.first().count)
        assertEquals(RecompositionStability.STABLE, entries.first().stability)
    }

    @Test
    fun record_rapidBurstMarksComposableUnstableAndPreservesChronologicalOrder() {
        RecompositionTracker.record(name = "StaticHeader", tag = "Top")
        repeat(times = 25) { RecompositionTracker.record(name = "HotList", tag = "Feed") }

        val entries = RecompositionTracker.entries.value
        assertEquals(2, entries.size)
        assertEquals("StaticHeader", entries[0].name)
        assertEquals("HotList", entries[1].name)
        assertEquals(25, entries[1].count)
        assertEquals(RecompositionStability.UNSTABLE, entries[1].stability)
        assertTrue(entries[1].ratePerSecond >= 5f)
    }

    @Test
    fun finishVisitStoresHistorySnapshotAndClearResetsLiveEntries() {
        RecompositionTracker.record("HomeScreen")
        val snapshot = RecompositionTracker.finishVisit(visitId, endedAtMillis = 20L)!!
        assertEquals("HomeScreen", snapshot.entries.first().name)
        assertEquals(1, RecompositionTracker.history.value.size)

        RecompositionTracker.clear()
        assertTrue(RecompositionTracker.entries.value.isEmpty())
        assertEquals(1, RecompositionTracker.history.value.size)
    }

    @Test
    fun recordAccumulatesContinuouslyAcrossNavigation() {
        RecompositionTracker.record("BackgroundScreen")
        assertEquals(1, RecompositionTracker.entries.value.size)
        assertEquals("BackgroundScreen", RecompositionTracker.entries.value.first().name)
    }
}
