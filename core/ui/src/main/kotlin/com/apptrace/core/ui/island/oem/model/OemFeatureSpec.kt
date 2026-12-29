package com.apptrace.core.ui.island.oem.model

/**
 * Definition entry in the offline OEM feature catalog.
 */
data class OemFeatureSpec(
    val specId: String,
    val manufacturer: String,
    val brands: List<String>,
    val osFamily: String,
    val featureName: String,
    val featureType: OemLiveActivityFeatureType,
    val minSdk: Int = 21,
    val maxSdk: Int = 36,
    val featureStatus: OemFeatureStatus,
    val integrationStatus: OemIntegrationStatus,
    val regionAvailability: String = "Global",
    val limitations: String = "",
    val docReferences: List<String> = emptyList(),
)
