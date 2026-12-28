package com.apptrace.feature.lifecycle

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.lifecycle.ui.LifecycleEventsScreen

class LifecyclePlugin : DeviceStudioPlugin {
    override val key: String = "lifecycle"
    override val label: String = "Lifecycle"
    override val description: String = "Records Activity lifecycle transitions and foreground durations."
    override val icon: ImageVector = Icons.Rounded.Timeline
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    init { DeviceStudioVisitManager.registerHistoryClearer(key) { ActivityLifecycleTracker.clearHistory() } }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LifecycleEventsScreen(palette = palette, onIntent = onIntent)
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LifecycleEventsScreen(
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
        LifecycleEventsScreen(
            palette = palette,
            searchQuery = searchQuery,
            clearTrigger = clearTrigger,
            onIntent = onIntent,
        )
    }

    override fun onVisitStarted(visitId: String) {
        ActivityLifecycleTracker.startVisit(visitId)
    }

    override fun onVisitEnded(visitId: String): Map<String, String> {
        val snapshot = ActivityLifecycleTracker.finishVisit(visitId) ?: return emptyMap()
        return mapOf(
            "events" to snapshot.entries.size.toString(),
            "activityNames" to snapshot.entries.map { it.activityName }.distinct().size.toString(),
        )
    }
}
