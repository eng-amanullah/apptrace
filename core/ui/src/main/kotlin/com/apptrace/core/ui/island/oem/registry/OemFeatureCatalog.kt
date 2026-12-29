package com.apptrace.core.ui.island.oem.registry

import com.apptrace.core.ui.island.oem.model.OemFeatureSpec
import com.apptrace.core.ui.island.oem.model.OemFeatureStatus
import com.apptrace.core.ui.island.oem.model.OemIntegrationStatus
import com.apptrace.core.ui.island.oem.model.OemLiveActivityFeatureType

/**
 * Offline-first catalog of documented OEM live activity and notification surface features.
 */
object OemFeatureCatalog {

    val CATALOG: List<OemFeatureSpec> = listOf(
        // Xiaomi Ecosystem: HyperIsland (HyperOS 2/3)
        OemFeatureSpec(
            specId = "xiaomi_hyperisland",
            manufacturer = "Xiaomi",
            brands = listOf("Xiaomi", "Redmi", "POCO"),
            osFamily = "HyperOS",
            featureName = "HyperIsland",
            featureType = OemLiveActivityFeatureType.DYNAMIC_ISLAND,
            minSdk = 34,
            featureStatus = OemFeatureStatus.FEATURE_CONFIRMED,
            integrationStatus = OemIntegrationStatus.SYSTEM_APP_ONLY,
            regionAvailability = "Global & China",
            limitations = "Reserved for Xiaomi system applications; no public third-party publishing API.",
            docReferences = listOf("https://www.mi.com/global/hyperos"),
        ),

        // vivo Ecosystem: Origin Island (OriginOS 4/5)
        OemFeatureSpec(
            specId = "vivo_origin_island",
            manufacturer = "vivo",
            brands = listOf("vivo", "iQOO"),
            osFamily = "OriginOS",
            featureName = "Origin Island",
            featureType = OemLiveActivityFeatureType.DYNAMIC_ISLAND,
            minSdk = 34,
            featureStatus = OemFeatureStatus.FEATURE_CONFIRMED,
            integrationStatus = OemIntegrationStatus.SYSTEM_APP_ONLY,
            regionAvailability = "China ROM (Funtouch OS differs on Global ROM)",
            limitations = "Exclusive to OriginOS system apps in China ROM.",
            docReferences = listOf("https://www.vivo.com/en/support"),
        ),

        // realme Ecosystem: Mini Capsule (realme UI 4/5/6)
        OemFeatureSpec(
            specId = "realme_mini_capsule",
            manufacturer = "realme",
            brands = listOf("realme"),
            osFamily = "realme UI",
            featureName = "Mini Capsule",
            featureType = OemLiveActivityFeatureType.LIVE_ACTIVITY_PILL,
            minSdk = 33,
            featureStatus = OemFeatureStatus.FEATURE_CONFIRMED,
            integrationStatus = OemIntegrationStatus.SYSTEM_APP_ONLY,
            regionAvailability = "Global",
            limitations = "Supports charging/step notifications; no third-party SDK publishing API.",
            docReferences = listOf("https://www.realme.com"),
        ),

        // OPPO Ecosystem: Live Alerts (ColorOS 14/15)
        OemFeatureSpec(
            specId = "oppo_live_alerts",
            manufacturer = "OPPO",
            brands = listOf("OPPO"),
            osFamily = "ColorOS",
            featureName = "Live Alerts",
            featureType = OemLiveActivityFeatureType.NOTIFICATION_CAPSULE,
            minSdk = 34,
            featureStatus = OemFeatureStatus.FEATURE_CONFIRMED,
            integrationStatus = OemIntegrationStatus.STANDARD_ANDROID_NOTIFICATION,
            regionAvailability = "Global",
            limitations = "Extends Android notification shade with pill status indicators.",
            docReferences = listOf("https://www.coloros.com"),
        ),

        // OnePlus Ecosystem: Live Alerts (OxygenOS 14/15)
        OemFeatureSpec(
            specId = "oneplus_live_alerts",
            manufacturer = "OnePlus",
            brands = listOf("OnePlus"),
            osFamily = "OxygenOS",
            featureName = "Live Alerts",
            featureType = OemLiveActivityFeatureType.NOTIFICATION_CAPSULE,
            minSdk = 34,
            featureStatus = OemFeatureStatus.FEATURE_CONFIRMED,
            integrationStatus = OemIntegrationStatus.STANDARD_ANDROID_NOTIFICATION,
            regionAvailability = "Global",
            limitations = "Shares ColorOS notification capsule engine.",
            docReferences = listOf("https://www.oneplus.com"),
        ),

        // Samsung Ecosystem: Now Bar (One UI 7)
        OemFeatureSpec(
            specId = "samsung_now_bar",
            manufacturer = "Samsung",
            brands = listOf("Samsung"),
            osFamily = "One UI",
            featureName = "Now Bar",
            featureType = OemLiveActivityFeatureType.LIVE_ACTIVITY_SURFACE,
            minSdk = 35,
            featureStatus = OemFeatureStatus.FEATURE_POSSIBLE,
            integrationStatus = OemIntegrationStatus.STANDARD_ANDROID_NOTIFICATION,
            regionAvailability = "Global",
            limitations = "One UI 7 live activity bar; integrates with Android notification API.",
            docReferences = listOf("https://www.samsung.com"),
        ),

        // Google / Pixel: Android Live Updates (Android 16+)
        OemFeatureSpec(
            specId = "android_live_updates",
            manufacturer = "Google",
            brands = listOf("Google", "Pixel", "AOSP"),
            osFamily = "AOSP",
            featureName = "Android Live Updates",
            featureType = OemLiveActivityFeatureType.SYSTEM_ACTIVITY_INDICATOR,
            minSdk = 36,
            featureStatus = OemFeatureStatus.FEATURE_POSSIBLE,
            integrationStatus = OemIntegrationStatus.ANDROID_LIVE_UPDATE,
            regionAvailability = "Global",
            limitations = "Android 16+ ongoing activity status API.",
            docReferences = listOf("https://developer.android.com"),
        ),
    )
}
