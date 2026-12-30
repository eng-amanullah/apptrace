package com.apptrace.feature.detail

import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.composable.DeeplinkExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeeplinkExtractorTest {

    private fun sampleLog(
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
    ) = NetworkLog(
        id = "d1",
        method = "GET",
        url = "https://api.example.com/demo",
        requestTimeMillis = 1_000L,
        statusCode = 200,
        responseHeaders = headers,
        responseBody = body,
    )

    @Test
    fun extractsDeduplicatesAndTrimsHeaderAndBodyLinks() {
        val log = sampleLog(
            headers = mapOf(
                "Location" to "apptrace://sample/details?id=1",
                "Link" to "https://example.com/next",
                "X-Other" to "https://ignored.example.com",
            ),
            body = """{"a":"apptrace://sample/details?id=1","b":"myapp://open/home;","c":"https://example.com/page,"}""",
        )

        val links = DeeplinkExtractor.extractDeeplinks(log)
        assertEquals(
            listOf(
                "apptrace://sample/details?id=1",
                "https://example.com/next",
                "myapp://open/home",
                "https://example.com/page",
            ),
            links.map { it.url },
        )
        assertEquals("apptrace", links.first().scheme)
    }

    @Test
    fun respectsMaxBodyScanCharsAndMaxResultsCaps() {
        val early = "https://example.com/early"
        val late = "https://example.com/late"
        val bigBody = """{"url":"$early","pad":"${"x".repeat(500)}","late":"$late"}"""

        val scanned = DeeplinkExtractor.extractDeeplinks(
            log = sampleLog(body = bigBody),
            maxBodyScanChars = 120,
        )
        assertEquals(listOf(early), scanned.map { it.url })

        val manyLinks = (0 until 50).joinToString(",") { """"https://example.com/$it"""" }
        val capped = DeeplinkExtractor.extractDeeplinks(
            log = sampleLog(body = "[$manyLinks]"),
            maxResults = 10,
        )
        assertEquals(10, capped.size)
    }

    @Test
    fun handlesEmptyAndNullBodyGracefully() {
        assertTrue(DeeplinkExtractor.extractDeeplinks(sampleLog(body = null)).isEmpty())
        assertTrue(DeeplinkExtractor.extractDeeplinks(sampleLog(body = "   ")).isEmpty())
    }

    @Test
    fun handlesSmallRelativeHeaderAndBigOneMegabytePayload() {
        // Small relative path Location header.
        val relativeLinks = DeeplinkExtractor.extractDeeplinks(
            sampleLog(headers = mapOf("Location" to "/account/profile")),
        )
        assertEquals(listOf("/account/profile"), relativeLinks.map { it.url })
        assertEquals("url", relativeLinks.single().scheme)

        // Big 1 MB+ payload with 30 headers (matching large catalog shape).
        val thirtyHeaders = linkedMapOf<String, String>().apply {
            repeat(times = 29) { idx -> put("X-Meta-$idx", "value-$idx") }
            put("X-Redirect-Url", "apptrace://catalog/featured")
        }
        val headLink = "https://example.com/inside-window"
        val tailLink = "https://example.com/beyond-window"
        val bigBody = buildString(capacity = 1_050_000) {
            append("""{"featured":"$headLink","items":[""")
            append("a".repeat(DeeplinkExtractor.MAX_BODY_SCAN_CHARS + 10_000))
            append("""],"tail":"$tailLink"}""")
        }
        val extracted = DeeplinkExtractor.extractDeeplinks(
            sampleLog(headers = thirtyHeaders, body = bigBody),
        )
        assertEquals(
            listOf("apptrace://catalog/featured", headLink),
            extracted.map { it.url },
        )

        // Huge number of unique links capped at MAX_DETECTED_DEEPLINKS.
        val threeHundredLinks = (0 until 350).joinToString(",") { """"https://example.com/item/$it"""" }
        val capped = DeeplinkExtractor.extractDeeplinks(sampleLog(body = "[$threeHundredLinks]"))
        assertEquals(DeeplinkExtractor.MAX_DETECTED_DEEPLINKS, capped.size)
    }
}
