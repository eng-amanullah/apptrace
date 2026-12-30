package com.apptrace.interfaces.simple.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.ClearFeedConfirmSheet
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.FloatingMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import com.apptrace.feature.tools.devtools.FeatureFlagRegistry
import com.apptrace.interfaces.simple.composable.SimpleFloatingDock
import com.apptrace.interfaces.simple.composable.SimpleTopNavBar
import com.apptrace.interfaces.simple.model.SimpleStorageCategory
import com.apptrace.interfaces.simple.navigation.SimpleCurlRunnerRoute
import com.apptrace.interfaces.simple.navigation.SimpleFeatureFlagsRoute
import com.apptrace.interfaces.simple.navigation.SimpleLeaksRoute
import com.apptrace.interfaces.simple.navigation.SimpleLogsRoute
import com.apptrace.interfaces.simple.navigation.SimplePerformanceRoute
import com.apptrace.interfaces.simple.navigation.SimpleStorageBrowserRoute
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleConstants
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData
import com.apptrace.leaks.utils.LeakWatcher
import com.apptrace.logcat.utils.LogcatBuffer
import com.apptrace.profiler.ProfilerCollector

/**
 * Root shell for AppTrace Simple mode hosting the 3 dock screens
 * (Live Stream, Tools & Mocks, Settings) plus either the centered floating pill dock
 * or the top segmented navigation pill bar.
 */
@Composable
internal fun SimpleInspectorShell(
    state: InspectorState,
    palette: AppTracePalette,
    availableInterfaces: List<AppTraceInterfaceSpec>,
    onIntent: (InspectorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(key1 = context) {
        context.getSharedPreferences(SimpleConstants.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var selectedTab by rememberSaveable {
        mutableIntStateOf(value = SimpleConstants.TAB_LIVE)
    }
    var navMode by rememberSaveable {
        mutableIntStateOf(value = prefs.getInt(SimpleConstants.KEY_NAV_MODE, SimpleConstants.NAV_BOTTOM))
    }
    var activeEnvPreset by remember {
        mutableStateOf(
            value = prefs.getString(SimpleConstants.KEY_ENV_PRESET, SimpleConstants.ENV_PRESETS.first())
                ?: SimpleConstants.ENV_PRESETS.first(),
        )
    }
    var overlayGranted by remember {
        mutableStateOf(
            value = !isInPreview && AppTracePermissionUtils.canDrawOverlays(context = context),
        )
    }
    var notificationsGranted by remember {
        mutableStateOf(
            value = !isInPreview && AppTracePermissionUtils.hasNotificationPermission(context = context),
        )
    }
    var showClearConfirm by remember { mutableStateOf(value = false) }

    val logEntries by LogcatBuffer.entries.collectAsState()
    val leaks by LeakWatcher.leaks.collectAsState()
    val perfMetrics by ProfilerCollector.live.collectAsState()
    val featureFlags by FeatureFlagRegistry.flags.collectAsState()

    val logErrorCount = remember(key1 = logEntries) {
        logEntries.count { it.level.equals("E", ignoreCase = true) || it.level.equals("A", ignoreCase = true) }
    }
    val activeFlagCount = remember(key1 = featureFlags) {
        featureFlags.count { flag ->
            flag.effectiveValue.equals("true", ignoreCase = true) || flag.isOverridden
        }
    }

    DisposableEffect(key1 = lifecycleOwner, key2 = context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !isInPreview) {
                overlayGranted = AppTracePermissionUtils.canDrawOverlays(context = context)
                notificationsGranted = AppTracePermissionUtils.hasNotificationPermission(context = context)
                activeEnvPreset = prefs.getString(
                    SimpleConstants.KEY_ENV_PRESET,
                    SimpleConstants.ENV_PRESETS.first(),
                ) ?: SimpleConstants.ENV_PRESETS.first()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    val triggerClear: () -> Unit = {
        if (state.settings.confirmBeforeClear) {
            showClearConfirm = true
        } else {
            onIntent(InspectorIntent.ClearFeed)
        }
    }

    val topNavContent: (@Composable () -> Unit)? = if (navMode == SimpleConstants.NAV_TOP) {
        {
            SimpleTopNavBar(
                selectedTab = selectedTab,
                palette = palette,
                onSelectTab = { selectedTab = it },
            )
        }
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        when (selectedTab) {
            SimpleConstants.TAB_LIVE -> SimpleLiveStreamScreen(
                logs = state.logs,
                events = state.events,
                palette = palette,
                onInspectNetwork = { log ->
                    onIntent(InspectorIntent.OpenNetworkDetail(log = log))
                },
                onMock200 = { log ->
                    val rule = SimpleFormatters.createQuickMock200(log = log)
                    onIntent(InspectorIntent.AddMockRule(rule = rule))
                },
                onCopyCurl = { log ->
                    onIntent(InspectorIntent.CopyText(label = "cURL", text = log.toCurl()))
                },
                onOpenEvent = { event ->
                    onIntent(InspectorIntent.OpenEventDetail(event = event))
                },
                onRunCurl = {
                    onIntent(InspectorIntent.PushRoute(route = SimpleCurlRunnerRoute()))
                },
                onClearClick = triggerClear,
                topBarContent = topNavContent,
            )

            SimpleConstants.TAB_TOOLS -> SimpleToolsScreen(
                simulationMode = state.settings.networkSimulationMode,
                mockRules = state.mockRules,
                dbTables = state.dbTables,
                logErrorCount = logErrorCount,
                leakCount = leaks.size,
                liveFps = perfMetrics.fps,
                activeEnvPreset = activeEnvPreset,
                activeFlagCount = activeFlagCount,
                palette = palette,
                onAddMock = {
                    onIntent(InspectorIntent.PushRoute(route = MockEditorRoute()))
                },
                onSelectSpeed = { mode ->
                    onIntent(
                        InspectorIntent.UpdateSettings { cur ->
                            cur.copy(networkSimulationMode = mode)
                        },
                    )
                },
                onEditMock = { rule ->
                    onIntent(InspectorIntent.PushRoute(route = MockEditorRoute(existingRule = rule)))
                },
                onToggleMock = { id ->
                    onIntent(InspectorIntent.ToggleMockRule(id = id))
                },
                onOpenStorageCategory = { category ->
                    val tab = if (category == SimpleStorageCategory.PREFS) {
                        SimpleConstants.STORAGE_TAB_PREFS
                    } else {
                        SimpleConstants.STORAGE_TAB_SQLITE
                    }
                    onIntent(InspectorIntent.PushRoute(route = SimpleStorageBrowserRoute(initialTab = tab)))
                },
                onOpenCurlRunner = {
                    onIntent(InspectorIntent.PushRoute(route = SimpleCurlRunnerRoute()))
                },
                onOpenLogs = {
                    onIntent(InspectorIntent.PushRoute(route = SimpleLogsRoute))
                },
                onOpenLeaks = {
                    onIntent(InspectorIntent.PushRoute(route = SimpleLeaksRoute))
                },
                onOpenPerformance = {
                    onIntent(InspectorIntent.PushRoute(route = SimplePerformanceRoute))
                },
                onOpenFeatureFlags = {
                    onIntent(InspectorIntent.PushRoute(route = SimpleFeatureFlagsRoute))
                },
                topBarContent = topNavContent,
            )

            else -> SimpleSettingsScreen(
                settings = state.settings,
                alertCount = state.alertCount,
                navMode = navMode,
                overlayGranted = overlayGranted,
                notificationsGranted = notificationsGranted,
                availableInterfaces = availableInterfaces,
                palette = palette,
                onSelectInterface = { id ->
                    onIntent(
                        InspectorIntent.UpdateSettings { cur ->
                            cur.copy(interfaceId = id)
                        },
                    )
                },
                onSelectNavMode = { nextMode ->
                    navMode = nextMode
                    prefs.edit { putInt(SimpleConstants.KEY_NAV_MODE, nextMode) }
                },
                onToggleBubble = { enable ->
                    if (!enable) {
                        onIntent(
                            InspectorIntent.UpdateSettings { cur ->
                                cur.copy(floatingBubbleEnabled = false)
                            },
                        )
                    } else {
                        val hasOverlay = AppTracePermissionUtils.canDrawOverlays(context = context)
                        val hasNotif = AppTracePermissionUtils.hasNotificationPermission(context = context)
                        when {
                            !hasOverlay -> AppTracePermissionUtils.openOverlaySettings(context = context)
                            !hasNotif -> AppTracePermissionUtils.openNotificationSettings(context = context)
                            else -> onIntent(
                                InspectorIntent.UpdateSettings { cur ->
                                    cur.copy(
                                        floatingBubbleEnabled = true,
                                        floatingMode = FloatingMode.SYSTEM_BUBBLE,
                                    )
                                },
                            )
                        }
                    }
                },
                onToggleBiometric = { enable ->
                    if (!AppTracePermissionUtils.canAuthenticateBiometric(context = context)) {
                        AppTraceMessageBus.show(
                            text = context.getString(R.string.apptrace_lock_not_available),
                            isLong = false,
                        )
                    } else {
                        AppTracePermissionUtils.authenticateBiometric(
                            context = context,
                            title = context.getString(R.string.apptrace_lock_title),
                            subtitle = context.getString(R.string.apptrace_lock_subtitle),
                            fallbackError = context.getString(R.string.apptrace_lock_error),
                            onSuccess = {
                                onIntent(
                                    InspectorIntent.UpdateSettings { cur ->
                                        cur.copy(biometricLockEnabled = enable)
                                    },
                                )
                            },
                            onError = { message ->
                                AppTraceMessageBus.show(text = message, isLong = false)
                            },
                        )
                    }
                },
                onToggleHideSecrets = { enable ->
                    onIntent(
                        InspectorIntent.UpdateSettings { cur ->
                            cur.copy(redactSensitiveHeaders = enable)
                        },
                    )
                },
                onOpenOverlaySettings = {
                    AppTracePermissionUtils.openOverlaySettings(context = context)
                },
                onOpenNotificationSettings = {
                    AppTracePermissionUtils.openNotificationSettings(context = context)
                },
                onClearAllLogs = triggerClear,
                topBarContent = topNavContent,
            )
        }

        if (navMode == SimpleConstants.NAV_BOTTOM) {
            SimpleFloatingDock(
                selectedTab = selectedTab,
                palette = palette,
                onSelectTab = { selectedTab = it },
                modifier = Modifier
                    .align(alignment = Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
            )
        }
    }

    if (showClearConfirm) {
        ClearFeedConfirmSheet(
            apiCount = state.logs.size,
            eventCount = state.events.size,
            palette = palette,
            onDismiss = { showClearConfirm = false },
            onConfirmClear = { doNotAskAgain ->
                showClearConfirm = false
                if (doNotAskAgain) {
                    onIntent(
                        InspectorIntent.UpdateSettings { cur ->
                            cur.copy(confirmBeforeClear = false)
                        },
                    )
                }
                onIntent(InspectorIntent.ClearFeed)
            },
        )
    }
}

private val shellPreviewInterfaces = listOf(
    AppTraceInterfaceSpec(
        id = "alt",
        titleRes = R.string.apptrace_settings_interface_title,
        descriptionRes = R.string.apptrace_settings_interface_subtitle,
        lightPalette = AppTracePalette.Light,
        darkPalette = AppTracePalette.Dark,
        isDefault = true,
    ),
    AppTraceInterfaceSpec(
        id = "simple",
        titleRes = R.string.apptrace_settings_interface_simple,
        descriptionRes = R.string.apptrace_settings_interface_simple_desc,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ),
)

@Preview(name = "SimpleInspectorShell — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleInspectorShellLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleInspectorShell(
            state = InspectorState(
                logs = SimplePreviewData.logs,
                events = SimplePreviewData.events,
                mockRules = SimplePreviewData.mockRules,
                dbTables = SimplePreviewData.dbTables,
                settings = AppTraceSettings(interfaceId = "simple"),
            ),
            palette = LocalAppTracePalette.current,
            availableInterfaces = shellPreviewInterfaces,
            onIntent = {},
        )
    }
}

@Preview(name = "SimpleInspectorShell — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleInspectorShellDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleInspectorShell(
            state = InspectorState(
                logs = SimplePreviewData.logs,
                events = SimplePreviewData.events,
                mockRules = SimplePreviewData.mockRules,
                dbTables = SimplePreviewData.dbTables,
                settings = AppTraceSettings(interfaceId = "simple"),
            ),
            palette = LocalAppTracePalette.current,
            availableInterfaces = shellPreviewInterfaces,
            onIntent = {},
        )
    }
}
