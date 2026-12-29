package com.apptrace.core.ui.island.model

/**
 * Cutout shape positioning type on the device screen.
 */
enum class AppTraceCutoutPosition {
    CENTER_PUNCH_HOLE,
    LEFT_PUNCH_HOLE,
    RIGHT_PUNCH_HOLE,
    NOTCH,
    NO_CUTOUT,
}

/**
 * Display cutout geometry and screen dimension metadata.
 */
data class AppTraceCutoutInfo(
    val position: AppTraceCutoutPosition,
    val cutoutWidthPx: Int = 0,
    val cutoutHeightPx: Int = 0,
    val statusBarHeightPx: Int = 0,
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
)
