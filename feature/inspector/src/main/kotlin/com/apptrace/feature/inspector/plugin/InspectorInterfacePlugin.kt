package com.apptrace.feature.inspector.plugin

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.contract.InspectorHubEvent
import com.apptrace.feature.inspector.contract.InspectorHubState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.navigation.InspectorRoute
import com.apptrace.feature.inspector.utils.HubTabContent

/**
 * Shared render inputs provided to any registered [InspectorInterfacePlugin] hub screen.
 */
data class InspectorHubRenderContext(
    val state: InspectorState,
    val hubState: InspectorHubState,
    val title: String,
    val showSettingsTab: Boolean,
    val palette: AppTracePalette,
    val availableInterfaces: List<AppTraceInterfaceSpec>,
    val feedTab: HubTabContent?,
    val mocksTab: HubTabContent?,
    val dbTab: HubTabContent?,
    val curlTab: HubTabContent?,
    val settingsTab: HubTabContent?,
    val onEvent: (InspectorHubEvent) -> Unit,
    val onIntent: (InspectorIntent) -> Unit,
)

/**
 * Shared render inputs provided to any registered [InspectorInterfacePlugin] route override.
 */
data class InspectorRouteRenderContext(
    val state: InspectorState,
    val palette: AppTracePalette,
    val onIntent: (InspectorIntent) -> Unit,
)

/**
 * Contract for a fully isolated, pluggable AppTrace Inspector interface.
 *
 * Adding a new interface only requires implementing this contract and registering it in
 * [InspectorInterfaceRegistry]. Removing one only requires deleting its registration line
 * and package—no other interface or settings screen is affected.
 */
interface InspectorInterfacePlugin {
    /** Metadata and light/dark color palettes for this interface. */
    val spec: AppTraceInterfaceSpec

    /** Renders the root hub shell when no detail route is on top of the stack. */
    @Composable
    fun RenderHub(context: InspectorHubRenderContext)

    /** Returns `true` if this plugin provides a custom full-screen UI for [route]. */
    fun handlesRoute(route: InspectorRoute): Boolean = false

    /** Renders a custom screen for [route] when [handlesRoute] returns `true`. */
    @Composable
    fun RenderRoute(
        route: InspectorRoute,
        context: InspectorRouteRenderContext,
    ) {
        // Default: delegates to shared InspectorRouteRegistry.
    }

    /** Returns `true` if this plugin provides a custom biometric lock gate UI. */
    fun hasCustomBiometricLock(): Boolean = false

    /** Renders a custom biometric lock gate when [hasCustomBiometricLock] returns `true`. */
    @Composable
    fun RenderBiometricLock(
        palette: AppTracePalette,
        hostAppName: String,
        hiddenCount: Int,
        gracePeriodLabel: String,
        errorMessage: String?,
        onRetryBiometric: () -> Unit,
        onUseDeviceCredential: () -> Unit,
        onReturnToHost: () -> Unit,
    ) {
        // Default: delegates to shared BiometricLockGateContent.
    }
}
