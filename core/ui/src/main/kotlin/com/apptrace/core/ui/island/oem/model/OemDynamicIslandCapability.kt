package com.apptrace.core.ui.island.oem.model

/**
 * Complete capability evaluation result for an Android device.
 * Distinguishes native OEM software features from physical display cutouts.
 */
data class OemDynamicIslandCapability(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val osFamily: String,
    val osVersion: String,
    val featureName: String,
    val featureType: OemLiveActivityFeatureType,
    val featureStatus: OemFeatureStatus,
    val integrationStatus: OemIntegrationStatus,
    val recommendedPresentation: AppTracePresentationMethod,
    val regionAvailability: String = "Global",
    val limitations: String = "",
    val confidenceScore: Int = 0,
    val evidenceReferences: List<String> = emptyList(),
)
