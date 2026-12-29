package com.apptrace.core.ui.permissions

import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Unit tests for [AppTracePermissionUtils] intent constants and permission helpers.
 */
class AppTracePermissionUtilsTest {

    @Test
    fun constants_verifyAuthenticators() {
        assertNotNull(AppTracePermissionUtils.BIOMETRIC_AUTHENTICATORS)
    }

    @Test
    fun fallbackIntents_verifyStructure() {
        val actionManageOverlay = Settings.ACTION_MANAGE_OVERLAY_PERMISSION
        val actionAppDetails = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        val actionSettings = Settings.ACTION_SETTINGS

        assertEquals("android.settings.action.MANAGE_OVERLAY_PERMISSION", actionManageOverlay)
        assertEquals("android.settings.APPLICATION_DETAILS_SETTINGS", actionAppDetails)
        assertEquals("android.settings.SETTINGS", actionSettings)
    }
}
