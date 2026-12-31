package com.apptrace.feature.inspector.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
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
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.composable.StudioBottomNavItem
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
 * Standalone Web Studio screen hosting Web & WebView tools (WebView Toolkit & Mock Website Studio).
 * Uses bottom bar tabs for switching between WebView & Mock Studio.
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

    val selectedPlugin = discoveredPlugins.firstOrNull { it.key == selectedKey } ?: discoveredPlugins.firstOrNull()

    BackHandler(onBack = onBack)

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_settings_web_studio_title),
        subtitle = selectedPlugin?.let { localizedWebPluginLabel(plugin = it) },
        palette = palette,
        onBackClick = onBack,
        bottomBar = {
            if (discoveredPlugins.size > 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surface)
                        .windowInsetsPadding(insets = WindowInsets.navigationBars.union(insets = WindowInsets.ime)),
                ) {
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        discoveredPlugins.forEach { plugin ->
                            StudioBottomNavItem(
                                label = localizedWebPluginLabel(plugin = plugin),
                                icon = plugin.icon,
                                selected = selectedPlugin?.key == plugin.key,
                                palette = palette,
                                onClick = { selectedKey = plugin.key },
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                    }
                }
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
                selectedPlugin.Content(palette = palette, onIntent = onIntent)
            } else {
                StudioModulesPanel(
                    knownSpecs = DeviceStudioRegistry.knownWebModules,
                    installedPlugins = emptyList(),
                    disabledKeys = emptySet(),
                    palette = palette,
                    onToggleEnabled = { _, _ -> },
                    onOpenPlugin = { key -> selectedKey = key },
                    onCopyDependency = { spec ->
                        val snippet = "debugImplementation(\"com.apptrace:${spec.artifactId}:0.0.4\")"
                        onIntent(InspectorIntent.CopyText(label = spec.artifactId, text = snippet))
                    },
                )
            }
        }
    }
}
