package com.apptrace.core.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

/** Unit tests for [AppTraceFormat]. */
class AppTraceFormatTest {
    @Test
    fun timeFormatsHourMinuteSecond() {
        val previousZone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertEquals("00:00:05", AppTraceFormat.time(epochMillis = 5_000L))
        } finally {
            TimeZone.setDefault(previousZone)
        }
    }

    @Test
    fun timeWithMillisFormatsMilliseconds() {
        val previousZone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertEquals("00:00:05.042", AppTraceFormat.timeWithMillis(epochMillis = 5_042L))
            assertEquals("01:02:03.456", AppTraceFormat.timeWithMillis(epochMillis = 3_723_456L))
        } finally {
            TimeZone.setDefault(previousZone)
        }
    }

    @Test
    fun extendedDateFormatsUseUtcPinnedLocaleUs() {
        val previousZone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val sampleMillis = 5_042L
            assertEquals("1970-01-01 00:00:05.042", AppTraceFormat.dateTimeWithMillis(epochMillis = sampleMillis))
            assertEquals("Jan 1, 00:00", AppTraceFormat.shortDateTime(epochMillis = sampleMillis))
            assertEquals("1970-01-01T00:00:05.042Z", AppTraceFormat.isoUtcTimestamp(epochMillis = sampleMillis))
            assertEquals("Thu Jan 01 00:00:05 GMT+0000 1970", AppTraceFormat.javaDateTime(epochMillis = sampleMillis))
        } finally {
            TimeZone.setDefault(previousZone)
        }
    }

    @Test
    fun durationFormatsMillisAndSeconds() {
        assertEquals("—", AppTraceFormat.duration(durationMs = null))
        assertEquals("250 ms", AppTraceFormat.duration(durationMs = 250L))
        assertEquals("1.50 s", AppTraceFormat.duration(durationMs = 1_500L))
    }

    @Test
    fun bytesFormatsSizesAcrossUnits() {
        assertEquals("0 B", AppTraceFormat.bytes(size = null))
        assertEquals("0 B", AppTraceFormat.bytes(size = 0L))
        assertEquals("512 B", AppTraceFormat.bytes(size = 512L))
        assertEquals("1.5 KB", AppTraceFormat.bytes(size = 1_536L))
        assertEquals("2.00 MB", AppTraceFormat.bytes(size = 2L * 1024L * 1024L))
        assertTrue(AppTraceFormat.safeFilename(prefix = "GET /users", extension = "json").endsWith(".json"))
    }
}
