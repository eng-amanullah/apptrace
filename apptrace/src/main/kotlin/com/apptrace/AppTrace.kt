package com.apptrace

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.utils.DomainUtils
import com.apptrace.core.common.utils.UrlUtils
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.network.AppTraceOkHttpInterceptor
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.service.alert.AndroidAlertFeedbackService
import com.apptrace.core.service.crash.AppTraceCrashHandler
import com.apptrace.core.service.notification.AppTraceNotificationService
import com.apptrace.core.service.watchdog.AppTraceAnrWatchdog
import com.apptrace.core.ui.theme.AppTraceBubbleAppearance
import com.apptrace.data.backup.ExternalBackupManager
import com.apptrace.data.repository.InMemoryLocalDbRepository
import com.apptrace.data.repository.InMemoryMockRuleRepository
import com.apptrace.data.repository.InMemoryNetworkLogRepository
import com.apptrace.data.repository.InMemorySettingsRepository
import com.apptrace.data.repository.InMemoryTraceEventRepository
import com.apptrace.data.repository.SharedPrefsSettingsRepository
import com.apptrace.data.scanner.AndroidLocalDbScanner
import com.apptrace.domain.listener.AppTraceCrashListener
import com.apptrace.domain.model.AppTraceBackupCodec
import com.apptrace.domain.model.AppTraceBackupSnapshot
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.DbTablePage
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.repository.AlertFeedbackService
import com.apptrace.domain.repository.AnrWatchdog
import com.apptrace.domain.repository.CrashHandler
import com.apptrace.domain.repository.LocalDbRepository
import com.apptrace.domain.repository.LocalDbScanner
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.NotificationService
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository
import com.apptrace.domain.usecase.createInspectorUseCases
import com.apptrace.feature.DefaultInspectorInterfacePlugin
import com.apptrace.feature.curl.detail.ui.CurlSavedRequestDetailScreen
import com.apptrace.feature.curl.navigation.CurlSavedRequestRoute
import com.apptrace.feature.db.preferencedetail.ui.PreferenceValueDetailScreen
import com.apptrace.feature.db.tabledetail.ui.DbTableDetailScreen
import com.apptrace.feature.db.ui.DatabaseTab
import com.apptrace.feature.detail.event.ui.EventDetailScreen
import com.apptrace.feature.detail.network.ui.NetworkDetailScreen
import com.apptrace.feature.feed.ui.FeedTab
import com.apptrace.feature.inspector.AppTraceBubbleActivity
import com.apptrace.feature.inspector.AppTraceInspectorActivity
import com.apptrace.feature.inspector.devicestudio.ui.DeviceStudioScreen
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.navigation.DbTableDetailRoute
import com.apptrace.feature.inspector.navigation.DeviceStudioRoute
import com.apptrace.feature.inspector.navigation.EventDetailRoute
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
import com.apptrace.feature.inspector.navigation.PreferenceValueDetailRoute
import com.apptrace.feature.inspector.navigation.WebStudioRoute
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.webstudio.ui.WebStudioScreen
import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import com.apptrace.feature.mock.editor.ui.MockRuleEditorScreen
import com.apptrace.feature.mock.ui.MocksTab
import com.apptrace.feature.recomposition.tracker.RecompositionTracker
import com.apptrace.feature.settings.ui.SettingsTab
import com.apptrace.feature.tools.devtools.BugSnapshotBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import com.apptrace.core.ui.R as CoreUiR

/**
 * Dependency Injection container holding all AppTrace repositories and services.
 * Replace any dependency cleanly in tests or with Hilt/Koin.
 */
class AppTraceContainer(
    val logRepository: NetworkLogRepository = InMemoryNetworkLogRepository(),
    val eventRepository: TraceEventRepository = InMemoryTraceEventRepository(),
    val mockRuleRepository: MockRuleRepository = InMemoryMockRuleRepository(),
    val localDbRepository: LocalDbRepository = InMemoryLocalDbRepository(),
    var settingsRepository: SettingsRepository = InMemorySettingsRepository(),
    var alertFeedbackService: AlertFeedbackService? = null,
    var notificationService: NotificationService? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val paused = AtomicBoolean(false)
    private val useCases by lazy {
        createInspectorUseCases(
            logRepository = logRepository,
            eventRepository = eventRepository,
            mockRuleRepository = mockRuleRepository,
            localDbRepository = localDbRepository,
            settingsRepository = settingsRepository,
        )
    }

    var seenItemIdsProvider: () -> Set<String> = { emptySet() }
    var onSeenItemIdsChanged: ((Set<String>) -> Unit)? = null
    val inspectorStore: InspectorStore by lazy {
        InspectorStore(
            observeSnapshot = useCases.observeSnapshot,
            clearFeedUseCase = useCases.clearFeed,
            saveMockRuleUseCase = useCases.saveMockRule,
            toggleMockRuleUseCase = useCases.toggleMockRule,
            removeMockRuleUseCase = useCases.removeMockRule,
            clearDbTableUseCase = useCases.clearDbTable,
            updateSettingsUseCase = useCases.updateSettings,
            onPauseChanged = { paused.set(it) },
            isPausedInitial = paused.get(),
            initialSeenItemIds = seenItemIdsProvider(),
            onSeenItemIdsChanged = { ids -> onSeenItemIdsChanged?.invoke(ids) },
            onDeleteFeedItems = { logIds, eventIds ->
                logRepository.removeByIds(ids = logIds)
                eventRepository.removeByIds(ids = eventIds)
            },
            scope = scope,
        )
    }
}

/**
 * Public entry point for AppTrace Android — mirrors the Flutter `AppTrace` API.
 */
object AppTrace {
    var container: AppTraceContainer = AppTraceContainer()
        private set

    var config: AppTraceConfig = AppTraceConfig()
        private set

    private var anrWatchdog: AnrWatchdog? = null
    private var crashHandler: CrashHandler? = null

    @Volatile
    private var crashListener: AppTraceCrashListener? = null
    private var dbScanner: LocalDbScanner? = null
    private var application: Application? = null
    private var permissionLifecycleCallbacks: Application.ActivityLifecycleCallbacks? = null
    private var bubbleBackgroundCallbacks: Application.ActivityLifecycleCallbacks? = null
    private var backupBackgroundCallbacks: Application.ActivityLifecycleCallbacks? = null
    private var retentionLifecycleCallbacks: Application.ActivityLifecycleCallbacks? = null
    private var retentionObserverJob: Job? = null
    private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var notificationsEnabled: Boolean = false
    private val notificationPermissionRequested = AtomicBoolean(false)
    private val backupInProgress = AtomicBoolean(false)

    @Volatile
    private var lastTrackedScreenName: String? = null

    @Volatile
    private var lastTrackedScreenAtMs: Long = 0L

    const val NOTIFICATION_PERMISSION_REQUEST_CODE = 7102
    private const val LAUNCHER_SHORTCUT_ID = AppTraceNotificationService.BUBBLE_SHORTCUT_ID
    private const val LEGACY_LAUNCHER_SHORTCUT_ID = "apptrace_launcher_shortcut"

    /** Initializes AppTrace with optional crash handler, ANR watchdog, vibration, and live notification. */
    @JvmOverloads
    fun init(
        context: Context,
        config: AppTraceConfig = AppTraceConfig(),
        enableCrashHandler: Boolean = true,
        enableAnrWatchdog: Boolean = true,
        enableNotifications: Boolean = true,
        onCrashListener: AppTraceCrashListener? = null,
    ) {
        shutdown(clearData = false)
        onCrashListener?.let { listener ->
            this.crashListener = listener
        }
        val appContext = context.applicationContext
        application = appContext as? Application
        this.config = config
        NetworkReplayClient.interceptorProvider = { okhttpInterceptor() }
        BugSnapshotBuilder.logsProvider = { container.logRepository.logs.value }
        BugSnapshotBuilder.eventsProvider = { container.eventRepository.events.value }
        this.notificationsEnabled = enableNotifications
        val storageDir = File(appContext.filesDir, "apptrace").apply { mkdirs() }
        val networkLogsFile = File(storageDir, "network_logs.json")
        val traceEventsFile = File(storageDir, "trace_events.json")
        val dbTablesFile = File(storageDir, "db_tables.json")
        val mockRulesFile = File(storageDir, "mock_rules.json")

        if (container.settingsRepository is InMemorySettingsRepository) {
            container.settingsRepository = SharedPrefsSettingsRepository(appContext)
        }

        val seenPrefs = appContext.getSharedPreferences("apptrace_seen_items", Context.MODE_PRIVATE)
        container.seenItemIdsProvider = {
            seenPrefs.getStringSet("ids", emptySet())?.toSet().orEmpty()
        }
        container.onSeenItemIdsChanged = { ids ->
            seenPrefs.edit { putStringSet("ids", ids) }
        }

        val cutoffProvider = ::retentionCutoffMillis
        (container.logRepository as? InMemoryNetworkLogRepository)?.retentionCutoffProvider =
            cutoffProvider
        (container.eventRepository as? InMemoryTraceEventRepository)?.retentionCutoffProvider =
            cutoffProvider

        if (config.persistCapturedData) {
            (container.logRepository as? InMemoryNetworkLogRepository)
                ?.attachPersistence(file = networkLogsFile)
            (container.eventRepository as? InMemoryTraceEventRepository)
                ?.attachPersistence(file = traceEventsFile)
            (container.localDbRepository as? InMemoryLocalDbRepository)
                ?.attachPersistence(file = dbTablesFile)
        } else {
            (container.logRepository as? InMemoryNetworkLogRepository)?.detachPersistence()
            (container.eventRepository as? InMemoryTraceEventRepository)?.detachPersistence()
            (container.localDbRepository as? InMemoryLocalDbRepository)?.detachPersistence()
            networkLogsFile.delete()
            File(storageDir, "network_bodies").deleteRecursively()
            traceEventsFile.delete()
            dbTablesFile.delete()
        }
        pruneExpiredLogs()
        observeRetentionChanges()
        registerRetentionLifecycleCallback()
        registerBackupBackgroundCallback(appContext = appContext)
        observeAutoBackupEveryAction(appContext = appContext)
        if (config.persistMockRules) {
            (container.mockRuleRepository as? InMemoryMockRuleRepository)
                ?.attachPersistence(file = mockRulesFile)
        } else {
            (container.mockRuleRepository as? InMemoryMockRuleRepository)?.detachPersistence()
            mockRulesFile.delete()
        }
        container.logRepository.maxLogs = config.maxLogs
        container.eventRepository.maxEvents = config.maxLogs
        container.alertFeedbackService = AndroidAlertFeedbackService(appContext)
        dbScanner = AndroidLocalDbScanner(
            context = appContext,
            maxRowsPerTable = config.dbMaxRowsPerTable,
            excludedPrefNames = AndroidLocalDbScanner.DEFAULT_EXCLUDED_PREFS + config.dbExcludedPrefs,
            excludedTableNames = config.dbExcludedTables,
        )

        InspectorActivityHolder.storeProvider = { container.inspectorStore }
        InspectorActivityHolder.mockRuleRepositoryProvider = { container.mockRuleRepository }
        InspectorActivityHolder.networkLogRepositoryProvider = { container.logRepository }
        InspectorActivityHolder.traceEventRepositoryProvider = { container.eventRepository }
        InspectorActivityHolder.domainProvider = {
            val configuredDomains = config.appDomains

            @Suppress("DEPRECATION")
            val legacyDomain = config.appDomain.trim()
            val capturedDomains = container.logRepository.logs.value
                .asSequence()
                .mapNotNull { log ->
                    UrlUtils.extractHost(url = log.url)
                        .ifBlank { null }
                }
                .toSet()
            DomainUtils.mergeEffectiveDomains(
                configuredDomains = configuredDomains,
                legacyDomain = legacyDomain,
                capturedHosts = capturedDomains,
                fallbackDomain = appContext.packageName,
            )
        }
        InspectorActivityHolder.onRefreshDb = { refreshDbTables() }
        InspectorActivityHolder.networkBodyLoader = { log ->
            container.logRepository.loadBodies(log = log)
        }
        InspectorActivityHolder.redactedHeadersProvider = { config.redactedHeaders }
        InspectorActivityHolder.backupFileNameProvider = {
            AppTraceBackupCodec.backupFileName(packageName = appContext.packageName)
        }
        InspectorActivityHolder.hasBackupTreePermissionProvider = { treeUri ->
            ExternalBackupManager.hasPersistedWritePermission(
                context = appContext,
                treeUriString = treeUri
            )
        }
        InspectorActivityHolder.onSaveBackupToTree = { treeUri ->
            saveExternalBackupToTree(appContext = appContext, treeUri = treeUri)
        }
        InspectorActivityHolder.onSaveBackupToDocument = { documentUri ->
            saveExternalBackupToDocument(appContext = appContext, documentUri = documentUri)
        }
        InspectorActivityHolder.onRestoreBackupFromDocument = { documentUri ->
            restoreExternalBackupFromDocument(appContext = appContext, documentUri = documentUri)
        }
        InspectorActivityHolder.onDeleteBackupFromTree = { treeUri ->
            deleteExternalBackupFromTree(appContext = appContext, treeUri = treeUri)
        }
        InspectorActivityHolder.onDeleteBackupDocument = { documentUri ->
            deleteExternalBackupDocument(appContext = appContext, documentUri = documentUri)
        }
        InspectorActivityHolder.onDisableExternalBackup = {
            val currentUri = container.settingsRepository.settings.value.externalBackupTreeUri
            if (currentUri.isNotBlank()) {
                ExternalBackupManager.releaseTreePermission(
                    context = appContext,
                    treeUriString = currentUri
                )
            }
            container.settingsRepository.update { cur ->
                cur.copy(
                    externalBackupEnabled = false,
                    externalBackupTreeUri = "",
                )
            }
        }
        InspectorActivityHolder.feedTab = { state, palette, onIntent ->
            FeedTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.mocksTab = { state, palette, onIntent ->
            MocksTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.dbTab = { state, palette, onIntent ->
            DatabaseTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.curlTab = { state, palette, onIntent ->
            com.apptrace.feature.curl.CurlTab(
                palette = palette,
                groupSavedCurls = state.settings.groupCurlItemsEnabled,
                initialTabIndex = state.activeCurlTab,
                searchQuery = state.curlSearch,
                pendingCurlCommand = state.pendingCurlCommand,
                onTabChanged = { index ->
                    onIntent(InspectorIntent.SelectCurlTab(index = index))
                },
                onIntent = onIntent,
                onCurlCommandConsumed = {
                    onIntent(InspectorIntent.ConsumeCurlCommand)
                },
            )
        }
        InspectorActivityHolder.settingsTab = { state, palette, onIntent ->
            SettingsTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.routes.apply {
            register(CurlSavedRequestRoute::class) { route, _, palette, onIntent ->
                CurlSavedRequestDetailScreen(
                    request = route,
                    palette = palette,
                    onBack = { onIntent(InspectorIntent.PopRoute) },
                )
            }
            register(NetworkDetailRoute::class) { route, state, palette, onIntent ->
                NetworkDetailScreen(
                    log = route.log,
                    mockRules = state.mockRules,
                    initialTabIndex = state.networkDetailTabs[route.log.id] ?: 0,
                    redactSensitiveHeaders = state.settings.redactSensitiveHeaders,
                    redactedHeaders = config.redactedHeaders,
                    palette = palette,
                    itemPosition = state.settings.actionItemPosition,
                    loadBodies = { log -> container.logRepository.loadBodies(log = log) },
                    onIntent = onIntent,
                )
            }
            register(EventDetailRoute::class) { route, state, palette, onIntent ->
                EventDetailScreen(
                    event = route.event,
                    initialTabIndex = state.eventDetailTabs[route.event.id] ?: 0,
                    palette = palette,
                    onIntent = onIntent,
                )
            }
            register(MockEditorRoute::class) { route, state, palette, onIntent ->
                MockRuleEditorScreen(
                    editingRule = route.existingRule,
                    draft = route.draft,
                    allRules = state.mockRules,
                    palette = palette,
                    onDismiss = { onIntent(InspectorIntent.PopRoute) },
                    onSave = { rule ->
                        onIntent(InspectorIntent.AddMockRule(rule = rule))
                        onIntent(InspectorIntent.PopRoute)
                    },
                    onDelete = { rule ->
                        onIntent(InspectorIntent.RemoveMockRule(id = rule.id))
                        onIntent(InspectorIntent.PopRoute)
                    },
                    onUnsave = { duplicates ->
                        duplicates.forEach { rule ->
                            onIntent(InspectorIntent.RemoveMockRule(id = rule.id))
                        }
                        onIntent(InspectorIntent.PopRoute)
                    },
                    onDisableRule = { id ->
                        onIntent(InspectorIntent.ToggleMockRule(id = id))
                    },
                )
            }
            register(DbTableDetailRoute::class) { route, _, palette, onIntent ->
                DbTableDetailScreen(
                    table = route.table,
                    isPreference = route.isPreference,
                    palette = palette,
                    onBack = { onIntent(InspectorIntent.PopRoute) },
                    onIntent = onIntent,
                    onLoadMorePage = { offset, limit ->
                        loadDbTablePage(
                            table = route.table,
                            offset = offset,
                            limit = limit,
                        )
                    },
                )
            }
            register(PreferenceValueDetailRoute::class) { route, _, palette, onIntent ->
                PreferenceValueDetailScreen(
                    storeName = route.storeName,
                    prefKey = route.prefKey,
                    prefValue = route.prefValue,
                    valueType = route.valueType,
                    palette = palette,
                    onBack = { onIntent(InspectorIntent.PopRoute) },
                    onIntent = onIntent,
                )
            }
            register(DeviceStudioRoute::class) { _, state, palette, onIntent ->
                CompositionLocalProvider(LocalAppTraceSettings provides state.settings) {
                    DeviceStudioScreen(
                        palette = palette,
                        onBack = { onIntent(InspectorIntent.PopRoute) },
                        onIntent = onIntent,
                    )
                }
            }
            register(WebStudioRoute::class) { route, state, palette, onIntent ->
                CompositionLocalProvider(LocalAppTraceSettings provides state.settings) {
                    WebStudioScreen(
                        initialKey = route.initialKey,
                        palette = palette,
                        onBack = { onIntent(InspectorIntent.PopRoute) },
                        onIntent = onIntent,
                    )
                }
            }
        }
        // Pluggable inspector interfaces: add/remove a single register() line here.
        InspectorActivityHolder.interfaces.apply {
            clear()
            register(plugin = DefaultInspectorInterfacePlugin)
        }

        if (enableCrashHandler) {
            crashHandler = AppTraceCrashHandler { throwable ->
                logCrash(throwable, subtitle = Thread.currentThread().name)
                (container.logRepository as? InMemoryNetworkLogRepository)?.flushSync()
                (container.eventRepository as? InMemoryTraceEventRepository)?.flushSync()
            }.also { it.install() }
        }

        if (enableAnrWatchdog) {
            anrWatchdog?.stop()
            anrWatchdog = AppTraceAnrWatchdog(
                thresholdMsProvider = {
                    container.settingsRepository.settings.value.anrThresholdMinutes
                        .coerceAtLeast(minimumValue = 1) * 60_000L
                },
                onAnr = { blockedMs, stack ->
                    logAnr(
                        title = "Main Thread Blocked ($blockedMs ms)",
                        blockedMs = blockedMs,
                        stackTrace = stack,
                    )
                },
            ).apply { start() }
        }

        if (enableNotifications) {
            val service = AppTraceNotificationService(
                context = appContext,
                logRepository = container.logRepository,
                eventRepository = container.eventRepository,
                settingsRepository = container.settingsRepository,
                openInspectorIntentFactory = { ctx ->
                    Intent(ctx, AppTraceInspectorActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP,
                    )
                },
                bubbleInspectorIntentFactory = { ctx ->
                    Intent(ctx, AppTraceBubbleActivity::class.java)
                },
                bubbleAppearanceProvider = { interfaceId ->
                    InspectorActivityHolder.interfaces.resolve(id = interfaceId)?.spec?.bubbleAppearance
                        ?: AppTraceBubbleAppearance.Classic
                },
            )
            container.notificationService = service
            service.start()
            registerBubbleBackgroundRefresher(appContext = appContext)
        }

        registerAutoPermissionRequester(appContext = appContext)
        registerBackupBackgroundCallback(appContext = appContext)
        registerLauncherShortcut(appContext = appContext)
        ActivityLifecycleTracker.onCleared = {
            lastTrackedScreenName = null
            lastTrackedScreenAtMs = 0L
        }
        (application ?: (appContext as? Application))?.let { app ->
            ActivityLifecycleTracker.install(app = app)
            runCatching {
                val clazz = Class.forName("com.apptrace.leaks.utils.LeakWatcher")
                val instance = clazz.getField("INSTANCE")[null]
                clazz.getMethod("install", Application::class.java).invoke(instance, app)
            }
        }

        refreshDbTables()
    }

    /**
     * Registers a dynamic launcher shortcut so long-pressing the host app icon
     * shows an "Open AppTrace" action (like Chucker's "Launch Chucker").
     */
    private fun registerLauncherShortcut(appContext: Context) {
        // Remove the duplicate legacy shortcut ID so only one entry appears on long-press.
        runCatching {
            ShortcutManagerCompat.removeDynamicShortcuts(
                appContext,
                listOf(LEGACY_LAUNCHER_SHORTCUT_ID),
            )
        }
        if (!config.enabled) {
            runCatching {
                ShortcutManagerCompat.removeDynamicShortcuts(
                    appContext,
                    listOf(LAUNCHER_SHORTCUT_ID),
                )
            }
            return
        }
        runCatching {
            val shortcutIntent = Intent(appContext, AppTraceInspectorActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
            }
            val shortcut = ShortcutInfoCompat.Builder(appContext, LAUNCHER_SHORTCUT_ID)
                .setShortLabel(appContext.getString(CoreUiR.string.apptrace_shortcut_short_label))
                .setLongLabel(appContext.getString(CoreUiR.string.apptrace_shortcut_long_label))
                .setIcon(
                    IconCompat.createWithResource(
                        appContext,
                        CoreUiR.drawable.ic_apptrace_logo
                    )
                )
                .setLongLived(true)
                .setIntent(shortcutIntent)
                .build()
            ShortcutManagerCompat.pushDynamicShortcut(appContext, shortcut)
        }
    }

    private fun retentionCutoffMillis(): Long {
        val retentionMinutes = container.settingsRepository.settings.value.logRetentionMinutes
            .coerceAtLeast(minimumValue = 1)
        return System.currentTimeMillis() - (retentionMinutes * 60_000L)
    }

    private fun observeRetentionChanges() {
        retentionObserverJob?.cancel()
        retentionObserverJob = dbScope.launch {
            container.settingsRepository.settings
                .map { it.logRetentionMinutes }
                .distinctUntilChanged()
                .drop(count = 1)
                .collect {
                    pruneExpiredLogs()
                }
        }
    }

    private fun registerRetentionLifecycleCallback() {
        if (!config.enabled) return
        if (retentionLifecycleCallbacks != null) return
        val app = application ?: return
        val callbacks = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                if (AppTraceInspectorActivity::class.java.isInstance(activity)) {
                    pruneExpiredLogs()
                }
            }

            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        }
        app.registerActivityLifecycleCallbacks(callbacks)
        retentionLifecycleCallbacks = callbacks
    }

    private fun unregisterRetentionLifecycleCallback() {
        val callbacks = retentionLifecycleCallbacks ?: return
        retentionLifecycleCallbacks = null
        application?.unregisterActivityLifecycleCallbacks(callbacks)
    }

    /** Deletes cached logs and events older than the user's configured retention window. */
    fun pruneExpiredLogs() {
        val cutoffMillis = retentionCutoffMillis()
        (container.logRepository as? InMemoryNetworkLogRepository)
            ?.pruneOlderThan(cutoffMillis = cutoffMillis)
        (container.eventRepository as? InMemoryTraceEventRepository)
            ?.pruneOlderThan(cutoffMillis = cutoffMillis)
    }

    /**
     * Registers a [AppTraceCrashListener] callback to receive crash events.
     * Use this to forward crash details and stack traces to custom APIs or error tracking backends.
     */
    fun setOnCrashListener(listener: AppTraceCrashListener?) {
        this.crashListener = listener
    }

    /**
     * Releases platform hooks and long-running services to avoid leaks when re-initializing.
     * Useful for tests and host apps that need explicit teardown.
     */
    @JvmOverloads
    fun shutdown(clearData: Boolean = false) {
        anrWatchdog?.stop()
        anrWatchdog = null
        crashHandler?.uninstall()
        crashHandler = null
        crashListener = null
        container.notificationService?.stop()
        container.notificationService = null
        retentionObserverJob?.cancel()
        retentionObserverJob = null
        unregisterAutoPermissionRequester()
        unregisterBubbleBackgroundRefresher()
        unregisterBackupBackgroundCallback()
        unregisterRetentionLifecycleCallback()
        ActivityLifecycleTracker.uninstall()
        (container.logRepository as? InMemoryNetworkLogRepository)?.apply {
            retentionCutoffProvider = null
            detachPersistence()
        }
        (container.eventRepository as? InMemoryTraceEventRepository)?.apply {
            retentionCutoffProvider = null
            detachPersistence()
        }
        (container.localDbRepository as? InMemoryLocalDbRepository)?.detachPersistence()
        (container.mockRuleRepository as? InMemoryMockRuleRepository)?.detachPersistence()
        notificationPermissionRequested.set(false)
        application = null
        if (clearData) {
            clearAll()
        }
    }

    private fun registerAutoPermissionRequester(appContext: Context) {
        if (!config.enabled) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (!notificationsEnabled) return
        if (!config.autoRequestNotificationPermission) return
        if (permissionLifecycleCallbacks != null) return
        val app = application ?: (appContext as? Application) ?: return
        val callbacks = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit

            override fun onActivityResumed(activity: Activity) {
                if (!config.enabled || !notificationsEnabled) return
                if (hasNotificationPermission(context = activity)) return
                if (!notificationPermissionRequested.compareAndSet(false, true)) return
                requestNotificationPermission(activity = activity)
            }
        }
        app.registerActivityLifecycleCallbacks(callbacks)
        permissionLifecycleCallbacks = callbacks
    }

    /**
     * Android suppresses bubbles posted while the posting app is in the foreground, so a
     * bubble enabled from Settings stays hidden until the app next goes to background.
     * Re-show the bubble when the last started activity stops.
     */
    private fun registerBubbleBackgroundRefresher(appContext: Context) {
        if (!config.enabled || !notificationsEnabled) return
        if (bubbleBackgroundCallbacks != null) return
        val app = application ?: (appContext as? Application) ?: return
        var startedActivities = 0
        val bubbleActivityName = AppTraceBubbleActivity::class.java.name
        val callbacks = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                if (activity.javaClass.name == bubbleActivityName) return
                startedActivities++
            }

            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                // Closing the embedded bubble outside the host app should not re-post the bubble
                // (which otherwise triggers SystemUI's left flyout text with no new action).
                if (activity.javaClass.name == bubbleActivityName) return
                startedActivities = (startedActivities - 1).coerceAtLeast(0)
                if (startedActivities > 0) return
                val service = container.notificationService ?: return
                if (container.settingsRepository.settings.value.floatingBubbleEnabled) {
                    service.showBubble(autoExpand = false)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        }
        app.registerActivityLifecycleCallbacks(callbacks)
        bubbleBackgroundCallbacks = callbacks
    }

    private fun unregisterBubbleBackgroundRefresher() {
        val callbacks = bubbleBackgroundCallbacks ?: return
        bubbleBackgroundCallbacks = null
        application?.unregisterActivityLifecycleCallbacks(callbacks)
    }

    private fun registerBackupBackgroundCallback(appContext: Context) {
        if (!config.enabled || backupBackgroundCallbacks != null) return
        val app = application ?: (appContext as? Application) ?: return
        var startedActivities = 0
        val callbacks = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                startedActivities++
            }

            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                startedActivities = (startedActivities - 1).coerceAtLeast(minimumValue = 0)
                if (startedActivities > 0) return
                val currentSettings = container.settingsRepository.settings.value
                if (!currentSettings.externalBackupEnabled) return
                val treeUri = currentSettings.externalBackupTreeUri
                if (treeUri.isBlank()) return
                if (!ExternalBackupManager.hasPersistedWritePermission(
                        context = appContext,
                        treeUriString = treeUri
                    )
                ) {
                    return
                }
                dbScope.launch {
                    saveExternalBackupToTree(appContext = appContext, treeUri = treeUri)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        }
        app.registerActivityLifecycleCallbacks(callbacks)
        backupBackgroundCallbacks = callbacks
    }

    private fun unregisterBackupBackgroundCallback() {
        val callbacks = backupBackgroundCallbacks ?: return
        backupBackgroundCallbacks = null
        application?.unregisterActivityLifecycleCallbacks(callbacks)
    }

    @OptIn(FlowPreview::class)
    private fun observeAutoBackupEveryAction(appContext: Context) {
        dbScope.launch {
            combine(
                container.logRepository.logs,
                container.eventRepository.events,
                container.mockRuleRepository.rules,
            ) { logs, events, rules ->
                Triple(logs.size, events.size, rules.size)
            }.distinctUntilChanged()
                .drop(1)
                .debounce(timeoutMillis = 2_000L)
                .collect {
                    val currentSettings = container.settingsRepository.settings.value
                    if (currentSettings.externalBackupEnabled && currentSettings.autoBackupOnEveryAction) {
                        val treeUri = currentSettings.externalBackupTreeUri
                        if (treeUri.isNotBlank() && ExternalBackupManager.hasPersistedWritePermission(
                                context = appContext,
                                treeUriString = treeUri
                            )
                        ) {
                            saveExternalBackupToTree(appContext = appContext, treeUri = treeUri)
                        }
                    }
                }
        }
    }

    private suspend fun buildBackupJson(appContext: Context): Pair<Long, String> {
        val now = System.currentTimeMillis()
        val settings = container.settingsRepository.settings.value
        val hydratedLogs = container.logRepository.logs.value.map { log ->
            container.logRepository.loadBodies(log = log)
        }
        val snapshot = AppTraceBackupSnapshot(
            packageName = appContext.packageName,
            createdAtMillis = now,
            networkLogs = hydratedLogs,
            traceEvents = container.eventRepository.events.value,
            dbTables = container.localDbRepository.tables.value,
            mockRules = container.mockRuleRepository.rules.value,
            seenItemIds = container.seenItemIdsProvider(),
            settings = settings,
        )
        val encoded = AppTraceBackupCodec.encode(
            snapshot = snapshot,
            redactSensitiveHeaders = settings.redactSensitiveHeaders,
            extraRedactedHeaders = config.redactedHeaders,
        )
        return now to encoded
    }

    private suspend fun saveExternalBackupToTree(
        appContext: Context,
        treeUri: String
    ): Result<Long> {
        if (!backupInProgress.compareAndSet(false, true)) {
            return Result.failure(exception = IllegalStateException("Backup already in progress"))
        }
        return try {
            withContext(context = Dispatchers.IO) {
                runCatching {
                    val (timestamp, payload) = buildBackupJson(appContext = appContext)
                    val fileName =
                        AppTraceBackupCodec.backupFileName(packageName = appContext.packageName)
                    val writeResult = ExternalBackupManager.writeToTree(
                        context = appContext,
                        treeUriString = treeUri,
                        fileName = fileName,
                        content = payload,
                    )
                    if (writeResult.isSuccess) {
                        container.settingsRepository.update { cur ->
                            cur.copy(lastBackupTimestampMillis = timestamp)
                        }
                        Result.success(timestamp)
                    } else {
                        Result.failure(
                            writeResult.exceptionOrNull() ?: Exception("Backup write failed")
                        )
                    }
                }.getOrElse { err ->
                    Log.w("AppTrace", "External backup write to tree failed safely", err)
                    Result.failure(err)
                }
            }
        } finally {
            backupInProgress.set(false)
        }
    }

    private suspend fun saveExternalBackupToDocument(
        appContext: Context,
        documentUri: String,
    ): Result<Long> {
        if (!backupInProgress.compareAndSet(false, true)) {
            return Result.failure(exception = IllegalStateException("Backup already in progress"))
        }
        return try {
            withContext(context = Dispatchers.IO) {
                runCatching {
                    val (timestamp, payload) = buildBackupJson(appContext = appContext)
                    val writeResult = ExternalBackupManager.writeToDocument(
                        context = appContext,
                        documentUriString = documentUri,
                        content = payload,
                    )
                    if (writeResult.isSuccess) {
                        container.settingsRepository.update { cur ->
                            cur.copy(lastBackupTimestampMillis = timestamp)
                        }
                        Result.success(timestamp)
                    } else {
                        Result.failure(
                            writeResult.exceptionOrNull() ?: Exception("Backup write failed")
                        )
                    }
                }.getOrElse { err ->
                    Log.w("AppTrace", "External backup write to document failed safely", err)
                    Result.failure(err)
                }
            }
        } finally {
            backupInProgress.set(false)
        }
    }

    private suspend fun restoreExternalBackupFromDocument(
        appContext: Context,
        documentUri: String,
    ): Result<Int> = withContext(context = Dispatchers.IO) {
        ExternalBackupManager.readFromDocument(
            context = appContext,
            documentUriString = documentUri,
        ).mapCatching { rawJson ->
            val snapshot = AppTraceBackupCodec.decode(rawJson = rawJson)
                ?: throw IllegalArgumentException("Invalid or unsupported backup file")
            (container.logRepository as? InMemoryNetworkLogRepository)
                ?.restoreFromBackup(logs = snapshot.networkLogs)
            (container.eventRepository as? InMemoryTraceEventRepository)
                ?.restoreFromBackup(events = snapshot.traceEvents)
            (container.localDbRepository as? InMemoryLocalDbRepository)
                ?.restoreFromBackup(tables = snapshot.dbTables)
            (container.mockRuleRepository as? InMemoryMockRuleRepository)
                ?.restoreFromBackup(rules = snapshot.mockRules)
            if (snapshot.seenItemIds.isNotEmpty()) {
                val mergedSeen = container.seenItemIdsProvider() + snapshot.seenItemIds
                container.onSeenItemIdsChanged?.invoke(mergedSeen)
                withContext(context = Dispatchers.Main.immediate) {
                    container.inspectorStore.dispatch(
                        intent = InspectorIntent.MarkItemsSeen(itemIds = mergedSeen),
                    )
                }
            }
            val currentSettings = container.settingsRepository.settings.value
            val restoredSettings = snapshot.settings?.copy(
                externalBackupEnabled = currentSettings.externalBackupEnabled,
                externalBackupTreeUri = currentSettings.externalBackupTreeUri,
                lastBackupTimestampMillis = if (snapshot.createdAtMillis > 0L) {
                    snapshot.createdAtMillis
                } else {
                    currentSettings.lastBackupTimestampMillis
                },
            )
            if (restoredSettings != null) {
                container.settingsRepository.update { restoredSettings }
            }
            AppTraceBackupCodec.totalItemCount(snapshot = snapshot)
        }
    }

    private suspend fun deleteExternalBackupFromTree(
        appContext: Context,
        treeUri: String,
    ): Result<Boolean> = withContext(context = Dispatchers.IO) {
        val fileName = AppTraceBackupCodec.backupFileName(packageName = appContext.packageName)
        ExternalBackupManager.deleteFromTree(
            context = appContext,
            treeUriString = treeUri,
            fileName = fileName,
        ).onSuccess {
            container.settingsRepository.update { cur ->
                cur.copy(lastBackupTimestampMillis = 0L)
            }
        }
    }

    private suspend fun deleteExternalBackupDocument(
        appContext: Context,
        documentUri: String,
    ): Result<Boolean> = withContext(context = Dispatchers.IO) {
        ExternalBackupManager.deleteDocument(
            context = appContext,
            documentUriString = documentUri,
        ).onSuccess { deleted ->
            if (deleted) {
                container.settingsRepository.update { cur ->
                    cur.copy(lastBackupTimestampMillis = 0L)
                }
            }
        }
    }

    private fun unregisterAutoPermissionRequester() {
        val callbacks = permissionLifecycleCallbacks ?: return
        permissionLifecycleCallbacks = null
        application?.unregisterActivityLifecycleCallbacks(callbacks)
    }

    /**
     * Automatically scans readable local SQLite/Room databases and SharedPreferences
     * on a background thread and updates the DB Inspector without needing table names.
     */
    fun refreshDbTables() {
        val scanner = dbScanner ?: return
        dbScope.launch {
            scanner.scanAll().forEach { table ->
                container.localDbRepository.upsertTable(table)
            }
        }
    }

    /** Loads a single page from local SQLite/Room or SharedPreferences storage on [Dispatchers.IO]. */
    internal suspend fun loadDbTablePage(
        table: DbTable,
        offset: Int,
        limit: Int,
    ): DbTablePage? {
        val scanner = dbScanner ?: return null
        return withContext(context = Dispatchers.IO) {
            scanner.readPage(
                tableName = table.name,
                type = table.type,
                offset = offset,
                limit = limit,
            )
        }
    }

    /** Returns an OkHttp [Interceptor] that captures traffic and serves active mock rules. */
    fun okhttpInterceptor(): Interceptor = AppTraceOkHttpInterceptor(
        logRepository = container.logRepository,
        mockRuleRepository = container.mockRuleRepository,
        configProvider = { config },
        isPausedProvider = { container.paused.get() },
        simulationModeProvider = { container.settingsRepository.settings.value.networkSimulationMode },
        // Store raw headers in encrypted local storage so Settings → Redact Sensitive Headers
        // toggles masking live across both previous and new requests.
        redactHeadersProvider = { false },
    )

    private val isLoggingEvent = ThreadLocal<Boolean>()

    @JvmOverloads
    fun logEvent(
        title: String,
        subtitle: String = "",
        meta: String = "Analytics",
        details: String? = null,
    ) {
        if (!config.enabled || container.paused.get()) return
        if (isLoggingEvent.get() == true) return

        val isAutoCapturedAnalytics =
            meta in com.apptrace.core.config.AnalyticsIntegrations.ALL_META_LABELS
        if (isAutoCapturedAnalytics) {
            if (!config.analyticsAutoCaptureEnabled) return
            if (config.enabledAnalyticsIntegrations.isNotEmpty()) {
                val matchesMeta = meta in config.enabledAnalyticsIntegrations
                val matchesId =
                    com.apptrace.core.config.AnalyticsIntegrations.toId(meta) in config.enabledAnalyticsIntegrations
                if (!matchesMeta && !matchesId) return
            }
        }

        try {
            isLoggingEvent.set(true)
            val cleanTitle = title.take(n = 256)
            val sanitizedSubtitle = config.sanitizeAnalyticsPayload(payload = subtitle).orEmpty()
            val sanitizedDetails = config.sanitizeAnalyticsPayload(payload = details)

            val traceEvent = TraceEvent(
                id = UUID.randomUUID().toString(),
                type = TraceEventType.EVENT,
                title = cleanTitle,
                subtitle = sanitizedSubtitle,
                meta = meta,
                timestampMillis = System.currentTimeMillis(),
                details = sanitizedDetails,
            )
            container.eventRepository.add(traceEvent)
        } catch (_: Throwable) {
            // Never let event logging crash host app
        } finally {
            isLoggingEvent.set(false)
        }
    }

    @JvmOverloads
    fun logCrash(throwable: Throwable, subtitle: String = "", meta: String = "Uncaught Exception") {
        if (!config.enabled || container.paused.get()) return
        val rawStack = runCatching { throwable.stackTraceToString() }.getOrDefault("")
        val boundedStack =
            if (rawStack.length > 10_000) "${rawStack.take(10_000)}\n… [truncated stacktrace]" else rawStack
        val message = throwable.message?.take(2_000)
        val crashEvent = TraceEvent(
            id = UUID.randomUUID().toString(),
            type = TraceEventType.CRASH,
            title = throwable.toString().take(500),
            subtitle = config.sanitizeAnalyticsPayload(payload = subtitle).orEmpty(),
            meta = meta,
            timestampMillis = System.currentTimeMillis(),
            details = message,
            stackTrace = boundedStack,
        )
        container.eventRepository.add(crashEvent)
        triggerAlertVibration()
        runCatching {
            crashListener?.onCrash(throwable, crashEvent)
        }
    }

    @JvmOverloads
    fun logAnr(
        title: String,
        blockedMs: Long? = null,
        subtitle: String = "",
        stackTrace: String? = null,
    ) {
        if (!config.enabled || container.paused.get()) return
        val anrEvent = TraceEvent(
            id = UUID.randomUUID().toString(),
            type = TraceEventType.ANR,
            title = title,
            subtitle = subtitle,
            meta = AppTraceConstants.META_MAIN_THREAD_WATCHDOG,
            timestampMillis = System.currentTimeMillis(),
            blockedMs = blockedMs,
            stackTrace = stackTrace,
        )
        container.eventRepository.add(anrEvent)
        triggerAlertVibration()
    }

    private fun triggerAlertVibration() {
        if (!config.vibrateOnCrashOrAnr) return
        if (!container.settingsRepository.settings.value.vibrateOnAlert) return
        container.alertFeedbackService?.vibrateForAlert()
    }

    /** Records a recomposition count for [name] to inspect stability inside Device Studio. */
    @JvmOverloads
    fun trackRecomposition(name: String, tag: String = "") {
        if (!config.enabled) return
        RecompositionTracker.record(name = name, tag = tag)
        val clean = name.trim()
        if (isComposeScreenName(clean) && (clean != lastTrackedScreenName)) {
            val now = System.currentTimeMillis()
            val prev = lastTrackedScreenName
            val prevAt = lastTrackedScreenAtMs
            lastTrackedScreenName = clean
            lastTrackedScreenAtMs = now
            if ((prev != null) && (prevAt > 0L)) {
                ActivityLifecycleTracker.recordScreen(
                    name = prev,
                    event = "PAUSED",
                    durationMs = (now - prevAt).coerceAtLeast(0L),
                )
            }
            ActivityLifecycleTracker.recordScreen(
                name = clean,
                event = "RESUMED",
            )
        }
    }

    private fun isComposeScreenName(name: String): Boolean =
        name.endsWith("Screen") || name.endsWith("Page") || name.endsWith("Route") || name.endsWith(
            "Tab"
        )

    /** Watches [target] weakly and logs a leak report if retained after GC delay. */
    @JvmOverloads
    fun watchLeak(target: Any, reason: String = "Object destroyed") {
        if (!config.enabled) return
        com.apptrace.leaks.utils.LeakWatcher.watch(target = target, reason = reason)
    }

    /** Records a Compose or custom screen lifecycle transition into the unified timeline. */
    @JvmOverloads
    fun recordScreen(name: String, event: String = "RESUMED", durationMs: Long? = null) {
        if (!config.enabled) return
        ActivityLifecycleTracker.recordScreen(
            name = name,
            event = event,
            durationMs = durationMs,
        )
    }

    fun addMockRule(rule: MockRule) = container.mockRuleRepository.add(rule)
    fun toggleMockRule(id: String) = container.mockRuleRepository.toggle(id)
    fun removeMockRule(id: String) = container.mockRuleRepository.remove(id)
    fun registerDbTable(table: DbTable) = container.localDbRepository.upsertTable(table)
    fun clearDbTable(name: String) = container.localDbRepository.clearTableRows(name)

    fun clearAll() {
        container.logRepository.clear()
        container.eventRepository.clear()
        container.mockRuleRepository.clear()
        container.localDbRepository.clearAll()
        container.notificationService?.cancel()
        RecompositionTracker.clear()
        ActivityLifecycleTracker.clear()
        com.apptrace.leaks.utils.LeakWatcher.clear()
        com.apptrace.logcat.utils.LogcatBuffer.clear()
    }

    /** Returns true if `POST_NOTIFICATIONS` is granted (or not required on API < 33). */
    fun hasNotificationPermission(context: Context): Boolean {
        return (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) ||
                (
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        )
    }

    @JvmOverloads
    fun requestNotificationPermission(
        activity: Activity,
        requestCode: Int = NOTIFICATION_PERMISSION_REQUEST_CODE,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            refreshNotification()
            return
        }
        if (hasNotificationPermission(context = activity)) {
            refreshNotification()
            return
        }
        activity.requestPermissions(
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            requestCode and 0xFFFF,
        )
    }

    /** Re-posts or updates the live notification (call after the user grants notification permission). */
    fun refreshNotification() {
        container.notificationService?.refresh()
    }

    @JvmOverloads
    fun openAsBubble(context: Context, autoExpand: Boolean = true) {
        if (!hasNotificationPermission(context = context)) {
            (context as? Activity)?.let { activity ->
                requestNotificationPermission(activity = activity)
            }
            return
        }
        container.notificationService?.showBubble(autoExpand = autoExpand)
    }

    /** Launches the full-screen AppTrace Inspector Hub activity. */
    fun openInspector(context: Context) {
        context.startActivity(
            Intent(context, AppTraceInspectorActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
            ),
        )
    }

    /** Wraps your root Compose content with the draggable/resizable floating inspector bubble. */
    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun Overlay(
        context: Context,
        title: String = stringResource(id = CoreUiR.string.apptrace_app_name),
        content: @Composable () -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) {
                    refreshNotification()
                }
            }

            LaunchedEffect(key1 = notificationsEnabled) {
                if (
                    notificationsEnabled &&
                    config.autoRequestNotificationPermission &&
                    container.settingsRepository.settings.value.persistentNotificationEnabled &&
                    !hasNotificationPermission(context) &&
                    notificationPermissionRequested.compareAndSet(false, true)
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        // If the user already selected OS Bubble mode, launch the bubble directly (collapsed)
        // instead of showing the in-app FAB.
        val currentState by container.inspectorStore.state.collectAsState()
        val currentSettings = currentState.settings
        LaunchedEffect(key1 = currentSettings.floatingBubbleEnabled) {
            if (currentSettings.floatingBubbleEnabled && hasNotificationPermission(context)) {
                val service = container.notificationService
                if (service != null && !service.isBubbleShowing.value) {
                    service.showBubble(autoExpand = false)
                }
            } else {
                container.notificationService?.dismissBubble()
            }
        }

        // Render host content directly (single default OS Bubble — updated via AppTraceNotificationService)
        content()
    }
}
