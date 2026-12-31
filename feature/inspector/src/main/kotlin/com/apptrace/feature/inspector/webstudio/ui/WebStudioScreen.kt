package com.apptrace.feature.inspector.webstudio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.composable.StudioModulesPanel
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioRegistry
import com.apptrace.feature.inspector.mvi.InspectorIntent

@Composable
private fun localizedWebPluginLabel(plugin: DeviceStudioPlugin): String = when (plugin.key) {
    "webview" -> stringResource(id = R.string.apptrace_studio_tab_webview)
    "mockstudio" -> stringResource(id = R.string.apptrace_studio_tab_mock_studio)
    else -> plugin.label
}

/**
 * Standalone Web Studio screen hosting Web & WebView tools.
 */
@Composable
fun WebStudioScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
    initialKey: String? = null,
) {
    val discoveredPlugins = remember {
        DeviceStudioRegistry.discoverWebPlugins()
    }
    var selectedKey by rememberSaveable(initialKey) {
        mutableStateOf<String?>(
            value = initialKey?.takeIf { k -> discoveredPlugins.any { it.key == k } }
                ?: discoveredPlugins.firstOrNull()?.key,
        )
    }
    var searchVisible by remember(selectedKey) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(selectedKey) { mutableStateOf("") }

    val selectedPlugin = discoveredPlugins.firstOrNull { it.key == selectedKey } ?: discoveredPlugins.firstOrNull()
    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary

    BackHandler(onBack = onBack)

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_settings_web_studio_title),
        subtitle = selectedPlugin?.let { localizedWebPluginLabel(plugin = it) },
        palette = palette,
        onBackClick = onBack,
        actions = {
            if (selectedPlugin?.supportsSearch == true) {
                IconButton(
                    onClick = {
                        val next = !searchVisible
                        searchVisible = next
                        if (!next) searchQuery = ""
                    },
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(
                            id = if (searchVisible) R.string.apptrace_studio_close_search else R.string.apptrace_studio_search,
                        ),
                        tint = headerIconTint,
                    )
                }
            }
            IconButton(
                onClick = {
                    val label = if (selectedKey == "mockstudio") "Mock Site" else "WebView"
                    onIntent(InspectorIntent.CopyText(label = label, text = "Snapshot Content"))
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_action_copy),
                    tint = headerIconTint,
                )
            }
        },
        headerBottomContent = {
            AnimatedVisibility(visible = searchVisible) {
                CommonSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = stringResource(id = R.string.apptrace_search_ellipsis),
                    palette = palette,
                    autoFocus = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = if (palette.isDark) palette.surface else palette.primary)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) {
            if (selectedPlugin != null) {
                selectedPlugin.ContentWithSearchQuery(
                    palette = palette,
                    searchVisible = searchVisible,
                    searchQuery = searchQuery,
                    onSearchQueryChanged = { searchQuery = it },
                    clearTrigger = 0,
                    onIntent = onIntent,
                )
            } else {
                StudioModulesPanel(
                    knownSpecs = DeviceStudioRegistry.knownWebModules,
                    installedPlugins = emptyList(),
                    disabledKeys = emptySet(),
                    palette = palette,
                    onToggleEnabled = { _, _ -> },
                    onOpenPlugin = { key -> selectedKey = key },
                    onCopyDependency = { spec ->
                        val snippet = "debugImplementation(\"com.apptrace:${spec.artifactId}:0.0.7\")"
                        onIntent(InspectorIntent.CopyText(label = spec.artifactId, text = snippet))
                    },
                )
            }
        }
    }
}
