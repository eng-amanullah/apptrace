package com.apptrace.feature.curl.ui

import com.apptrace.core.network.CurlParser
import com.apptrace.feature.curl.data.CurlEndpointGroup
import com.apptrace.feature.curl.data.StoredCurlRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurlHelpersTest {

    @Test
    fun parserAcceptsHttpAndHttpsCommandsAndRejectsInvalidUrls() {
        assertNull(CurlParser.parse(raw = ""))
        assertNull(CurlParser.parse(raw = "   "))
        assertNull(CurlParser.parse(raw = "curl ftp://example.com"))
        assertEquals(
            "http://localhost:8080/health",
            CurlParser.parse(raw = "curl http://localhost:8080/health")?.url,
        )
        assertEquals(
            "https://api.example.com/v1/users",
            CurlParser.parse(raw = "curl https://api.example.com/v1/users")?.url,
        )
    }

    @Test
    fun parserTrimsHeadersAndPreservesColons() {
        val parsed = CurlParser.parse(
            raw = """
                curl https://api.example.com/users \\
                  -H 'Authorization: Bearer abc:def' \\
                  -H 'Accept : application/json'
            """.trimIndent(),
        )

        assertEquals("Bearer abc:def", parsed?.headers?.get("Authorization"))
        assertEquals("application/json", parsed?.headers?.get("Accept"))
    }

    @Test
    fun toggleExpandedCurlIdKeepsAtMostOneItemExpanded() {
        assertEquals(1L, toggleExpandedCurlId(currentExpandedId = null, clickedId = 1L))
        assertEquals(2L, toggleExpandedCurlId(currentExpandedId = 1L, clickedId = 2L))
        assertNull(toggleExpandedCurlId(currentExpandedId = 2L, clickedId = 2L))
    }

    @Test
    fun shouldShowCurlGroupReturnsTrueOnlyForMultipleItems() {
        val first = StoredCurlRequest(1L, "curl https://api.example.com/users", "saved", 10L)
        val second = StoredCurlRequest(2L, "curl 'https://api.example.com/users?page=2'", "saved", 20L)

        assertFalse(shouldShowCurlGroup(CurlEndpointGroup("k1", "GET /users", emptyList())))
        assertFalse(shouldShowCurlGroup(CurlEndpointGroup("k1", "GET /users", listOf(first))))
        assertTrue(shouldShowCurlGroup(CurlEndpointGroup("k1", "GET /users", listOf(first, second))))
    }

    @Test
    fun formatCurlRelativeAgeCoversSecondsMinutesHoursAndDays() {
        val now = 200_000_000L
        assertEquals(0 to CurlAgeUnit.SECONDS, formatCurlRelativeAge(now + 5_000L, now))
        assertEquals(42 to CurlAgeUnit.SECONDS, formatCurlRelativeAge(now - 42_000L, now))
        assertEquals(2 to CurlAgeUnit.MINUTES, formatCurlRelativeAge(now - 120_000L, now))
        assertEquals(3 to CurlAgeUnit.HOURS, formatCurlRelativeAge(now - 10_800_000L, now))
        assertEquals(2 to CurlAgeUnit.DAYS, formatCurlRelativeAge(now - 172_800_000L, now))
    }

    @Test
    fun filterSavedCurlRequestsMatchesCommandAndStatusCaseInsensitively() {
        val getUsers = StoredCurlRequest(1L, "curl https://api.example.com/users", "saved", 10L)
        val postOrder = StoredCurlRequest(2L, "curl -X POST https://api.example.com/orders", "executed", 20L)
        val items = listOf(getUsers, postOrder)

        assertEquals(items, filterSavedCurlRequests(items, ""))
        assertEquals(items, filterSavedCurlRequests(items, "   "))
        assertEquals(listOf(postOrder), filterSavedCurlRequests(items, "orders"))
        assertEquals(listOf(postOrder), filterSavedCurlRequests(items, "POST"))
        assertEquals(listOf(getUsers), filterSavedCurlRequests(items, "SAVED"))
        assertTrue(filterSavedCurlRequests(items, "nonexistent").isEmpty())
    }
}
