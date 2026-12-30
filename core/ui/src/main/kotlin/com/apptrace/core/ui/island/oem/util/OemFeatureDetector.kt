package com.apptrace.core.ui.island.oem.util

import android.content.Context
import android.os.Build
import com.apptrace.core.ui.island.AppTraceIslandManager
import com.apptrace.core.ui.island.model.AppTraceIslandMode
import com.apptrace.core.ui.island.model.IslandDeliveryTier
import com.apptrace.core.ui.island.oem.model.AppTracePresentationMethod
import com.apptrace.core.ui.island.oem.model.OemDynamicIslandCapability
import com.apptrace.core.ui.island.oem.model.OemFeatureStatus
import com.apptrace.core.ui.island.oem.model.OemIntegrationStatus
import com.apptrace.core.ui.island.oem.model.OemLiveActivityFeatureType
import com.apptrace.core.ui.island.oem.registry.OemFeatureCatalog
import com.apptrace.core.ui.island.util.IslandDeliverySelector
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
                spec.brands.any { b -> manufacturer.contains(b, ignoreCase = true) || brand.contains(b, ignoreCase = true) }
        }

        val featureName = matchedSpec?.featureName ?: "None"
        val featureType = matchedSpec?.featureType ?: OemLiveActivityFeatureType.NONE
        val featureStatus = matchedSpec?.featureStatus ?: OemFeatureStatus.FEATURE_NOT_SUPPORTED
        val integrationStatus = matchedSpec?.integrationStatus ?: OemIntegrationStatus.NO_PUBLIC_INTEGRATION
        val osFamily = matchedSpec?.osFamily ?: "Android"

        val tier = IslandDeliverySelector.selectTier(
            mode = requestedMode,
            sdkInt = sdkInt,
            canPostPromotedNotifications = AppTraceIslandManager.canPostPromotedNotifications(context),
            isAccessibilityOverlayEnabled = AppTraceIslandManager.isAccessibilityOverlayEnabled(context),
            canDrawOverlays = AppTracePermissionUtils.canDrawOverlays(context),
        )
        val presentation = when (tier) {
            IslandDeliveryTier.LIVE_UPDATE -> AppTracePresentationMethod.ANDROID_LIVE_UPDATE
            IslandDeliveryTier.ACCESSIBILITY_OVERLAY,
            IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR,
            -> AppTracePresentationMethod.CUSTOM_OVERLAY
            IslandDeliveryTier.NOTIFICATION -> AppTracePresentationMethod.NOTIFICATION_ONLY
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
