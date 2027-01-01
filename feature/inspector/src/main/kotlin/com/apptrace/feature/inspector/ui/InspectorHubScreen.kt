package com.apptrace.feature.inspector.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.AppTraceMessageHost
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.LocalAppTraceSettings
import com.apptrace.core.ui.theme.ProvideAppTraceLanguage
import com.apptrace.core.ui.utils.safeCopyToClipboard
import com.apptrace.core.ui.utils.safeSharePlainText
import com.apptrace.feature.inspector.mvi.InspectorEffect
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.mvi.InspectorUserMessage
import com.apptrace.feature.inspector.navigation.DbTableDetailRoute
import com.apptrace.feature.inspector.navigation.DeviceStudioRoute
import com.apptrace.feature.inspector.navigation.EventDetailRoute
import com.apptrace.feature.inspector.navigation.InspectorRoute
import com.apptrace.feature.inspector.navigation.InspectorRouteRegistry
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
import com.apptrace.feature.inspector.navigation.PreferenceValueDetailRoute
import com.apptrace.feature.inspector.navigation.WebStudioRoute
import com.apptrace.feature.inspector.plugin.InspectorHubRenderContext
import com.apptrace.feature.inspector.plugin.InspectorInterfaceRegistry
import com.apptrace.feature.inspector.plugin.InspectorRouteRenderContext
import com.apptrace.feature.inspector.utils.HubTabContent
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.utils.shareExportFile

/**
 * Stateful Route for the Inspector Hub.
 * Owns [InspectorHubViewModel], collects [InspectorStore] effects, handles detail navigation,
 * and delegates rendering to the active plugin from [InspectorInterfaceRegistry].
 */
@Composable
fun InspectorHubScreen(
    store: InspectorStore,
    title: String = stringResource(id = R.string.apptrace_app_name),
    showSettingsTab: Boolean = true,
    isolateNavigation: Boolean = false,
    feedTab: HubTabContent? = InspectorActivityHolder.feedTab,
    mocksTab: HubTabContent? = InspectorActivityHolder.mocksTab,
    dbTab: HubTabContent? = InspectorActivityHolder.dbTab,
    curlTab: HubTabContent? = InspectorActivityHolder.curlTab,
    settingsTab: HubTabContent? = InspectorActivityHolder.settingsTab,
    routes: InspectorRouteRegistry = InspectorActivityHolder.routes,
    interfaces: InspectorInterfaceRegistry = InspectorActivityHolder.interfaces,
    viewModel: InspectorHubViewModel = viewModel(),
) {
    val routeStateHolder = rememberSaveableStateHolder()
    val state by store.state.collectAsState()
    val hubState by viewModel.state.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Isolated navigation state for the OS Bubble so it always starts on Activity
    // and never mirrors or mutates the full-screen AppTrace activity's tab or back stack.
    var localHubTab by remember { mutableIntStateOf(value = 0) }
    var localFeedPage by remember { mutableIntStateOf(value = 0) }
    var localDbTab by remember { mutableIntStateOf(value = 0) }
    var localCurlTab by remember { mutableIntStateOf(value = 0) }
    var localRouteStack by remember { mutableStateOf<List<InspectorRoute>>(value = emptyList()) }

    val effectiveState = if (isolateNavigation) {
        state.copy(
            activeHubTab = localHubTab,
            activeFeedPageIndex = localFeedPage,
            activeDbTab = localDbTab,
            activeCurlTab = localCurlTab,
            routeStack = localRouteStack,
        )
    } else {
        state
    }

    val currentRouteKeys = remember(key1 = effectiveState.routeStack) {
        effectiveState.routeStack.mapTo(mutableSetOf()) { it.saveableStateKey() }
    }
    var previousRouteKeys by remember { mutableStateOf(value = emptySet<String>()) }
    LaunchedEffect(key1 = currentRouteKeys) {
        val removedKeys = previousRouteKeys - currentRouteKeys
        removedKeys.forEach { key ->
            if (key.isDetailRouteKey()) {
                routeStateHolder.removeState(key = key)
            }
        }
        previousRouteKeys = currentRouteKeys
    }

    val dispatch: (InspectorIntent) -> Unit = { intent ->
        when (intent) {
            is InspectorIntent.OpenNetworkDetail -> {
                routeStateHolder.removeState(key = networkDetailSaveableKey(logId = intent.log.id))
            }
            is InspectorIntent.OpenEventDetail -> {
                routeStateHolder.removeState(key = eventDetailSaveableKey(eventId = intent.event.id))
            }
            else -> Unit
        }
        if (isolateNavigation) {
            when (intent) {
                is InspectorIntent.SelectHubTab -> localHubTab = intent.index
                is InspectorIntent.SelectFeedPage -> localFeedPage = intent.pageIndex
                is InspectorIntent.SelectDbTab -> localDbTab = intent.index
                is InspectorIntent.SelectCurlTab -> localCurlTab = intent.index
                is InspectorIntent.PushRoute -> localRouteStack = localRouteStack + intent.route
                InspectorIntent.PopRoute -> if (localRouteStack.isNotEmpty()) {
                    localRouteStack = localRouteStack.dropLast(n = 1)
                }
                is InspectorIntent.OpenNetworkDetail -> {
                    localRouteStack = localRouteStack + NetworkDetailRoute(log = intent.log)
                    store.dispatch(intent = InspectorIntent.MarkItemSeen(itemId = "log_${intent.log.id}"))
                }
                is InspectorIntent.OpenEventDetail -> {
                    localRouteStack = localRouteStack + EventDetailRoute(event = intent.event)
                    store.dispatch(intent = InspectorIntent.MarkItemSeen(itemId = "ev_${intent.event.id}"))
                }
                else -> store.dispatch(intent = intent)
            }
        } else {
            store.dispatch(intent = intent)
        }
    }

    BackHandler(enabled = effectiveState.currentRoute != null) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        dispatch(InspectorIntent.PopRoute)
    }

    LaunchedEffect(
        key1 = effectiveState.currentRoute,
        key2 = effectiveState.activeHubTab,
        key3 = Triple(effectiveState.activeFeedPageIndex, effectiveState.activeDbTab, effectiveState.activeCurlTab),
    ) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(key1 = store) {
        store.effects.collect { effect ->
            when (effect) {
                is InspectorEffect.ShowMessage -> AppTraceMessageBus.show(
                    text = when (val message = effect.message) {
                        InspectorUserMessage.FeedCleared -> {
                            context.getString(R.string.apptrace_message_feed_cleared)
                        }

                        InspectorUserMessage.MockRuleSaved -> {
                            context.getString(R.string.apptrace_message_mock_rule_saved)
                        }

                        is InspectorUserMessage.Copied -> {
                            context.getString(
                                R.string.apptrace_message_copied_format,
                                message.label,
                            )
                        }
                    },
                    isLong = false,
                )

                is InspectorEffect.CopyToClipboard -> {
                    val copied = safeCopyToClipboard(
                        context = context,
                        label = effect.label,
                        text = effect.text,
                    )
                    if (copied) {
                        AppTraceMessageBus.show(
                            text = context.getString(
                                R.string.apptrace_message_copied_format,
                                effect.label,
                            ),
                            isLong = false,
                        )
                    }
                }

                is InspectorEffect.SharePlainText -> {
                    safeSharePlainText(
                        context = context,
                        subject = effect.subject,
                        text = effect.text,
                    )
                }

                is InspectorEffect.ShareFileContent -> {
                    shareExportFile(
                        context = context,
                        subject = effect.subject,
                        fileName = effect.fileName,
                        mimeType = effect.mimeType,
                        content = effect.content,
                    )
                }

                is InspectorEffect.OpenDeeplink -> {
                    runCatching {
                        val uri = effect.url.toUri()
                        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }.onFailure {
                        AppTraceMessageBus.show(
                            text = context.getString(R.string.apptrace_deeplink_launch_error, effect.url),
                            isLong = true,
                        )
                    }
                }
            }
        }
    }

    val activeInterface = interfaces.resolve(id = effectiveState.settings.interfaceId)
    val availableInterfaces = interfaces.specs
    ProvideAppTraceLanguage(language = state.settings.language) {
        AppTraceTheme(
            themeMode = state.settings.themeMode,
            lightPalette = interfaces.lightPaletteFor(id = state.settings.interfaceId),
            darkPalette = interfaces.darkPaletteFor(id = state.settings.interfaceId),
        ) {
            CompositionLocalProvider(
                LocalAppTraceSettings provides effectiveState.settings,
            ) {
                val palette = LocalAppTracePalette.current

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isTablet = this.maxWidth >= 640.dp
                    val currentRoute = effectiveState.currentRoute

                    if (isTablet && currentRoute != null && activeInterface != null) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(weight = 0.42f)
                                    .fillMaxSize(),
                            ) {
                                routeStateHolder.SaveableStateProvider(
                                    key = "inspector-hub:${activeInterface.spec.id}",
                                ) {
                                    activeInterface.RenderHub(
                                        context = InspectorHubRenderContext(
                                            state = effectiveState,
                                            hubState = hubState,
                                            title = title,
                                            showSettingsTab = showSettingsTab,
                                            palette = palette,
                                            availableInterfaces = availableInterfaces,
                                            feedTab = feedTab,
                                            mocksTab = mocksTab,
                                            dbTab = dbTab,
                                            curlTab = curlTab,
                                            settingsTab = settingsTab,
                                            onEvent = viewModel::onEvent,
                                            onIntent = dispatch,
                                        ),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(weight = 0.58f)
                                    .fillMaxSize(),
                            ) {
                                routeStateHolder.SaveableStateProvider(
                                    key = currentRoute.saveableStateKey(),
                                ) {
                                    if (activeInterface.handlesRoute(route = currentRoute)) {
                                        activeInterface.RenderRoute(
                                            route = currentRoute,
                                            context = InspectorRouteRenderContext(
                                                state = effectiveState,
                                                palette = palette,
                                                onIntent = dispatch,
                                            ),
                                        )
                                    } else {
                                        routes.Render(
                                            route = currentRoute,
                                            state = effectiveState,
                                            palette = palette,
                                            onIntent = dispatch,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (currentRoute != null) {
                        routeStateHolder.SaveableStateProvider(
                            key = currentRoute.saveableStateKey(),
                        ) {
                            if (activeInterface != null && activeInterface.handlesRoute(route = currentRoute)) {
                                activeInterface.RenderRoute(
                                    route = currentRoute,
                                    context = InspectorRouteRenderContext(
                                        state = effectiveState,
                                        palette = palette,
                                        onIntent = dispatch,
                                    ),
                                )
                            } else {
                                routes.Render(
                                    route = currentRoute,
                                    state = effectiveState,
                                    palette = palette,
                                    onIntent = dispatch,
                                )
                            }
                        }
                    } else if (activeInterface != null) {
                        routeStateHolder.SaveableStateProvider(
                            key = "inspector-hub:${activeInterface.spec.id}",
                        ) {
                            activeInterface.RenderHub(
                                context = InspectorHubRenderContext(
                                    state = effectiveState,
                                    hubState = hubState,
                                    title = title,
                                    showSettingsTab = showSettingsTab,
                                    palette = palette,
                                    availableInterfaces = availableInterfaces,
                                    feedTab = feedTab,
                                    mocksTab = mocksTab,
                                    dbTab = dbTab,
                                    curlTab = curlTab,
                                    settingsTab = settingsTab,
                                    onEvent = viewModel::onEvent,
                                    onIntent = dispatch,
                                ),
                            )
                        }
                    }
                    AppTraceMessageHost(palette = palette)
                }
            }
        }
    }
}

private const val NETWORK_DETAIL_KEY_PREFIX = "network-detail:"
private const val EVENT_DETAIL_KEY_PREFIX = "event-detail:"

private fun networkDetailSaveableKey(logId: String): String =
    NETWORK_DETAIL_KEY_PREFIX + logId

private fun eventDetailSaveableKey(eventId: String): String =
    EVENT_DETAIL_KEY_PREFIX + eventId

private fun String.isDetailRouteKey(): Boolean =
    startsWith(prefix = NETWORK_DETAIL_KEY_PREFIX) || startsWith(prefix = EVENT_DETAIL_KEY_PREFIX)

private fun InspectorRoute.saveableStateKey(): String = when (this) {
    is NetworkDetailRoute -> networkDetailSaveableKey(logId = log.id)
    is EventDetailRoute -> eventDetailSaveableKey(eventId = event.id)
    is MockEditorRoute -> "mock-editor:" + (existingRule?.id ?: draft?.id ?: "new")
    is DbTableDetailRoute -> "db-table:" + table.name
    is PreferenceValueDetailRoute -> "preference:$storeName:$prefKey"
    DeviceStudioRoute -> "device-studio"
    is WebStudioRoute -> "web-studio:" + (initialKey ?: "default")
    else -> this::class.qualifiedName ?: "inspector-route"
}
