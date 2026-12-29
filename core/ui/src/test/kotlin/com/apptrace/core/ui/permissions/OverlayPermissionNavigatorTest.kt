package com.apptrace.core.ui.permissions

import com.apptrace.core.ui.permissions.overlay.OemDetector
import com.apptrace.core.ui.permissions.overlay.OemNavigationRegistry
import com.apptrace.core.ui.permissions.overlay.OemVerificationStatus
import com.apptrace.core.ui.permissions.overlay.OverlayPermissionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [OemDetector], [OemNavigationRegistry], and [OverlayPermissionResult].
 */
class OverlayPermissionNavigatorTest {

    @Test
    fun oemDetector_verifyProperties() {
        assertNotNull(OemDetector.manufacturer)
        assertNotNull(OemDetector.brand)
        assertNotNull(OemDetector.model)
        assertTrue(OemDetector.sdkInt >= 0)
    }

    @Test
    fun oemRegistry_resolveActiveRoute_returnsVerifiedRoute() {
        val route = OemNavigationRegistry.resolveActiveRoute()
        if (route != null) {
            assertTrue(
                route.status == OemVerificationStatus.VERIFIED ||
                        route.status == OemVerificationStatus.PARTIALLY_VERIFIED,
            )
            assertNotNull(route.routeId)
            assertNotNull(route.intentAction)
        }
    }

    @Test
    fun permissionResult_enumValuesExist() {
        assertEquals("ALREADY_GRANTED", OverlayPermissionResult.ALREADY_GRANTED.name)
        assertEquals("OPENED_OEM_APP_PERMISSION", OverlayPermissionResult.OPENED_OEM_APP_PERMISSION.name)
        assertEquals("OPENED_STANDARD_APP_PERMISSION", OverlayPermissionResult.OPENED_STANDARD_APP_PERMISSION.name)
        assertEquals("OPENED_APP_INFO", OverlayPermissionResult.OPENED_APP_INFO.name)
        assertEquals("OPENED_GENERAL_PERMISSION_LIST", OverlayPermissionResult.OPENED_GENERAL_PERMISSION_LIST.name)
    }
}
