package com.apptrace.interfaces.simple

import androidx.compose.runtime.Composable
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceBubbleAppearance
import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.DbTableDetailRoute
import com.apptrace.feature.inspector.navigation.EventDetailRoute
import com.apptrace.feature.inspector.navigation.InspectorRoute
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
import com.apptrace.feature.inspector.plugin.InspectorHubRenderContext
import com.apptrace.feature.inspector.plugin.InspectorInterfacePlugin
import com.apptrace.feature.inspector.plugin.InspectorRouteRenderContext
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.interfaces.simple.navigation.SimpleCurlRunnerRoute
import com.apptrace.interfaces.simple.navigation.SimpleFeatureFlagsRoute
import com.apptrace.interfaces.simple.navigation.SimpleLeaksRoute
import com.apptrace.interfaces.simple.navigation.SimpleLogsRoute
import com.apptrace.interfaces.simple.navigation.SimplePerformanceRoute
import com.apptrace.interfaces.simple.navigation.SimpleStorageBrowserRoute
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.ui.SimpleBiometricLockScreen
import com.apptrace.interfaces.simple.ui.SimpleCrashDetailScreen
import com.apptrace.interfaces.simple.ui.SimpleCurlRunnerScreen
import com.apptrace.interfaces.simple.ui.SimpleFeatureFlagsScreen
import com.apptrace.interfaces.simple.ui.SimpleInspectorShell
import com.apptrace.interfaces.simple.ui.SimpleLeaksScreen
import com.apptrace.interfaces.simple.ui.SimpleLogsScreen
import com.apptrace.interfaces.simple.ui.SimpleMockEditorScreen
import com.apptrace.interfaces.simple.ui.SimplePerformanceScreen
import com.apptrace.interfaces.simple.ui.SimpleRequestDetailScreen
import com.apptrace.interfaces.simple.ui.SimpleStorageBrowserScreen
import com.apptrace.interfaces.simple.util.SimpleConstants
import com.apptrace.interfaces.simple.util.SimpleFormatters

/**
 * Pluggable interface plugin for the calm 3-tab AppTrace Simple inspector.
 * Owns all Simple hub, detail, tool, and biometric lock screens using the same
 * business logic providers as Classic while staying completely isolated from `:interfaces:classic`.
 */
object SimpleInspectorInterfacePlugin : InspectorInterfacePlugin {
    const val ID: String = "simple"

    override val spec: AppTraceInterfaceSpec = AppTraceInterfaceSpec(
        id = ID,
        titleRes = R.string.apptrace_settings_interface_simple,
        descriptionRes = R.string.apptrace_settings_interface_simple_desc,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
        isDefault = false,
        bubbleAppearance = AppTraceBubbleAppearance.Simple,
    )

    @Composable
    override fun RenderHub(context: InspectorHubRenderContext) {
        SimpleInspectorShell(
            state = context.state,
            palette = context.palette,
            availableInterfaces = context.availableInterfaces,
            onIntent = context.onIntent,
        )
    }

    override fun hasCustomBiometricLock(): Boolean = true

    @Composable
    override fun RenderBiometricLock(
        palette: AppTracePalette,
        hostAppName: String,
        hiddenCount: Int,
        gracePeriodLabel: String,
        errorMessage: String?,
        onRetryBiometric: () -> Unit,
        onUseDeviceCredential: () -> Unit,
        onReturnToHost: () -> Unit,
    ) {
        SimpleBiometricLockScreen(
            hiddenCount = hiddenCount,
            errorMessage = errorMessage,
            palette = palette,
            onUnlock = onRetryBiometric,
            onUseDeviceCredential = onUseDeviceCredential,
            onReturnToApp = onReturnToHost,
        )
    }

    override fun handlesRoute(route: InspectorRoute): Boolean = when (route) {
        is NetworkDetailRoute,
        is EventDetailRoute,
        is MockEditorRoute,
        is DbTableDetailRoute,
        is SimpleCurlRunnerRoute,
        SimpleLogsRoute,
        SimpleLeaksRoute,
        SimplePerformanceRoute,
        SimpleFeatureFlagsRoute,
        is SimpleStorageBrowserRoute,
        -> true

        else -> false
    }

    @Composable
    override fun RenderRoute(
        route: InspectorRoute,
        context: InspectorRouteRenderContext,
    ) {
        when (route) {
            is NetworkDetailRoute -> {
                val redactedHeaders = InspectorActivityHolder.redactedHeadersProvider?.invoke()
                    ?: AppTraceConstants.DEFAULT_REDACTED_HEADERS
                SimpleRequestDetailScreen(
                    log = route.log,
                    redactSensitiveHeaders = context.state.settings.redactSensitiveHeaders,
                    redactedHeaders = redactedHeaders,
                    palette = context.palette,
                    loadBodies = InspectorActivityHolder.networkBodyLoader,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                    onShareText = { subject, text ->
                        context.onIntent(
                            InspectorIntent.ShareText(
                                subject = subject,
                                text = text,
                            ),
                        )
                    },
                    onMock200 = { log ->
                        context.onIntent(
                            InspectorIntent.AddMockRule(
                                rule = SimpleFormatters.createQuickMock200(log = log),
                            ),
                        )
                    },
                    onOpenCurl = { curl ->
                        context.onIntent(
                            InspectorIntent.PushRoute(
                                route = SimpleCurlRunnerRoute(initialCommand = curl),
                            ),
                        )
                    },
                    onCopyText = { label, text ->
                        context.onIntent(InspectorIntent.CopyText(label = label, text = text))
                    },
                )
            }

            is EventDetailRoute -> {
                SimpleCrashDetailScreen(
                    event = route.event,
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                    onCopyTrace = { text ->
                        context.onIntent(InspectorIntent.CopyText(label = "Stack trace", text = text))
                    },
                    onShareTrace = { subject, text ->
                        context.onIntent(InspectorIntent.ShareText(subject = subject, text = text))
                    },
                )
            }

            is MockEditorRoute -> {
                SimpleMockEditorScreen(
                    existingRule = route.existingRule,
                    draft = route.draft,
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                    onSave = { rule ->
                        context.onIntent(InspectorIntent.AddMockRule(rule = rule))
                        context.onIntent(InspectorIntent.PopRoute)
                    },
                    onDelete = if (route.existingRule != null) {
                        { rule ->
                            context.onIntent(InspectorIntent.RemoveMockRule(id = rule.id))
                            context.onIntent(InspectorIntent.PopRoute)
                        }
                    } else {
                        null
                    },
                    allRules = context.state.mockRules,
                    onUnsave = { duplicates ->
                        duplicates.forEach { rule ->
                            context.onIntent(InspectorIntent.RemoveMockRule(id = rule.id))
                        }
                        context.onIntent(InspectorIntent.PopRoute)
                    },
                )
            }

            is DbTableDetailRoute -> {
                SimpleStorageBrowserScreen(
                    tables = context.state.dbTables,
                    initialTab = if (route.isPreference) {
                        SimpleConstants.STORAGE_TAB_PREFS
                    } else {
                        SimpleConstants.STORAGE_TAB_SQLITE
                    },
                    initialTable = route.table,
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                    onCopyValue = { label, value ->
                        context.onIntent(InspectorIntent.CopyText(label = label, text = value))
                    },
                    onClearTable = { name ->
                        context.onIntent(InspectorIntent.ClearDbTable(name = name))
                    },
                )
            }

            is SimpleStorageBrowserRoute -> {
                SimpleStorageBrowserScreen(
                    tables = context.state.dbTables,
                    initialTab = route.initialTab,
                    initialTable = null,
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                    onCopyValue = { label, value ->
                        context.onIntent(InspectorIntent.CopyText(label = label, text = value))
                    },
                    onClearTable = { name ->
                        context.onIntent(InspectorIntent.ClearDbTable(name = name))
                    },
                )
            }

            is SimpleCurlRunnerRoute -> {
                SimpleCurlRunnerScreen(
                    initialCommand = route.initialCommand,
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                    onCopyBody = { body ->
                        context.onIntent(InspectorIntent.CopyText(label = "Response body", text = body))
                    },
                )
            }

            SimpleLogsRoute -> {
                SimpleLogsScreen(
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                )
            }

            SimpleLeaksRoute -> {
                SimpleLeaksScreen(
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                )
            }

            SimplePerformanceRoute -> {
                SimplePerformanceScreen(
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                )
            }

            SimpleFeatureFlagsRoute -> {
                SimpleFeatureFlagsScreen(
                    palette = context.palette,
                    onBack = { context.onIntent(InspectorIntent.PopRoute) },
                )
            }
        }
    }
}
