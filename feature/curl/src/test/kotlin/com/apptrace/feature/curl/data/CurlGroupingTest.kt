package com.apptrace.feature.curl.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CurlGroupingTest {

    @Test
    fun groupCurlRequestsByEndpointCombinesQueryVariantsAndKeepsMethodsSeparate() {
        val requests = listOf(
            request(1, "curl 'https://api.example.com/users?active=true'"),
            request(2, "curl 'https://api.example.com/users?page=2'"),
            request(3, "curl -X POST https://api.example.com/users"),
        )

        val groups = groupCurlRequestsByEndpoint(requests)

        assertEquals(2, groups.size)
        assertEquals("GET https://api.example.com/users", groups[0].endpointLabel)
        assertEquals(listOf(1L, 2L), groups[0].requests.map { it.id })
        assertEquals("POST https://api.example.com/users", groups[1].endpointLabel)
        assertEquals(listOf(3L), groups[1].requests.map { it.id })
    }

    @Test
    fun invalidCommandsStayInTheirOwnGroups() {
        val groups = groupCurlRequestsByEndpoint(
            listOf(request(1, "not a curl"), request(2, "not a curl")),
        )

        assertEquals(2, groups.size)
        assertEquals(listOf(1L), groups[0].requests.map { it.id })
        assertEquals(listOf(2L), groups[1].requests.map { it.id })
    }

    private fun request(id: Long, command: String) = StoredCurlRequest(
        id = id,
        command = command,
        state = "saved",
        updatedAtMillis = id,
    )
}
