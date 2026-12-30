package com.apptrace.interfaces.classic

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying the metadata and default routing behavior of
 * [ClassicInspectorInterfacePlugin].
 */
class ClassicInspectorInterfacePluginTest {

    @Test
    fun specUsesDefaultClassicIdAndPalettes() {
        val spec = ClassicInspectorInterfacePlugin.spec
        assertEquals(AppTraceConstants.DEFAULT_INTERFACE_ID, ClassicInspectorInterfacePlugin.ID)
        assertEquals(ClassicInspectorInterfacePlugin.ID, spec.id)
        assertEquals(R.string.apptrace_settings_interface_classic, spec.titleRes)
        assertEquals(R.string.apptrace_settings_interface_classic_desc, spec.descriptionRes)
        assertEquals(AppTracePalette.Light, spec.lightPalette)
        assertEquals(AppTracePalette.Dark, spec.darkPalette)
        assertTrue(spec.isDefault)
    }

    @Test
    fun delegatesAllDetailRoutesToSharedRouteRegistry() {
        val route = NetworkDetailRoute(
            log = NetworkLog(
                id = "req_1",
                method = "GET",
                url = "https://api.example.com/v1/health",
                requestTimeMillis = 1_000L,
                statusCode = 200,
                statusMessage = "OK",
                durationMs = 45L,
            ),
        )
        assertFalse(ClassicInspectorInterfacePlugin.handlesRoute(route = route))
    }
}
