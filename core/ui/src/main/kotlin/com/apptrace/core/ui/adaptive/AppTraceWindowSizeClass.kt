package com.apptrace.core.ui.adaptive

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Available width classifications matching Android adaptive window-size standards. */
enum class AppTraceWindowWidthClass {
    /** Phone in portrait (< 600dp). */
    COMPACT,

    /** Foldable / small tablet / phone landscape (600dp–839dp). */
    MEDIUM,

    /** Regular tablet / unfolded foldable (840dp–1199dp). */
    EXPANDED,

    /** Large tablet / desktop / wide display (>= 1200dp). */
    LARGE,
}

/** Available height classifications. */
enum class AppTraceWindowHeightClass {
    /** Short screen or landscape (< 480dp). */
    COMPACT,

    /** Standard height (480dp–899dp). */
    MEDIUM,

    /** Tall screen / tablet (>= 900dp). */
    EXPANDED,
}

/** Window metrics and size classification for adaptive layout decisions. */
@Immutable
data class AppTraceWindowInfo(
    val widthClass: AppTraceWindowWidthClass,
    val heightClass: AppTraceWindowHeightClass,
    val widthDp: Dp,
    val heightDp: Dp,
    val isLandscape: Boolean,
) {
    /** Returns true when width is at least Medium (>= 600dp). */
    val isWideWidth: Boolean get() = widthClass != AppTraceWindowWidthClass.COMPACT

    /** Returns true when width is at least Expanded (>= 840dp). */
    val isExpandedWidth: Boolean
        get() = widthClass == AppTraceWindowWidthClass.EXPANDED || widthClass == AppTraceWindowWidthClass.LARGE
}

/** Classifies an available width in Dp into [AppTraceWindowWidthClass]. */
fun classifyAppTraceWidth(widthDp: Dp): AppTraceWindowWidthClass = when {
    widthDp < 600.dp -> AppTraceWindowWidthClass.COMPACT
    widthDp < 840.dp -> AppTraceWindowWidthClass.MEDIUM
    widthDp < 1200.dp -> AppTraceWindowWidthClass.EXPANDED
    else -> AppTraceWindowWidthClass.LARGE
}

/** Classifies an available height in Dp into [AppTraceWindowHeightClass]. */
fun classifyAppTraceHeight(heightDp: Dp): AppTraceWindowHeightClass = when {
    heightDp < 480.dp -> AppTraceWindowHeightClass.COMPACT
    heightDp < 900.dp -> AppTraceWindowHeightClass.MEDIUM
    else -> AppTraceWindowHeightClass.EXPANDED
}

/** Remembers the current [AppTraceWindowInfo] based on host screen configuration. */
@Composable
fun rememberAppTraceWindowInfo(): AppTraceWindowInfo {
    val config = LocalConfiguration.current
    val widthDp = config.screenWidthDp.dp
    val heightDp = config.screenHeightDp.dp
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE

    return remember(key1 = config.screenWidthDp, key2 = config.screenHeightDp, key3 = config.orientation) {
        AppTraceWindowInfo(
            widthClass = classifyAppTraceWidth(widthDp = widthDp),
            heightClass = classifyAppTraceHeight(heightDp = heightDp),
            widthDp = widthDp,
            heightDp = heightDp,
            isLandscape = isLandscape,
        )
    }
}
