package com.apptrace.profiler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilerPluginTest {
    @Test
    fun pluginExposesExpectedMetadata() {
        val plugin = ProfilerPlugin()
        assertEquals("profiler", plugin.key)
        assertEquals("Profiler", plugin.label)
        assertEquals("apptrace", plugin.artifactId)
        assertTrue(plugin.description.isNotBlank())
    }

    @Test
    fun eachVisitResetsLiveCountersAndPreservesSummaryWithoutRawSamples() {
        ProfilerCollector.clearHistory()
        ProfilerCollector.startVisit("profiler-one", nowMillis = 10L)
        ProfilerCollector.onFrame(16L)
        ProfilerCollector.onFrame(35L)
        ProfilerCollector.sampleMemory(100L, 512L, 40L, 8)
        val first = ProfilerCollector.finishVisit("profiler-one", nowMillis = 20L)!!

        ProfilerCollector.startVisit("profiler-two", nowMillis = 30L)
        assertEquals(0L, ProfilerCollector.live.value.totalFrames)
        ProfilerCollector.onFrame(15L)
        val second = ProfilerCollector.finishVisit("profiler-two", nowMillis = 40L)!!

        assertEquals(2L, first.totalFrames)
        assertEquals(1L, first.jankyFrames)
        assertEquals(140L, first.averageMemoryMb)
        assertNull(first.averageCpuPercent)
        assertNull(second.averageMemoryMb)
        assertEquals(1L, second.totalFrames)
        assertNull(second.averageCpuPercent)
        assertEquals(listOf("profiler-two", "profiler-one"), ProfilerCollector.history.value.map { it.visitId })
    }
}
