package com.apptrace.core.ui.permissions.overlay

/**
 * Definition structure describing a specific OEM or Android platform overlay permission navigation route.
 */
data class OverlayRouteConfig(
    val routeId: String,
    val manufacturer: String,
    val supportedBrands: List<String> = listOf(manufacturer),
    val osFamily: String,
    val minSdk: Int = 23,
    val maxSdk: Int = 36,
    val intentAction: String,
    val intentPackage: String? = null,
    val intentComponent: String? = null,
    val packageExtraKey: String? = null,
    val status: OemVerificationStatus,
    val referenceInfo: String = "",
)
