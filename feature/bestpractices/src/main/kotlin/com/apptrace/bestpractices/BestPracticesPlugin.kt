package com.apptrace.bestpractices

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.bestpractices.ui.BestPracticesScreen
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Host App UI Plugin registering Best Practices inside Device Studio.
 * Uses only the public SDK Analyzer Facade.
 */
class BestPracticesPlugin : DeviceStudioPlugin {
    override val key: String = KEY
    override val label: String = "Best Practices"
    override val description: String = "Offline code analyzer, SOLID/Compose/Security rules, and file recommendations."
    override val icon: ImageVector = Icons.Rounded.VerifiedUser
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        ContentWithSearchQuery(
            palette = palette,
            searchVisible = false,
            searchQuery = "",
            onSearchQueryChanged = {},
            clearTrigger = 0,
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
        BestPracticesScreen(
            palette = palette,
            searchQuery = searchQuery,
            clearTrigger = clearTrigger,
            onIntent = onIntent,
        )
    }

    companion object {
        const val KEY = "bestpractices"
    }
}
