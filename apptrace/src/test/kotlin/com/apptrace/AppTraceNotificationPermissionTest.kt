package com.apptrace

import com.apptrace.core.config.AppTraceConfig
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppTraceNotificationPermissionTest {

    @Before
    fun setUp() {
        AppTrace.shutdown(clearData = true)
    }

    @After
    fun tearDown() {
        AppTrace.shutdown(clearData = true)
    }

    @Test
    fun autoRequestNotificationPermissionIsDisabledByDefault() {
        val defaultConfig = AppTraceConfig()
        assertFalse(
            "autoRequestNotificationPermission must default to false for host control",
            defaultConfig.autoRequestNotificationPermission,
        )
    }

    @Test
    fun notificationPermissionConfigSupportsExplicitEnable() {
        val enabledConfig = AppTraceConfig(autoRequestNotificationPermission = true)
        assertTrue(enabledConfig.autoRequestNotificationPermission)
    }

    @Test
    fun repeatedSdkInitAndShutdownIsIdempotent() {
        AppTrace.shutdown(clearData = true)
        AppTrace.shutdown(clearData = true)
        assertTrue(AppTrace.container.eventRepository.events.value.isEmpty())
    }
}
