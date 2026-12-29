package com.apptrace.core.ui.permissions.overlay

import android.os.Build

/**
 * Manufacturer and OS ecosystem detector for Android devices.
 * Distinguishes Xiaomi/HyperOS, Samsung OneUI, OPPO, OnePlus, Realme, Vivo, Huawei, Honor, Motorola, Nothing, and Pixel.
 */
object OemDetector {

    val manufacturer: String = Build.MANUFACTURER.orEmpty()
    val brand: String = Build.BRAND.orEmpty()
    val model: String = Build.MODEL.orEmpty()
    val sdkInt: Int = Build.VERSION.SDK_INT

    fun isXiaomiEcosystem(): Boolean {
        return containsAny(manufacturer, "Xiaomi", "Poco", "Redmi") ||
                containsAny(brand, "Xiaomi", "Poco", "Redmi")
    }

    fun isSamsung(): Boolean {
        return containsAny(manufacturer, "Samsung") || containsAny(brand, "Samsung")
    }

    fun isOppo(): Boolean {
        return containsAny(manufacturer, "Oppo") || containsAny(brand, "Oppo")
    }

    fun isOnePlus(): Boolean {
        return containsAny(manufacturer, "OnePlus") || containsAny(brand, "OnePlus")
    }

    fun isRealme(): Boolean {
        return containsAny(manufacturer, "Realme") || containsAny(brand, "Realme")
    }

    fun isVivoEcosystem(): Boolean {
        return containsAny(manufacturer, "Vivo", "iQOO") || containsAny(brand, "Vivo", "iQOO")
    }

    fun isHuawei(): Boolean {
        return containsAny(manufacturer, "Huawei") || containsAny(brand, "Huawei")
    }

    fun isHonor(): Boolean {
        return containsAny(manufacturer, "Honor") || containsAny(brand, "Honor")
    }

    fun isMotorola(): Boolean {
        return containsAny(manufacturer, "Motorola") || containsAny(brand, "Motorola")
    }

    fun isNothing(): Boolean {
        return containsAny(manufacturer, "Nothing") || containsAny(brand, "Nothing")
    }

    fun isPixelOrAosp(): Boolean {
        return containsAny(manufacturer, "Google") || containsAny(brand, "Google") ||
                (!isXiaomiEcosystem() && !isSamsung() && !isOppo() && !isOnePlus() &&
                        !isRealme() && !isVivoEcosystem() && !isHuawei() && !isHonor())
    }

    private fun containsAny(value: String, vararg targets: String): Boolean {
        return targets.any { target -> value.contains(target, ignoreCase = true) }
    }
}
