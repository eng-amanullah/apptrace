package com.apptrace.core.ui.theme

import androidx.annotation.StringRes

/**
 * Metadata and color palettes describing a pluggable AppTrace inspector interface.
 * Keeps theme application and settings switchers decoupled from concrete interface packages.
 */
data class AppTraceInterfaceSpec(
    val id: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
    val lightPalette: AppTracePalette,
    val darkPalette: AppTracePalette,
    val isDefault: Boolean = false,
    val bubbleAppearance: AppTraceBubbleAppearance = AppTraceBubbleAppearance.Classic,
) {
    /** Returns the palette matching the active dark/light mode. */
    fun palette(dark: Boolean): AppTracePalette = if (dark) darkPalette else lightPalette
}
