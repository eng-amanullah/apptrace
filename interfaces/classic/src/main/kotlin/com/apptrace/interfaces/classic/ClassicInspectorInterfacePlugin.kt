package com.apptrace.interfaces.classic

import androidx.compose.runtime.Composable
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.plugin.InspectorHubRenderContext
import com.apptrace.feature.inspector.plugin.InspectorInterfacePlugin
import com.apptrace.feature.inspector.ui.InspectorHubContent

/**
 * Pluggable interface plugin for the default 5-tab AppTrace Classic inspector.
 */
object ClassicInspectorInterfacePlugin : InspectorInterfacePlugin {
    const val ID: String = AppTraceConstants.DEFAULT_INTERFACE_ID

    override val spec: AppTraceInterfaceSpec = AppTraceInterfaceSpec(
        id = ID,
        titleRes = R.string.apptrace_settings_interface_classic,
        descriptionRes = R.string.apptrace_settings_interface_classic_desc,
        lightPalette = AppTracePalette.Light,
        darkPalette = AppTracePalette.Dark,
        isDefault = true,
    )

    @Composable
    override fun RenderHub(context: InspectorHubRenderContext) {
        InspectorHubContent(
            state = context.state,
            hubState = context.hubState,
            title = context.title,
            showSettingsTab = context.showSettingsTab,
            palette = context.palette,
            feedTab = context.feedTab,
            mocksTab = context.mocksTab,
            dbTab = context.dbTab,
            curlTab = context.curlTab,
            settingsTab = context.settingsTab,
            onEvent = context.onEvent,
            onIntent = context.onIntent,
        )
    }
}
