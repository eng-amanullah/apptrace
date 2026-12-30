package com.apptrace.feature.feed.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedCacheMetadataTest {

    @Test
    fun extractsMaxAgeCaseInsensitively() {
        assertEquals(
            "300s",
            extractCacheMaxAge(mapOf("Cache-Control" to "public, max-age=300")),
        )
        assertEquals(
            "60s",
            extractCacheMaxAge(mapOf("cache-control" to "MAX-AGE = 60, must-revalidate")),
        )
        assertNull(extractCacheMaxAge(mapOf("Cache-Control" to "no-store")))
        assertNull(extractCacheMaxAge(emptyMap()))
    }

    @Test
    fun buildsCompactCacheSummaryLines() {
        val lines = buildCacheSummaryLines(
            mapOf(
                "cache-control" to "public, max-age=300",
                "Age" to "42",
                "ETag" to "\"w/94f2a\"",
            ),
        )
        assertEquals(
            listOf(
                "Cache-Control: public, max-age=300",
                "Age: 42s · ETag: \"w/94f2a\"",
            ),
            lines,
        )
    }

    @Test
    fun returnsEmptySummaryWhenCacheHeadersAbsent() {
        assertTrue(buildCacheSummaryLines(mapOf("Content-Type" to "application/json")).isEmpty())
        assertTrue(buildCacheSummaryLines(emptyMap()).isEmpty())
    }
}
