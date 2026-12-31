package com.apptrace.feature.curl.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CurlGroupingTest {

    @Test
    fun groupCurlRequestsByEndpointGroupsByPathOnlyIgnoringMethodHostQueryHeadersAndBody() {
        val requests = listOf(
            request(1, "curl 'https://api.example.com/users?active=true' -H 'Accept: application/json'"),
            request(2, "curl 'http://staging.example.com:8080/users/?page=2#top'"),
            request(3, "curl -X POST https://api.example.com/users -d '{\"name\":\"Alice\"}'"),
            request(4, "curl -X DELETE https://api.example.com/orders/42"),
        )

        val groups = groupCurlRequestsByEndpoint(requests)

        assertEquals(2, groups.size)
        assertEquals("/users", groups[0].endpointLabel)
        assertEquals("/users", groups[0].key)
        assertEquals(listOf(1L, 2L, 3L), groups[0].requests.map { it.id })
        assertEquals("/orders/42", groups[1].endpointLabel)
        assertEquals(listOf(4L), groups[1].requests.map { it.id })
    }

    @Test
    fun normalizeCurlEndpointPathHandlesCaseRootAndUnencodedCharacters() {
        assertEquals("/users", normalizeCurlEndpointPath("https://api.example.com/users?a=1#frag"))
        assertEquals("/users", normalizeCurlEndpointPath("https://api.example.com/users/"))
        assertEquals("/", normalizeCurlEndpointPath("https://api.example.com"))
        assertEquals("/", normalizeCurlEndpointPath("https://api.example.com/"))
        assertEquals("/v1/users/{id}", normalizeCurlEndpointPath("https://api.example.com/v1/users/{id}?expand=true"))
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
