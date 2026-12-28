package com.apptrace.feature.recomposition.tracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecompositionTrackerTest {
    private var visitId = "visit"

    @Before
    fun setUp() {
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
    fun record_rapidBurstMarksComposableUnstableAndSortsFirst() {
        RecompositionTracker.record(name = "StaticHeader", tag = "Top")
        repeat(times = 25) { RecompositionTracker.record(name = "HotList", tag = "Feed") }

        val entries = RecompositionTracker.entries.value
        assertEquals(2, entries.size)
        assertEquals("HotList", entries[0].name)
        assertEquals(25, entries[0].count)
        assertEquals(RecompositionStability.UNSTABLE, entries[0].stability)
        assertTrue(entries[0].ratePerSecond >= 5f)
        assertEquals("StaticHeader", entries[1].name)
    }

    @Test
    fun newVisitStartsFreshAndCompletedCountsDoNotChange() {
        RecompositionTracker.record("HomeScreen")
        val previous = RecompositionTracker.finishVisit(visitId, endedAtMillis = 20L)!!
        val countBefore = previous.entries.single().count

        RecompositionTracker.startVisit("next", startedAtMillis = 30L)
        RecompositionTracker.record("DetailsScreen")

        assertEquals(1, RecompositionTracker.entries.value.single().count)
        assertEquals("DetailsScreen", RecompositionTracker.entries.value.single().name)
        assertEquals(countBefore, RecompositionTracker.history.value.single().entries.single().count)
    }

    @Test
    fun recordIsIgnoredOutsideAnActiveVisit() {
        RecompositionTracker.finishVisit(visitId, endedAtMillis = 20L)
        RecompositionTracker.record("BackgroundScreen")
        assertTrue(RecompositionTracker.entries.value.isEmpty())
    }

    @Test
    fun clearRemovesLiveEntriesButKeepsVisitOpen() {
        RecompositionTracker.record("CardA")
        RecompositionTracker.clear()
        RecompositionTracker.record("CardB")

        assertEquals(listOf("CardB"), RecompositionTracker.entries.value.map { it.name })
    }
}
