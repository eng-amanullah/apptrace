package com.apptrace.logcat.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogcatBufferTest {
    @Test
    fun visitsStartFreshAndKeepCompletedSegments() {
        LogcatBuffer.stopAndClear()
        LogcatBuffer.clearHistory()
        LogcatBuffer.startVisit("first", startedAtMillis = 10L)
        assertTrue(LogcatBuffer.appendParsed(entry(1L, "one")))
        val first = LogcatBuffer.finishVisit("first", endedAtMillis = 20L)!!

        LogcatBuffer.startVisit("second", startedAtMillis = 30L)
        assertTrue(LogcatBuffer.entries.value.isEmpty())
        LogcatBuffer.appendParsed(entry(2L, "two"))
        LogcatBuffer.finishVisit("second", endedAtMillis = 40L)

        assertEquals(listOf("one"), first.entries.map { it.message })
        assertEquals(listOf("two"), LogcatBuffer.history.value.first().entries.map { it.message })
        assertEquals(2, LogcatBuffer.history.value.size)
    }

    @Test
    fun exactExternalLogBufferReplayIsDeduplicatedAcrossVisits() {
        LogcatBuffer.stopAndClear()
        LogcatBuffer.clearHistory()
        val duplicate = entry(1L, "same")
        LogcatBuffer.startVisit("first")
        assertTrue(LogcatBuffer.appendParsed(duplicate))
        LogcatBuffer.finishVisit("first")

        LogcatBuffer.startVisit("second")
        assertFalse(LogcatBuffer.appendParsed(duplicate.copy(id = 2L)))
        assertTrue(LogcatBuffer.entries.value.isEmpty())
        LogcatBuffer.finishVisit("second")
    }

    @Test
    fun bufferIsBoundedToFiveHundredLines() {
        LogcatBuffer.stopAndClear()
        LogcatBuffer.clearHistory()
        LogcatBuffer.startVisit("bounded")
        repeat(501) { LogcatBuffer.appendParsed(entry(it.toLong(), "line-$it")) }

        assertEquals(LogcatParser.MAX_LINES, LogcatBuffer.entries.value.size)
        assertEquals("line-500", LogcatBuffer.entries.value.first().message)
        LogcatBuffer.finishVisit("bounded")
    }

    @Test
    fun startRequiresActiveVisitAndStopsOnFinish() {
        LogcatBuffer.stopAndClear()
        LogcatBuffer.start(pid = 9999)
        assertFalse(LogcatBuffer.isRunningFor(pid = 9999))

        LogcatBuffer.startVisit("live")
        LogcatBuffer.start(pid = 9999)
        LogcatBuffer.finishVisit("live")
        assertFalse(LogcatBuffer.isRunningFor(pid = 9999))
    }

    private fun entry(id: Long, message: String) = LogcatEntry(
        id = id,
        timestamp = "12:00:00.000",
        level = "I",
        tag = "Test",
        message = message,
        raw = message,
        pid = 123,
    )
}
