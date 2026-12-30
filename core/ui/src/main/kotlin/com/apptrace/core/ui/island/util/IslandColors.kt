package com.apptrace.core.ui.island.util

import androidx.compose.ui.graphics.Color
import com.apptrace.core.ui.island.model.AppTraceIslandCategory

/**
 * High-contrast dark color tokens matching the Stitch Dynamic Island design system.
 */
internal object IslandColors {
    val Background = Color(0xFF11131C)
    val SurfaceTileElevated = Color(0xFF1D1F28)
    val SurfaceStrip = Color(0xFF272A33)
    val CutoutDot = Color(0xFF32343E)
    val Border = Color(0xFF424656).copy(alpha = 0.65f)
    val PrimaryText = Color(0xFFE1E1EE)
    val SecondaryText = Color(0xFFC3C6D8)
    val InspectButtonBg = Color(0xFFB4C5FF)
    val InspectButtonText = Color(0xFF002979)

    val ApiAccent = Color(0xFFB4C5FF)
    val CrashAccent = Color(0xFFFFB4AB)
    val EventAccent = Color(0xFFFBBF24)
    val LiveGreen = Color(0xFF34D399)
    val LiveGreenBg = Color(0xFF062E22)
    val MockBg = Color(0xFF2D458A)
    val MockText = Color(0xFFDBE1FF)
    val ErrorBg = Color(0xFF93000A).copy(alpha = 0.8f)
    val ErrorText = Color(0xFFFFDAD6)
    val EventBg = Color(0xFF2D220D)

    fun accentFor(category: AppTraceIslandCategory): Color {
        return when (category) {
            AppTraceIslandCategory.CRASH,
            AppTraceIslandCategory.ANR,
            AppTraceIslandCategory.HTTP_ERROR,
            -> CrashAccent

            AppTraceIslandCategory.HTTP_SUCCESS -> LiveGreen
            AppTraceIslandCategory.MOCK -> ApiAccent
            AppTraceIslandCategory.PERFORMANCE,
            AppTraceIslandCategory.DATABASE,
            AppTraceIslandCategory.ANALYTICS,
            -> EventAccent
        }
    }

    fun badgeBackgroundFor(category: AppTraceIslandCategory): Color {
        return when (category) {
            AppTraceIslandCategory.CRASH,
            AppTraceIslandCategory.ANR,
            AppTraceIslandCategory.HTTP_ERROR,
            -> ErrorBg

            AppTraceIslandCategory.HTTP_SUCCESS -> LiveGreenBg
            AppTraceIslandCategory.MOCK -> MockBg
            AppTraceIslandCategory.PERFORMANCE,
            AppTraceIslandCategory.DATABASE,
            AppTraceIslandCategory.ANALYTICS,
            -> EventBg
        }
    }

    fun badgeTextFor(category: AppTraceIslandCategory): Color {
        return when (category) {
            AppTraceIslandCategory.CRASH,
            AppTraceIslandCategory.ANR,
            AppTraceIslandCategory.HTTP_ERROR,
            -> ErrorText

            AppTraceIslandCategory.HTTP_SUCCESS -> LiveGreen
            AppTraceIslandCategory.MOCK -> MockText
            AppTraceIslandCategory.PERFORMANCE,
            AppTraceIslandCategory.DATABASE,
            AppTraceIslandCategory.ANALYTICS,
            -> EventAccent
        }
    }
}
