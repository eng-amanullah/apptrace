package com.apptrace.leaks

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.leaks.ui.LeaksScreen
import com.apptrace.leaks.utils.LeakWatcher

/**
 * Built-in Device Studio tab (`:feature:leaks`) providing lightweight Activity/object
 * memory leak detection inside AppTrace Device Studio.
 */
class LeaksPlugin : DeviceStudioPlugin {
    override val key: String = "leaks"
    override val label: String = "Leaks"
    override val description: String = "Detects destroyed Activities retained in memory after GC."
    override val icon: ImageVector = Icons.Rounded.BugReport
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true

    init { DeviceStudioVisitManager.registerHistoryClearer(key) { LeakWatcher.clearHistory() } }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LeaksScreen(palette = palette, onIntent = onIntent)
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
        LeaksScreen(
            palette = palette,
            searchQuery = searchQuery,
            onIntent = onIntent,
        )
    }

    override fun onVisitStarted(visitId: String) {
        LeakWatcher.startVisit(visitId)
    }

    override fun onVisitEnded(visitId: String): Map<String, String> {
        val snapshot = LeakWatcher.finishVisit(visitId) ?: return emptyMap()
        return mapOf(
            "reports" to snapshot.reports.size.toString(),
            "classes" to snapshot.reports.map { it.className }.distinct().size.toString(),
        )
    }
}
