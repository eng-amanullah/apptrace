package com.apptrace.leaks

import com.apptrace.leaks.utils.LeakReport
import com.apptrace.leaks.utils.LeakWatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeakWatcherTest {
    @Test
    fun pluginExposesExpectedMetadataAndCloseKeepsHistory() {
        val plugin = LeaksPlugin()
        assertEquals("leaks", plugin.key)
        assertEquals("Leaks", plugin.label)
        assertEquals("apptrace", plugin.artifactId)

        LeakWatcher.startVisit("plugin-test")
        plugin.onVisitEnded("plugin-test")
        assertTrue(LeakWatcher.history.value.any { it.visitId == "plugin-test" })
    }

    @Test
    fun lateReportIsAttributedToOriginalCompletedVisit() {
        LeakWatcher.clearHistory()
        LeakWatcher.startVisit("older", startedAtMillis = 10L)
        val retained = Any()
        LeakWatcher.watch(target = retained, reason = "unit-test")
        val before = LeakWatcher.watchingCount.value
        LeakWatcher.finishVisit("older", endedAtMillis = 20L)

        LeakWatcher.startVisit("newer", startedAtMillis = 30L)
        LeakWatcher.appendReport(
            LeakReport(
                id = 77L,
                className = "Example",
                reason = "retained",
                retainedMillis = 7_000L,
                detectedAtMillis = 8_000L,
                heapUsedMb = 20L,
                visitId = "older",
            ),
        )

        assertEquals(before, LeakWatcher.watchingCount.value)
        assertEquals(77L, LeakWatcher.history.value.first { it.visitId == "older" }.reports.single().id)
        assertTrue(LeakWatcher.leaks.value.isEmpty())
    }

    @Test
    fun watchIncrementsWatchingCount() {
        val before = LeakWatcher.watchingCount.value
        val retained = Any()
        LeakWatcher.watch(target = retained, reason = "unit-test")
        assertTrue(LeakWatcher.watchingCount.value >= before + 1)
    }
}
