package com.apptrace.core.ui.island.oem.util

import android.content.Context
import android.os.Build
import com.apptrace.core.ui.island.model.AppTraceIslandMode
import com.apptrace.core.ui.island.oem.model.AppTracePresentationMethod
import com.apptrace.core.ui.island.oem.model.OemDynamicIslandCapability
import com.apptrace.core.ui.island.oem.model.OemFeatureStatus
import com.apptrace.core.ui.island.oem.model.OemIntegrationStatus
import com.apptrace.core.ui.island.oem.model.OemLiveActivityFeatureType
import com.apptrace.core.ui.island.oem.registry.OemFeatureCatalog
import com.apptrace.core.ui.island.util.AppTraceCutoutDetector
import com.apptrace.core.ui.permissions.AppTracePermissionUtils

/**
 * Evaluates OEM live activity features, third-party API availability, and recommends
 * the best AppTrace debugging presentation method.
 */
object OemFeatureDetector {

    fun evaluate(context: Context, requestedMode: AppTraceIslandMode = AppTraceIslandMode.AUTO): OemDynamicIslandCapability {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val model = Build.MODEL.orEmpty()
        val sdkInt = Build.VERSION.SDK_INT

        val matchedSpec = OemFeatureCatalog.CATALOG.firstOrNull { spec ->
            sdkInt >= spec.minSdk &&
                    (spec.brands.any { b -> manufacturer.contains(b, ignoreCase = true) || brand.contains(b, ignoreCase = true) })
        }

        val hasOverlayPermission = AppTracePermissionUtils.canDrawOverlays(context)
        val isCutoutDevice = AppTraceCutoutDetector.isSupportedDevice(context)

        val featureName = matchedSpec?.featureName ?: "None"
        val featureType = matchedSpec?.featureType ?: OemLiveActivityFeatureType.NONE
        val featureStatus = matchedSpec?.featureStatus ?: OemFeatureStatus.FEATURE_NOT_SUPPORTED
        val integrationStatus = matchedSpec?.integrationStatus ?: OemIntegrationStatus.NO_PUBLIC_INTEGRATION
        val osFamily = matchedSpec?.osFamily ?: "Android"

        // Recommendation Logic
        val presentation = when {
            requestedMode == AppTraceIslandMode.NOTIFICATION_ONLY -> AppTracePresentationMethod.NOTIFICATION_ONLY
            hasOverlayPermission && isCutoutDevice -> AppTracePresentationMethod.CUSTOM_OVERLAY
            hasOverlayPermission -> AppTracePresentationMethod.CUSTOM_OVERLAY
            else -> AppTracePresentationMethod.NOTIFICATION_ONLY
        }

        val confidence = when (featureStatus) {
            OemFeatureStatus.FEATURE_CONFIRMED -> 95
            OemFeatureStatus.FEATURE_POSSIBLE -> 70
            OemFeatureStatus.FEATURE_NOT_SUPPORTED -> 100
            OemFeatureStatus.FEATURE_UNKNOWN -> 30
        }

        return OemDynamicIslandCapability(
            manufacturer = manufacturer,
            brand = brand,
            model = model,
            osFamily = osFamily,
            osVersion = "Android ${Build.VERSION.RELEASE} (API $sdkInt)",
            featureName = featureName,
            featureType = featureType,
            featureStatus = featureStatus,
            integrationStatus = integrationStatus,
            recommendedPresentation = presentation,
            regionAvailability = matchedSpec?.regionAvailability ?: "Global",
            limitations = matchedSpec?.limitations ?: "Uses AppTrace floating window overlay.",
            confidenceScore = confidence,
            evidenceReferences = matchedSpec?.docReferences ?: emptyList(),
        )
    }
}
