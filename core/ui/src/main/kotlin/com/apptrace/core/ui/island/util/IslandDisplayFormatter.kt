package com.apptrace.core.ui.island.util

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.IslandCompactLabels

/**
 * Pure formatting and geometry helpers for the Dynamic Island capsule overlay.
 */
internal object IslandDisplayFormatter {

    const val DEFAULT_CAPSULE_HEIGHT_DP = 34
    const val DEFAULT_BELOW_STATUS_BAR_GAP_DP = 4
    const val MIN_CUTOUT_GAP_DP = 26
    const val CUTOUT_SIDE_SAFETY_DP = 6

    /**
     * Builds concise left/right labels flanking the camera punch-hole in compact mode.
     */
    fun formatCompactLabels(
        event: AppTraceIslandEvent?,
        eventCount: Int,
    ): IslandCompactLabels {
        if (event == null) {
            return IslandCompactLabels(
                leftLabel = AppTraceConstants.LABEL_LIVE,
                rightLabel = if (eventCount > 1) "×$eventCount" else "ON",
            )
        }

        val leftLabel = when (event.category) {
            AppTraceIslandCategory.HTTP_SUCCESS,
            AppTraceIslandCategory.HTTP_ERROR,
            AppTraceIslandCategory.MOCK,
            -> extractHttpMethod(title = event.title)

            AppTraceIslandCategory.CRASH -> "CRASH"
            AppTraceIslandCategory.ANR -> "ANR"
            AppTraceIslandCategory.PERFORMANCE -> "PERF"
            AppTraceIslandCategory.DATABASE -> "DB"
            AppTraceIslandCategory.ANALYTICS -> "EVENT"
        }

        val rightLabel = when {
            event.statusCode != null && (
                event.category == AppTraceIslandCategory.HTTP_SUCCESS ||
                    event.category == AppTraceIslandCategory.HTTP_ERROR ||
                    event.category == AppTraceIslandCategory.MOCK
                ) -> event.statusCode.toString()

            event.category == AppTraceIslandCategory.MOCK -> "MOCK"
            event.category == AppTraceIslandCategory.CRASH -> if (eventCount > 1) "×$eventCount" else "ERR"
            event.category == AppTraceIslandCategory.ANR -> if (eventCount > 1) "×$eventCount" else "LAG"
            event.durationMs != null && event.category == AppTraceIslandCategory.PERFORMANCE -> "${event.durationMs}ms"
            eventCount > 1 -> "×$eventCount"
            else -> "NEW"
        }

        return IslandCompactLabels(leftLabel = leftLabel, rightLabel = rightLabel)
    }

    /**
     * Computes the vertical offset (px) to center the compact capsule within the status bar
     * and camera cutout zone so the punch-hole disappears inside the pill.
     */
    fun computeOverlayTopOffsetPx(
        cutoutHeightPx: Int,
        statusBarHeightPx: Int,
        capsuleHeightPx: Int,
    ): Int {
        val anchorHeightPx = when {
            cutoutHeightPx > 0 -> cutoutHeightPx
            statusBarHeightPx > 0 -> statusBarHeightPx
            else -> capsuleHeightPx
        }
        return ((anchorHeightPx - capsuleHeightPx) / 2).coerceAtLeast(0)
    }

    /**
     * Computes the vertical offset (px) placing a standard `TYPE_APPLICATION_OVERLAY` capsule
     * cleanly below the StatusBar touchable region so taps are never intercepted by Android.
     */
    fun computeBelowStatusBarOffsetPx(
        statusBarHeightPx: Int,
        gapPx: Int,
    ): Int {
        return statusBarHeightPx.coerceAtLeast(0) + gapPx.coerceAtLeast(0)
    }

    /**
     * Formats compact Live Update status chip text within Android 16's 7-character limit
     * without chopping off digits (e.g. `"POST"` + `"200"` → `"POST200"`, never `"POST 20"`).
     */
    fun formatShortChipText(labels: IslandCompactLabels): String {
        val spaced = "${labels.leftLabel} ${labels.rightLabel}".trim()
        if (spaced.length <= MAX_LIVE_UPDATE_CHIP_CHARS) return spaced
        val compact = "${labels.leftLabel}${labels.rightLabel}".trim()
        if (compact.length <= MAX_LIVE_UPDATE_CHIP_CHARS) return compact
        return labels.rightLabel.ifBlank { labels.leftLabel }.take(n = MAX_LIVE_UPDATE_CHIP_CHARS)
    }

    /**
     * Computes the horizontal spacer width (dp) needed to keep text clear of the camera cutout.
     */
    fun computeCutoutClearanceDp(cutoutWidthDp: Int): Int {
        return (cutoutWidthDp + CUTOUT_SIDE_SAFETY_DP).coerceAtLeast(MIN_CUTOUT_GAP_DP)
    }

    /**
     * Formats a concise badge string for the Live Peek pill and expanded latest-event row.
     */
    fun formatPeekBadge(event: AppTraceIslandEvent): String {
        return when {
            event.category == AppTraceIslandCategory.MOCK -> "MOCK"
            event.statusCode != null && (
                event.category == AppTraceIslandCategory.HTTP_SUCCESS ||
                    event.category == AppTraceIslandCategory.HTTP_ERROR
                ) -> event.statusCode.toString()

            event.category == AppTraceIslandCategory.CRASH -> "CRASH"
            event.category == AppTraceIslandCategory.ANR -> "ANR"
            event.category == AppTraceIslandCategory.PERFORMANCE -> "PERF"
            event.category == AppTraceIslandCategory.DATABASE -> "DB"
            else -> "EVENT"
        }
    }

    /**
     * Formats trailing duration or recency metadata for the Live Peek pill.
     */
    fun formatPeekMeta(event: AppTraceIslandEvent): String? {
        val duration = event.durationMs
        return if (duration != null && duration >= 0L) {
            "${duration}ms"
        } else {
            null
        }
    }

    /**
     * Formats compact numeric counters inside the Dynamic Island pill (`99+` cap).
     */
    fun formatCompactCount(count: Int): String {
        return if (count > MAX_COMPACT_COUNT) "99+" else count.coerceAtLeast(0).toString()
    }

    private const val MAX_LIVE_UPDATE_CHIP_CHARS = 7
    private const val MAX_COMPACT_COUNT = 99

    private fun extractHttpMethod(title: String): String {
        val token = title.trim().substringBefore(' ').uppercase()
        return when (token) {
            "DELETE" -> "DEL"
            "OPTIONS" -> "OPT"
            "GET", "POST", "PUT", "PATCH", "HEAD" -> token
            else -> token.take(n = 4).ifBlank { "HTTP" }
        }
    }
}
