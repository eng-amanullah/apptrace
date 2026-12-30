package com.apptrace.feature.detail

import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.util.NetworkDetailSearchCounter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkDetailSearchCounterTest {

    private val sampleLog = NetworkLog(
        id = "s1",
        method = "POST",
        url = "https://api.example.com/v1/token",
        requestTimeMillis = 1_000L,
        statusCode = 500,
        statusMessage = "Internal Error",
        error = "timeout error",
        requestHeaders = mapOf("X-Req-Token" to "abc-token"),
        responseHeaders = mapOf("X-Res-Token" to "xyz-token"),
        requestBody = """{"token":"req-body"}""" + " ".repeat(200) + """{"token":"tail-req"}""",
        responseBody = """{"token":"res-body"}""" + " ".repeat(200) + """{"token":"tail-res"}""",
    )

    @Test
    fun returnsZeroForBlankQuery() {
        runBlocking {
            val count = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 0,
                trimmedQuery = "   ",
                activeVisibleCharCap = 100,
            )
            assertEquals(0, count)
        }
    }

    @Test
    fun countsRequestTabRespectingVisibleCharCap() {
        runBlocking {
            val capped = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 1,
                trimmedQuery = "token",
                activeVisibleCharCap = 60,
            )
            // Header key "X-Req-Token" + value "abc-token" + first body "token" (tail excluded).
            assertEquals(3, capped)

            val full = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 1,
                trimmedQuery = "token",
                activeVisibleCharCap = Int.MAX_VALUE,
            )
            assertEquals(4, full)
        }
    }

    @Test
    fun countsResponseTabIncludingErrorAndRespectingCap() {
        runBlocking {
            val capped = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 2,
                trimmedQuery = "token",
                activeVisibleCharCap = 60,
            )
            assertEquals(3, capped)

            val errorCount = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 2,
                trimmedQuery = "timeout",
                activeVisibleCharCap = 60,
            )
            assertEquals(1, errorCount)
        }
    }

    @Test
    fun countsOverviewTabWithoutScanningBeyondCap() {
        runBlocking {
            val capped = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 0,
                trimmedQuery = "token",
                activeVisibleCharCap = 60,
            )
            // url(1) + req header key/val(2) + res header key/val(2) + req body head(1) + res body head(1) = 7.
            assertEquals(7, capped)

            val full = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 0,
                trimmedQuery = "token",
                activeVisibleCharCap = Int.MAX_VALUE,
            )
            assertEquals(9, full)
        }
    }

    @Test
    fun fallsBackToCompactColonSpacingQuery() {
        runBlocking {
            val count = NetworkDetailSearchCounter.countMatches(
                log = sampleLog,
                currentTabIndex = 2,
                trimmedQuery = "\"token\" : \"res-body\"",
                activeVisibleCharCap = Int.MAX_VALUE,
            )
            assertEquals(1, count)
        }
    }

    @Test
    fun countsSmallAndBigOneMegabytePayloadsAccurately() {
        runBlocking {
            // Small payload with minimal headers.
            val smallLog = NetworkLog(
                id = "small-1",
                method = "GET",
                url = "https://api.example.com/ping",
                requestTimeMillis = 1_000L,
                statusCode = 200,
                requestHeaders = mapOf("Accept" to "application/json"),
                responseHeaders = mapOf("Content-Type" to "application/json"),
                responseBody = """{"ok":true}""",
            )
            assertEquals(
                1,
                NetworkDetailSearchCounter.countMatches(
                    log = smallLog,
                    currentTabIndex = 2,
                    trimmedQuery = "ok",
                    activeVisibleCharCap = 6_000,
                ),
            )
            assertEquals(
                0,
                NetworkDetailSearchCounter.countMatches(
                    log = smallLog,
                    currentTabIndex = 2,
                    trimmedQuery = "missing",
                    activeVisibleCharCap = 6_000,
                ),
            )

            // Big payload (~1 MB) with 30 request + 30 response headers.
            val reqHeaders = linkedMapOf<String, String>().apply {
                repeat(times = 30) { idx -> put("X-Req-$idx", "val-$idx") }
            }
            val resHeaders = linkedMapOf<String, String>().apply {
                repeat(times = 30) { idx -> put("X-Res-$idx", "val-$idx") }
            }
            val bigBody = buildString(capacity = 1_050_000) {
                append("""{"marker":"head","items":[""")
                repeat(times = 10_000) { idx ->
                    if (idx > 0) append(',')
                    append("""{"id":$idx,"tag":"catalog-item-0123456789abcdef0123456789abcdef"}""")
                }
                append("""],"tail":"marker"}""")
            }
            assertTrue(bigBody.length > 500_000)
            val bigLog = NetworkLog(
                id = "big-1",
                method = "GET",
                url = "https://api.example.com/demo/large-catalog",
                requestTimeMillis = 2_000L,
                statusCode = 200,
                requestHeaders = reqHeaders,
                responseHeaders = resHeaders,
                responseBody = bigBody,
            )

            assertEquals(
                1,
                NetworkDetailSearchCounter.countMatches(
                    log = bigLog,
                    currentTabIndex = 2,
                    trimmedQuery = "marker",
                    activeVisibleCharCap = 6_000,
                ),
            )
            assertEquals(
                2,
                NetworkDetailSearchCounter.countMatches(
                    log = bigLog,
                    currentTabIndex = 2,
                    trimmedQuery = "marker",
                    activeVisibleCharCap = Int.MAX_VALUE,
                ),
            )
            assertEquals(
                10_000,
                NetworkDetailSearchCounter.countMatches(
                    log = bigLog,
                    currentTabIndex = 2,
                    trimmedQuery = "catalog-item",
                    activeVisibleCharCap = Int.MAX_VALUE,
                ),
            )
            assertEquals(
                2,
                NetworkDetailSearchCounter.countMatches(
                    log = bigLog,
                    currentTabIndex = 0,
                    trimmedQuery = "marker",
                    activeVisibleCharCap = Int.MAX_VALUE,
                ),
            )
        }
    }
}
