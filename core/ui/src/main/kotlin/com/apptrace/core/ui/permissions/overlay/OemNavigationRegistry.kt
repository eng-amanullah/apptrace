package com.apptrace.core.ui.permissions.overlay

import android.os.Build

/**
 * Registry of verified OEM and standard Android platform overlay permission routes.
 * Only [OemVerificationStatus.VERIFIED] and [OemVerificationStatus.PARTIALLY_VERIFIED] routes
 * are eligible for automatic primary launching.
 */
object OemNavigationRegistry {

    private val VERIFIED_ROUTES: List<OverlayRouteConfig> = listOf(
        // Xiaomi / HyperOS / MIUI Permission Editor (Verified on physical Xiaomi 23090RA98C)
        OverlayRouteConfig(
            routeId = "xiaomi_hyperos_perm_editor",
            manufacturer = "Xiaomi",
            supportedBrands = listOf("Xiaomi", "Poco", "Redmi"),
            osFamily = "HyperOS / MIUI",
            minSdk = 23,
            maxSdk = 36,
            intentAction = "miui.intent.action.PERMISSION_APP_EDITOR_ACTIVITY",
            intentPackage = "com.miui.securitycenter",
            intentComponent = "com.miui.permcenter.permissions.PermissionsEditorActivity",
            packageExtraKey = "extra_pkgname",
            status = OemVerificationStatus.VERIFIED,
            referenceInfo = "AOSP Xiaomi SecurityCenter PermissionsEditorActivity",
        ),
        // Xiaomi MIUI Legacy Permission Editor
        OverlayRouteConfig(
            routeId = "xiaomi_miui_app_perm_editor",
            manufacturer = "Xiaomi",
            supportedBrands = listOf("Xiaomi", "Poco", "Redmi"),
            osFamily = "MIUI",
            minSdk = 23,
            maxSdk = 36,
            intentAction = "miui.intent.action.APP_PERM_EDITOR",
            intentPackage = "com.miui.securitycenter",
            intentComponent = "com.miui.permcenter.permissions.PermissionsEditorActivity",
            packageExtraKey = "extra_pkgname",
            status = OemVerificationStatus.VERIFIED,
            referenceInfo = "MIUI PermissionsEditorActivity fallback",
        ),
        // Standard Android Package Overlay Intent (API 23-29)
        OverlayRouteConfig(
            routeId = "standard_android_manage_overlay_pkg",
            manufacturer = "Android",
            supportedBrands = listOf("Google", "Pixel", "AOSP", "Motorola", "Nothing", "Samsung"),
            osFamily = "AOSP / Stock",
            minSdk = 23,
            maxSdk = 29,
            intentAction = "android.settings.action.MANAGE_OVERLAY_PERMISSION",
            packageExtraKey = "package",
            status = OemVerificationStatus.VERIFIED,
            referenceInfo = "Official Android API 23-29 Settings.ACTION_MANAGE_OVERLAY_PERMISSION with package Uri",
        ),
    )

    fun resolveActiveRoute(): OverlayRouteConfig? {
        val currentSdk = Build.VERSION.SDK_INT
        return VERIFIED_ROUTES.firstOrNull { route ->
            currentSdk in route.minSdk..route.maxSdk &&
                    (route.status == OemVerificationStatus.VERIFIED || route.status == OemVerificationStatus.PARTIALLY_VERIFIED) &&
                    isManufacturerSupported(route)
        }
    }

    private fun isManufacturerSupported(route: OverlayRouteConfig): Boolean {
        if (route.manufacturer.equals("Android", ignoreCase = true)) {
            return true
        }
        return route.supportedBrands.any { brand ->
            OemDetector.manufacturer.contains(brand, ignoreCase = true) ||
                    OemDetector.brand.contains(brand, ignoreCase = true)
        }
    }
}
