package com.apptrace.profiler

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.profiler.ui.ProfilerScreen

/**
 * Built-in Device Studio tab (`:feature:profiler`) providing live FPS, jank,
 * JVM/native heap memory, and active thread profiling.
 */
class ProfilerPlugin : DeviceStudioPlugin {
    override val key: String = "profiler"
    override val label: String = "Profiler"
    override val description: String = "Live FPS, dropped frames, JVM/native heap, and thread count."
    override val icon: ImageVector = Icons.Rounded.Speed
    override val artifactId: String = "apptrace"

    init { DeviceStudioVisitManager.registerHistoryClearer(key) { ProfilerCollector.clearHistory() } }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        ProfilerScreen(palette = palette)
    }

    override fun onVisitStarted(visitId: String) {
        ProfilerCollector.startVisit(visitId)
    }

    override fun onVisitEnded(visitId: String): Map<String, String> {
        val snapshot = ProfilerCollector.finishVisit(visitId) ?: return emptyMap()
        return mapOf(
            "frames" to snapshot.totalFrames.toString(),
            "janky frames" to snapshot.jankyFrames.toString(),
            "jank" to (snapshot.jankPercent?.let { "%.1f%%".format(it) } ?: "unavailable"),
        )
    }
}
