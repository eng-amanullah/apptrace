package com.apptrace.logcat

import android.os.Process
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.logcat.ui.LogcatScreen
import com.apptrace.logcat.utils.LogcatBuffer

/**
 * Built-in Device Studio tab (`:feature:logcat`) providing a live host-app Logcat viewer.
 */
class LogcatPlugin : DeviceStudioPlugin {
    override val key: String = "logcat"
    override val label: String = "Logcat"
    override val description: String = "Live host-app logs filtered by level, tag, and message."
    override val icon: ImageVector = Icons.Rounded.Terminal
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    init { DeviceStudioVisitManager.registerHistoryClearer(key) { LogcatBuffer.clearHistory() } }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LogcatScreen(palette = palette, onIntent = onIntent)
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LogcatScreen(
            palette = palette,
            clearTrigger = clearTrigger,
            onIntent = onIntent,
        )
    }

    @Composable
    override fun ContentWithSearchQuery(
        palette: AppTracePalette,
        searchVisible: Boolean,
        searchQuery: String,
        onSearchQueryChanged: (String) -> Unit,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LogcatScreen(
            palette = palette,
            searchQuery = searchQuery,
            clearTrigger = clearTrigger,
            onIntent = onIntent,
        )
    }

    override fun onVisitStarted(visitId: String) {
        LogcatBuffer.startVisit(visitId)
        LogcatBuffer.start(pid = Process.myPid())
    }

    override fun onVisitEnded(visitId: String): Map<String, String> {
        val snapshot = LogcatBuffer.finishVisit(visitId) ?: return emptyMap()
        return mapOf("lines" to snapshot.entries.size.toString())
    }
}
