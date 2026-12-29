package com.apptrace.core.ui.island.oem.model

/**
 * Detection confidence status for an OEM live activity feature.
 */
enum class OemFeatureStatus(val label: String) {
    FEATURE_CONFIRMED(label = "Native OEM Feature Detected"),
    FEATURE_POSSIBLE(label = "Feature Likely Available (Unverified)"),
    FEATURE_NOT_SUPPORTED(label = "No Native OEM Feature"),
    FEATURE_UNKNOWN(label = "Detection Inconclusive"),
}
