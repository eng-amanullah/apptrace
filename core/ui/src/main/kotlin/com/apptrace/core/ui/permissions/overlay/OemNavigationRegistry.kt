package com.apptrace.core.ui.permissions.overlay

import android.content.Intent
import android.os.Build

/**
 * Registry of verified OEM and standard Android platform overlay permission routes.
 * Covers Xiaomi/HyperOS, Huawei/EMUI, ColorOS/OxygenOS (oplus), Transsion (Tecno/Infinix), and stock Android.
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
        // Huawei / Honor (EMUI / MagicOS)
        OverlayRouteConfig(
            routeId = "huawei_emui_add_view_monitor",
            manufacturer = "Huawei",
            supportedBrands = listOf("Huawei", "Honor"),
            osFamily = "EMUI / MagicOS",
            minSdk = 23,
            maxSdk = 36,
            intentAction = Intent.ACTION_MAIN,
            intentPackage = "com.huawei.systemmanager",
            intentComponent = "com.huawei.systemmanager.addviewmonitor.AddViewMonitorActivity",
            status = OemVerificationStatus.PARTIALLY_VERIFIED,
            referenceInfo = "Huawei SystemManager AddViewMonitorActivity",
        ),
        // Newer OPPO / Realme / OnePlus (ColorOS 12+ / OxygenOS 12+ / Realme UI)
        OverlayRouteConfig(
            routeId = "oplus_coloros_float_window",
            manufacturer = "OPPO",
            supportedBrands = listOf("OPPO", "OnePlus", "Realme"),
            osFamily = "ColorOS / OxygenOS / Realme UI",
            minSdk = 23,
            maxSdk = 36,
            intentAction = Intent.ACTION_MAIN,
            intentPackage = "com.oplus.safecenter",
            intentComponent = "com.oplus.safecenter.permission.floatwindow.FloatWindowListActivity",
            status = OemVerificationStatus.PARTIALLY_VERIFIED,
            referenceInfo = "ColorOS SafeCenter FloatWindowListActivity",
        ),
        // Tecno / Infinix / Itel (HiOS / XOS / Transsion)
        OverlayRouteConfig(
            routeId = "transsion_hios_float_window",
            manufacturer = "Transsion",
            supportedBrands = listOf("Tecno", "Infinix", "Itel", "Transsion"),
            osFamily = "HiOS / XOS",
            minSdk = 23,
            maxSdk = 36,
            intentAction = Intent.ACTION_MAIN,
            intentPackage = "com.transsion.phonemaster",
            intentComponent = "com.cyin.himgr.permission.ui.FloatWindowActivity",
            status = OemVerificationStatus.PARTIALLY_VERIFIED,
            referenceInfo = "Transsion PhoneMaster FloatWindowActivity",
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
