package com.apptrace.core.ui.island.oem

import com.apptrace.core.ui.island.oem.model.AppTracePresentationMethod
import com.apptrace.core.ui.island.oem.model.OemFeatureStatus
import com.apptrace.core.ui.island.oem.registry.OemFeatureCatalog
import com.apptrace.core.ui.permissions.overlay.OemDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [OemDetector] and [OemFeatureCatalog].
 */
class OemFeatureDetectorTest {

    @Test
    fun oemCatalog_containsExpectedEcosystems() {
        assertTrue(OemFeatureCatalog.CATALOG.isNotEmpty())
        val xiaomi = OemFeatureCatalog.CATALOG.firstOrNull { it.manufacturer == "Xiaomi" }
        assertNotNull(xiaomi)
        assertEquals("HyperIsland", xiaomi?.featureName)
    }

    @Test
    fun oemDetector_verifyProperties() {
        assertNotNull(OemDetector.manufacturer)
        assertNotNull(OemDetector.brand)
        assertNotNull(OemDetector.model)
        assertTrue(OemDetector.sdkInt >= 0)
    }

    @Test
    fun featureStatus_verifyLabels() {
        assertEquals("Native OEM Feature Detected", OemFeatureStatus.FEATURE_CONFIRMED.label)
        assertEquals("AppTrace Custom Overlay", AppTracePresentationMethod.CUSTOM_OVERLAY.label)
    }
}
