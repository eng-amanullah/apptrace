package com.apptrace.feature.detail

import com.apptrace.feature.detail.network.ui.resolveMockTabLocked
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkDetailMockLockTest {

    @Test
    fun locksWhileBodiesAreHydratingAndResponseIsNull() {
        assertTrue(
            resolveMockTabLocked(
                isLoadingBodies = true,
                responseBody = null,
                responsePayloadLoading = false,
                responseTreePagination = 0 to 0,
            ),
        )
    }

    @Test
    fun unlocksWhenRequestHasNoResponseAfterLoadingFinishes() {
        // Offline / timeout / DNS error / 204 No Content: even with stale loading flags, mock must stay enabled.
        assertFalse(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = null,
                responsePayloadLoading = true,
                responseTreePagination = -1 to -1,
            ),
        )
        assertFalse(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = "",
                responsePayloadLoading = true,
                responseTreePagination = -1 to -1,
            ),
        )
        assertFalse(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = "   ",
                responsePayloadLoading = true,
                responseTreePagination = -1 to -1,
            ),
        )
    }

    @Test
    fun locksWhileNonEmptyResponseBodyIsParsingOrPaginating() {
        assertTrue(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = """{"ok":true}""",
                responsePayloadLoading = true,
                responseTreePagination = 0 to 0,
            ),
        )
        assertTrue(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = """{"ok":true}""",
                responsePayloadLoading = false,
                responseTreePagination = -1 to -1,
            ),
        )
        assertTrue(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = """{"items":[1,2,3]}""",
                responsePayloadLoading = false,
                responseTreePagination = 50 to 200,
            ),
        )
    }

    @Test
    fun unlocksWhenNonEmptyResponseBodyFinishesLoadingAndPaginating() {
        assertFalse(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = """{"ok":true}""",
                responsePayloadLoading = false,
                responseTreePagination = 0 to 0,
            ),
        )
        assertFalse(
            resolveMockTabLocked(
                isLoadingBodies = false,
                responseBody = """{"items":[1,2,3]}""",
                responsePayloadLoading = false,
                responseTreePagination = 200 to 200,
            ),
        )
    }
}
