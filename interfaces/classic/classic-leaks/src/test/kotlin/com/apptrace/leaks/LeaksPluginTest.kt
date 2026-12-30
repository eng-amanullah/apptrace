package com.apptrace.leaks

import com.apptrace.leaks.ui.filterLeakReports
import com.apptrace.leaks.utils.LeakReport
import com.apptrace.leaks.utils.LeakWatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaksPluginTest {
    @Test
    fun pluginExposesExpectedMetadataAndCloseKeepsHistory() {
        val plugin = LeaksPlugin()
        assertEquals("leaks", plugin.key)
        assertEquals("Leaks", plugin.label)
        assertEquals("apptrace", plugin.artifactId)
        assertTrue(plugin.supportsSearch)

        LeakWatcher.startVisit("plugin-test")
        plugin.onVisitEnded("plugin-test")
        assertTrue(LeakWatcher.history.value.any { it.visitId == "plugin-test" })
    }

    @Test
    fun filterLeakReportsMatchesClassNameAndReasonCaseInsensitively() {
        val checkout = LeakReport(1L, "com.example.CheckoutActivity", "Activity destroyed", 5_000L, 1L, 120L)
        val profile = LeakReport(2L, "com.example.ProfileFragment", "Fragment view retained", 4_000L, 2L, 64L)
        val all = listOf(checkout, profile)

        assertEquals(all, filterLeakReports(all, ""))
        assertEquals(all, filterLeakReports(all, "   "))
        assertEquals(listOf(checkout), filterLeakReports(all, "checkout"))
        assertEquals(listOf(profile), filterLeakReports(all, "VIEW RETAINED"))
        assertTrue(filterLeakReports(all, "missing").isEmpty())
    }
}
