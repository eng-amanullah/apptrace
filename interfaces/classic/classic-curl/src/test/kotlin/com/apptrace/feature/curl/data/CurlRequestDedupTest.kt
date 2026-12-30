package com.apptrace.feature.curl.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurlRequestDedupTest {

    @Test
    fun normalizeCurlCommandTrimsOuterWhitespaceAndNormalizesCrlf() {
        val raw = "  curl -X POST https://api.example.com/v1/login \\\r\n  -d '{\"a\": \"1  2\"}'  \r\n"
        assertEquals(
            "curl -X POST https://api.example.com/v1/login \\\n  -d '{\"a\": \"1  2\"}'",
            normalizeCurlCommand(command = raw),
        )
    }

    @Test
    fun resolveCurlSaveStateUpgradesToExecutedAndNeverDowngrades() {
        assertEquals("saved", resolveCurlSaveState(existingState = "saved", requestedState = "saved"))
        assertEquals("executed", resolveCurlSaveState(existingState = "saved", requestedState = "executed"))
        assertEquals("executed", resolveCurlSaveState(existingState = "executed", requestedState = "saved"))
        assertEquals("executed", resolveCurlSaveState(existingState = "executed", requestedState = "executed"))
    }

    @Test
    fun deduplicateCurlRequestsKeepsNewestMatchingEntryAndPreservesDistinctCommands() {
        val requests = listOf(
            request(id = 3L, command = "curl https://api.example.com/users\n", state = "executed"),
            request(id = 2L, command = "curl https://api.example.com/orders", state = "saved"),
            request(id = 1L, command = "  curl https://api.example.com/users\r\n", state = "saved"),
        )

        val result = deduplicateCurlRequests(requests = requests)

        assertEquals(listOf(3L, 2L), result.map { it.id })
        assertEquals("executed", result.first().state)
    }

    @Test
    fun findSavedCurlRequestMatchesNormalizedCommandAndIgnoresBlankOrUnsaved() {
        val requests = listOf(
            request(id = 10L, command = "curl https://api.example.com/users\n", state = "saved"),
            request(id = 11L, command = "curl https://api.example.com/orders", state = "executed"),
        )

        assertEquals(
            10L,
            findSavedCurlRequest(
                requests = requests,
                command = "  curl https://api.example.com/users\r\n",
            )?.id,
        )
        assertNull(findSavedCurlRequest(requests = requests, command = "   "))
        assertNull(findSavedCurlRequest(requests = requests, command = "curl https://api.example.com/new"))
    }

    @Test
    fun findMatchingCurlIdsReturnsEveryDuplicateMatchingNormalizedCommand() {
        val requests = listOf(
            request(id = 3L, command = "curl https://api.example.com/users\n", state = "executed"),
            request(id = 2L, command = "curl https://api.example.com/orders", state = "saved"),
            request(id = 1L, command = "  curl https://api.example.com/users\r\n", state = "saved"),
        )

        assertEquals(
            listOf(3L, 1L),
            findMatchingCurlIds(
                requests = requests,
                command = "curl https://api.example.com/users",
            ),
        )
        assertEquals(
            emptyList<Long>(),
            findMatchingCurlIds(requests = requests, command = "  "),
        )
    }

    private fun request(id: Long, command: String, state: String) = StoredCurlRequest(
        id = id,
        command = command,
        state = state,
        updatedAtMillis = id,
    )
}
