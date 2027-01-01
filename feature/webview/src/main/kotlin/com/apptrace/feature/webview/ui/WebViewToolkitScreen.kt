package com.apptrace.feature.webview.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioRegistry
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.webview.contract.WebViewToolkitEffect
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.engine.WebViewCompatibilityAnalyzer

/**
 * Stateful entry composable connecting [WebViewToolkitViewModel] to [WebViewToolkitContent].
 * Launches the optional Mock Website Studio plugin via reflection when installed.
 */
@Composable
fun WebViewToolkitScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
    viewModel: WebViewToolkitViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val studioTitle = stringResource(id = R.string.apptrace_mock_studio_title)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is WebViewToolkitEffect.CopyText -> {
                    onIntent(InspectorIntent.CopyText(label = effect.label, text = effect.text))
                }
                is WebViewToolkitEffect.ShowMessage -> Unit
            }
        }
    }

    WebViewToolkitContent(
        state = state,
        palette = palette,
        searchQuery = searchQuery,
        onEvent = { event ->
            viewModel.onEvent(
                event = event,
                compatibilityReportProvider = { WebViewCompatibilityAnalyzer.analyze(context = context.applicationContext) },
            )
        },
        onIntent = onIntent,
    )

    if (state.showMockStudioModal) {
        val studioPlugin: DeviceStudioPlugin? = DeviceStudioRegistry.discoverPlugins()
            .firstOrNull { it.key == "mockstudio" }
        if (studioPlugin != null) {
            CommonBottomSheet(
                title = studioTitle,
                palette = palette,
                onDismissRequest = { viewModel.onEvent(event = WebViewToolkitEvent.CloseMockStudio) },
            ) {
                studioPlugin.Content(palette = palette, onIntent = onIntent)
            }
        }
    }
}
