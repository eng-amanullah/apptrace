package com.apptrace.core.ui.theme

import androidx.annotation.DrawableRes
import com.apptrace.core.ui.R

/**
 * Styling specification for the OS floating bubble and its flyout peek text.
 * Decouples `:core:service` from concrete inspector interface modules.
 */
data class AppTraceBubbleAppearance(
    val layout: AppTraceBubbleLayout = AppTraceBubbleLayout.CLASSIC,
    @get:DrawableRes val iconRes: Int = R.drawable.ic_apptrace_logo,
    val circleColorHex: String = "#004CCD",
    val darkCircleColorHex: String = "#004CCD",
    val iconTintHex: String? = null,
    val darkIconTintHex: String? = null,
    val badgeColorHex: String = "#BA1A1A",
    val darkBadgeColorHex: String = "#BA1A1A",
    val badgeContentHex: String = "#FFFFFF",
    val darkBadgeContentHex: String = "#FFFFFF",
    val peekPrimaryLightHex: String = "#004CCD",
    val peekPrimaryDarkHex: String = "#93C5FD",
    val peekInfoLightHex: String = "#0369A1",
    val peekInfoDarkHex: String = "#7DD3FC",
    val peekIssueLightHex: String = "#BA1A1A",
    val peekIssueDarkHex: String = "#FCA5A5",
    val peekSubtitleLightHex: String = "#424656",
    val peekSubtitleDarkHex: String = "#CBD5E1",
) {
    /** Returns the bubble background hex matching light or dark mode. */
    fun circleHex(isDarkMode: Boolean): String = if (isDarkMode) darkCircleColorHex else circleColorHex

    /** Returns the optional icon tint hex matching light or dark mode. */
    fun iconTint(isDarkMode: Boolean): String? = if (isDarkMode) darkIconTintHex else iconTintHex

    /** Returns the badge background hex matching light or dark mode. */
    fun badgeHex(isDarkMode: Boolean): String = if (isDarkMode) darkBadgeColorHex else badgeColorHex

    /** Returns the badge icon and count text hex matching light or dark mode. */
    fun badgeContent(isDarkMode: Boolean): String = if (isDarkMode) darkBadgeContentHex else badgeContentHex

    companion object {
        /** Default AppTrace Classic cobalt bubble style. */
        val Classic: AppTraceBubbleAppearance = AppTraceBubbleAppearance()

        /** AppTrace Simple calm teal bubble style matching Stitch Simple Settings. */
        val Simple: AppTraceBubbleAppearance = AppTraceBubbleAppearance(
            layout = AppTraceBubbleLayout.SIMPLE,
            iconRes = R.drawable.ic_apptrace_simple_sensors,
            circleColorHex = "#005C55",
            darkCircleColorHex = "#0F766E",
            iconTintHex = "#FFFFFF",
            darkIconTintHex = "#A3FAEF",
            badgeColorHex = "#A73A00",
            darkBadgeColorHex = "#FFB599",
            badgeContentHex = "#FFFFFF",
            darkBadgeContentHex = "#5A1C00",
            peekPrimaryLightHex = "#005C55",
            peekPrimaryDarkHex = "#80D5CB",
            peekInfoLightHex = "#005C55",
            peekInfoDarkHex = "#80D5CB",
        )
    }
}
