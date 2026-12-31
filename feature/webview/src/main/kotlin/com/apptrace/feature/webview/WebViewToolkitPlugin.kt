package com.apptrace.feature.webview

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.webview.ui.WebViewToolkitScreen

/**
 * Device Studio plugin auto-discovered via reflection when `:feature:webview` is on classpath.
 */
class WebViewToolkitPlugin : DeviceStudioPlugin {
    override val key: String = "webview"
    override val label: String = "WebView"
    override val description: String = "WebView discovery, console, network, DOM, storage, security, JS bridge, and automation."
    override val icon: ImageVector = Icons.Rounded.Public
    override val artifactId: String = "feature-webview"
    override val supportsSearch: Boolean = true

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        WebViewToolkitScreen(palette = palette, onIntent = onIntent)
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
        WebViewToolkitScreen(
            palette = palette,
            searchQuery = searchQuery,
            onIntent = onIntent,
        )
    }
}
