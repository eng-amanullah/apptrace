package com.apptrace.feature.mockstudio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Web
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.mockstudio.ui.MockStudioScreen

/**
 * Optional Device Studio plugin auto-discovered via reflection when `:feature:mockstudio`
 * is added to the host app. Never required by core SDK or `:feature:webview`.
 */
class MockWebsiteStudioPlugin : DeviceStudioPlugin {
    override val key: String = "mockstudio"
    override val label: String = "Mock Site"
    override val description: String = "Optional local mock site builder, ZIP/URL importer, and asset-loader preview."
    override val icon: ImageVector = Icons.Rounded.Web
    override val artifactId: String = "feature-mockstudio"
    override val supportsSearch: Boolean = true

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        MockStudioScreen(palette = palette, onIntent = onIntent)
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
        MockStudioScreen(
            palette = palette,
            searchQuery = searchQuery,
            onIntent = onIntent,
        )
    }
}
