package com.apptrace.core.ui.island.util

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.apptrace.core.ui.island.model.AppTraceCutoutInfo
import com.apptrace.core.ui.island.model.AppTraceCutoutPosition

/**
 * Detects display cutout position, notch dimensions, and screen metrics using public Android APIs.
 */
object AppTraceCutoutDetector {

    /** Returns true if the device running Android 9+ (API 28+) has a physical display cutout or notch. */
    fun isSupportedDevice(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val cutout = detect(context)
        return cutout.position != AppTraceCutoutPosition.NO_CUTOUT
    }

    fun detect(context: Context): AppTraceCutoutInfo {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager?.defaultDisplay?.getRealMetrics(metrics)

        val screenWidthPx = metrics.widthPixels
        val screenHeightPx = metrics.heightPixels

        val statusBarHeightPx = runCatching {
            val resourceId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resourceId > 0) context.resources.getDimensionPixelSize(resourceId) else 0
        }.getOrDefault(0)

        // Android 10+ (API 29+) DisplayCutout inspection
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val windowInsets = windowManager?.defaultDisplay?.cutout
            if (windowInsets != null) {
                val bounding = windowInsets.boundingRects.firstOrNull()
                if (bounding != null) {
                    val cutoutWidth = bounding.width()
                    val cutoutHeight = bounding.height()
                    val cutoutCenter = bounding.centerX()

                    val position = when {
                        cutoutCenter > (screenWidthPx / 3) && cutoutCenter < (screenWidthPx * 2 / 3) -> {
                            if (cutoutWidth > screenWidthPx * 0.35f) {
                                AppTraceCutoutPosition.NOTCH
                            } else {
                                AppTraceCutoutPosition.CENTER_PUNCH_HOLE
                            }
                        }

                        cutoutCenter <= (screenWidthPx / 3) -> AppTraceCutoutPosition.LEFT_PUNCH_HOLE
                        else -> AppTraceCutoutPosition.RIGHT_PUNCH_HOLE
                    }

                    return AppTraceCutoutInfo(
                        position = position,
                        cutoutWidthPx = cutoutWidth,
                        cutoutHeightPx = cutoutHeight,
                        statusBarHeightPx = statusBarHeightPx,
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                    )
                }
            }
        }

        return AppTraceCutoutInfo(
            position = AppTraceCutoutPosition.NO_CUTOUT,
            statusBarHeightPx = statusBarHeightPx,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
        )
    }
}
