package com.apptrace.bestpractices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BestPracticesPluginTest {

    @Test
    fun pluginMetadataMatchesExpectedSpec() {
        val plugin = BestPracticesPlugin()
        assertEquals("bestpractices", plugin.key)
        assertEquals("Best Practices", plugin.label)
        assertEquals("apptrace", plugin.artifactId)
        assertTrue(plugin.supportsSearch)
        assertTrue(plugin.supportsClear)
    }
}
