package com.apptrace.feature.mockstudio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.mockstudio.contract.MockStudioEffect

/**
 * Stateful entry point connecting [MockStudioViewModel] to [MockStudioContent].
 */
@Composable
fun MockStudioScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
    viewModel: MockStudioViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.attachStorageDir(context.applicationContext.filesDir)
        viewModel.effects.collect { effect ->
            when (effect) {
                is MockStudioEffect.CopyText -> {
                    onIntent(InspectorIntent.CopyText(label = effect.label, text = effect.text))
                }
            }
        }
    }

    MockStudioContent(
        state = state,
        palette = palette,
        searchQuery = searchQuery,
        onEvent = viewModel::onEvent,
    )
}
