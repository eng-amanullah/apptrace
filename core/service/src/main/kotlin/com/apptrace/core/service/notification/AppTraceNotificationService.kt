package com.apptrace.core.service.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.TypefaceSpan
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.toColorInt
import com.apptrace.core.service.R as ServiceR
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceBubbleAppearance
import com.apptrace.core.ui.theme.AppTraceBubbleLayout
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.BubbleSize
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.NotificationService
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Chucker-style ongoing summary notification for Android showing live counts of
 * HTTP calls, crashes, ANRs, and events with a **Clear** action button.
 */
class AppTraceNotificationService(
    context: Context,
    private val logRepository: NetworkLogRepository,
    private val eventRepository: TraceEventRepository,
    private val settingsRepository: SettingsRepository,
    private val openInspectorIntentFactory: (Context) -> Intent,
    private val bubbleInspectorIntentFactory: ((Context) -> Intent)? = null,
    private val bubbleAppearanceProvider: (String) -> AppTraceBubbleAppearance = {
        AppTraceBubbleAppearance.Classic
    },
) : NotificationService {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(context = SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var receiverRegistered = false
    private var lastBubbleEnabled = false
    private var lastBubbleSize: BubbleSize? = null
    private var lastInterfaceId: String? = null
    private var lastThemeMode: AppTraceThemeMode? = null
    private var isBubbleExpanded = false
    private var pendingBubbleRefresh = false
    private var isRefreshingBubbleForResize = false
    private var resizeBubbleJob: Job? = null
    private var bubbleShortcutRegistered = false
    private var lastBubbleActionKey: String? = null
    private var lastBubbleTimestampMs: Long = 0L
    private val _isBubbleShowing = MutableStateFlow(value = false)
    override val isBubbleShowing: StateFlow<Boolean> = _isBubbleShowing.asStateFlow()

    private val clearReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_CLEAR -> {
                    lastBubbleActionKey = null
                    lastBubbleTimestampMs = 0L
                    cancelSummaryOnly()
                }
                ACTION_BUBBLE_DISMISSED -> {
                    isBubbleExpanded = false
                    pendingBubbleRefresh = false
                    lastBubbleActionKey = null
                    lastBubbleTimestampMs = 0L
                    _isBubbleShowing.value = false
                }
                ACTION_BUBBLE_EXPANDED -> {
                    // The bubble notification already exists; reposting it here can relaunch
                    // the embedded activity while Android is opening the bubble.
                    isBubbleExpanded = true
                }
                ACTION_BUBBLE_COLLAPSED -> {
                    isBubbleExpanded = false
                    if (pendingBubbleRefresh && settingsRepository.settings.value.floatingBubbleEnabled) {
                        pendingBubbleRefresh = false
                        postBubble(autoExpand = false, allowPeek = false)
                    }
                }
            }
        }
    }

    override fun start(onOpenInspector: (() -> Unit)?) {
        ensureChannel()
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(ACTION_CLEAR)
                addAction(ACTION_BUBBLE_DISMISSED)
                addAction(ACTION_BUBBLE_EXPANDED)
                addAction(ACTION_BUBBLE_COLLAPSED)
            }
            ContextCompat.registerReceiver(
                appContext,
                clearReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        job?.cancel()
        job = scope.launch {
            combine(
                flow = logRepository.logs,
                flow2 = eventRepository.events,
                flow3 = settingsRepository.settings,
            ) { logs, events, settings -> Triple(logs, events, settings) }
                .collect { (logs, events, settings) ->
                    // Summary notification: only show when enabled and feed has data
                    if (!settings.persistentNotificationEnabled || (logs.isEmpty() && events.isEmpty())) {
                        cancelSummaryOnly()
                    } else {
                        showSummary(logs, events)
                    }

                    val bubbleSizeChanged = (lastBubbleSize != null) && (lastBubbleSize != settings.bubbleSize)
                    val appearanceChanged = ((lastInterfaceId != null) && (lastInterfaceId != settings.interfaceId)) ||
                        ((lastThemeMode != null) && (lastThemeMode != settings.themeMode))
                    if (settings.floatingBubbleEnabled) {
                        if (bubbleSizeChanged && isBubbleExpanded) {
                            if (resizeBubbleJob?.isActive != true) {
                                resizeBubbleJob = scope.launch {
                                    isRefreshingBubbleForResize = true
                                    try {
                                        isBubbleExpanded = false
                                        pendingBubbleRefresh = false
                                        _isBubbleShowing.value = false
                                        NotificationManagerCompat.from(appContext)
                                            .cancel(BUBBLE_NOTIFICATION_ID)
                                        delay(timeMillis = BUBBLE_RESIZE_REOPEN_DELAY_MS)
                                        if (settingsRepository.settings.value.floatingBubbleEnabled) {
                                            postBubble(autoExpand = true, allowPeek = false)
                                        }
                                    } finally {
                                        isRefreshingBubbleForResize = false
                                    }
                                }
                            }
                        } else if (resizeBubbleJob?.isActive != true && !isBubbleExpanded) {
                            // Update while collapsed; avoid restarting the activity while open.
                            pendingBubbleRefresh = false
                            showBubble(autoExpand = false)
                        } else if (appearanceChanged) {
                            // Defer full bubble repost until collapse, but refresh the shortcut icon now.
                            pendingBubbleRefresh = true
                            val appearance = bubbleAppearanceProvider(settings.interfaceId)
                            val isDarkMode = isBubbleDarkMode(settings.themeMode)
                            val issueCount = currentIssueCount(events = events)
                            val badgeBitmap = createBubbleBadgeBitmap(
                                apiCount = logs.size,
                                eventCount = events.count { it.type == TraceEventType.EVENT },
                                issueCount = issueCount,
                                isExpanded = isBubbleExpanded,
                                appearance = appearance,
                                isDarkMode = isDarkMode,
                            )
                            updateBubbleShortcut(icon = IconCompat.createWithBitmap(badgeBitmap))
                        }
                    } else {
                        resizeBubbleJob?.cancel()
                        resizeBubbleJob = null
                        isRefreshingBubbleForResize = false
                        pendingBubbleRefresh = false
                        dismissBubble()
                    }
                    lastBubbleEnabled = settings.floatingBubbleEnabled
                    lastBubbleSize = settings.bubbleSize
                    lastInterfaceId = settings.interfaceId
                    lastThemeMode = settings.themeMode
                    syncTaskRemovedService(
                        enabled = settings.floatingBubbleEnabled && settings.autoCloseBubbleOnTaskRemoved,
                    )
                }
        }
    }

    private fun syncTaskRemovedService(enabled: Boolean) {
        val intent = Intent(appContext, AppTraceTaskRemovedService::class.java)
        runCatching {
            if (enabled) {
                appContext.startService(intent)
            } else {
                appContext.stopService(intent)
            }
        }
    }

    private fun cancelSummaryOnly() {
        runCatching { NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID) }
    }

    override fun refresh() {
        ensureChannel()
        val logs = logRepository.logs.value
        val events = eventRepository.events.value
        val settings = settingsRepository.settings.value
        if (!settings.persistentNotificationEnabled || (logs.isEmpty() && events.isEmpty())) {
            cancelSummaryOnly()
        } else {
            showSummary(logs, events)
        }
        if (settings.floatingBubbleEnabled && _isBubbleShowing.value) {
            postBubble(autoExpand = false, allowPeek = false)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(appContext).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    private fun showSummary(logs: List<NetworkLog>, events: List<TraceEvent>) {
        if (!hasNotificationPermission()) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted or notifications disabled; skipping notification.")
            return
        }
        ensureChannel()

        val crashes = events.count { it.type == TraceEventType.CRASH }
        val anrs = events.count { it.type == TraceEventType.ANR }
        val custom = events.size - crashes - anrs

        val parts = buildList {
            if (logs.isNotEmpty()) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_api_count,
                        logs.size,
                        logs.size,
                    ),
                )
            }
            if (crashes > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_crash_count,
                        crashes,
                        crashes,
                    ),
                )
            }
            if (anrs > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_anr_count,
                        anrs,
                        anrs,
                    ),
                )
            }
            if (custom > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_events_count,
                        custom,
                        custom,
                    ),
                )
            }
        }
        val title = if (crashes > 0 || anrs > 0) {
            appContext.getString(
                R.string.apptrace_notification_title_with_parts,
                parts.joinToString(separator = " · "),
            )
        } else {
            appContext.getString(R.string.apptrace_notification_recording_http)
        }
        val totalCaptured = logs.size + events.size

        val lines = buildList {
            logs.forEach { l ->
                val status = l.statusCode?.toString() ?: if (l.error != null) {
                    appContext.getString(R.string.apptrace_status_err)
                } else {
                    appContext.getString(
                    R.string.apptrace_notification_status_pending,
                )
                }
                val dur = l.durationMs?.let {
                    appContext.getString(R.string.apptrace_notification_line_duration, it)
                }.orEmpty()
                add(l.requestTimeMillis to "$status ${l.method} ${l.path}$dur")
            }
            events.forEach { e ->
                add(
                    e.timestampMillis to appContext.getString(
                        R.string.apptrace_notification_line_event,
                        e.type.badgeLabel,
                        e.title,
                    ),
                )
            }
        }.asSequence().sortedByDescending { it.first }.take(n = 6).map { it.second }.toList()

        val flags =
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openPending = PendingIntent.getActivity(
            appContext,
            1001,
            openInspectorIntentFactory(appContext),
            flags,
        )
        val clearPending = PendingIntent.getBroadcast(
            appContext,
            1002,
            Intent(ACTION_CLEAR).setPackage(appContext.packageName),
            flags,
        )

        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
            .setSummaryText(
                parts.joinToString(separator = " · ").ifEmpty {
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_summary_captured_count,
                        totalCaptured,
                        totalCaptured,
                    )
                },
            )
        lines.forEach { inbox.addLine(it) }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(ServiceR.drawable.ic_apptrace_notification)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: appContext.getString(R.string.apptrace_notification_tap_open))
            .setSubText(totalCaptured.toString())
            .setStyle(inbox)
            .setLocalOnly(true)
            .setAutoCancel(SUMMARY_NOTIFICATION_AUTO_CANCEL)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_view, appContext.getString(R.string.apptrace_notification_open), openPending)
            .addAction(android.R.drawable.ic_menu_delete, appContext.getString(R.string.apptrace_notification_clear), clearPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        }.onFailure { err ->
            Log.e(TAG, "Failed to post summary notification", err)
        }
    }

    @SuppressLint("MissingPermission")
    override fun showBubble(autoExpand: Boolean): Boolean =
        postBubble(autoExpand = autoExpand, allowPeek = true)

    @SuppressLint("MissingPermission")
    private fun postBubble(autoExpand: Boolean, allowPeek: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !hasNotificationPermission()) {
            Log.w(TAG, "Bubbles unavailable (requires API 30+ and POST_NOTIFICATIONS).")
            return false
        }
        ensureChannel()

        val logs = logRepository.logs.value
        val events = eventRepository.events.value
        val crashes = events.count { it.type == TraceEventType.CRASH }
        val anrs = events.count { it.type == TraceEventType.ANR }
        val custom = events.size - crashes - anrs
        val alertCount = crashes + anrs
        val totalCount = logs.size + events.size

        val summary = buildList {
            if (logs.isNotEmpty()) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_api_count,
                        logs.size,
                        logs.size,
                    ),
                )
            }
            if (custom > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_evt_count,
                        custom,
                        custom,
                    ),
                )
            }
            if (alertCount > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_alert_count,
                        alertCount,
                        alertCount,
                    ),
                )
            }
        }.joinToString(separator = " · ").ifEmpty {
            appContext.getString(R.string.apptrace_notification_tap_inspect)
        }

        // Android 12+ BubbleMetadata requires FLAG_MUTABLE on the bubble activity PendingIntent.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        }

        val bubbleIntent = (bubbleInspectorIntentFactory ?: openInspectorIntentFactory)(appContext).apply {
            // Dedicated AppTraceBubbleActivity uses documentLaunchMode="always"; keep flags clean.
            setFlags(0)
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_FROM_BUBBLE, true)
        }
        val bubblePendingIntent = PendingIntent.getActivity(
            appContext,
            BUBBLE_REQUEST_CODE,
            bubbleIntent,
            flags,
        )

        val settings = settingsRepository.settings.value
        val appearance = bubbleAppearanceProvider(settings.interfaceId)
        val isDarkMode = isBubbleDarkMode(settings.themeMode)
        val apiCount = logs.size
        val eventCount = events.count { it.type == TraceEventType.EVENT }
        val issueCount = currentIssueCount(events = events)
        val badgeBitmap = createBubbleBadgeBitmap(
            apiCount = apiCount,
            eventCount = eventCount,
            issueCount = issueCount,
            isExpanded = isBubbleExpanded,
            appearance = appearance,
            isDarkMode = isDarkMode,
        )
        val icon = IconCompat.createWithBitmap(badgeBitmap)

        // Register the dynamic shortcut once (and refresh it once per update without double-calling
        // pushDynamicShortcut + updateShortcuts back-to-back, which triggers ShortcutService throttling
        // on rapid identical hits).
        updateBubbleShortcut(icon = icon)

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val canAutoBubble = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) &&
            (manager?.bubblePreference == NotificationManager.BUBBLE_PREFERENCE_ALL)

        val latestActionKey = latestBubbleActionKey(logs = logs, events = events)
        val showPeek = shouldShowBubblePeek(
            allowPeek = allowPeek,
            latestActionKey = latestActionKey,
            previousActionKey = lastBubbleActionKey,
        )
        if (showPeek) {
            lastBubbleActionKey = latestActionKey
            lastBubbleTimestampMs = System.currentTimeMillis()
        } else if (latestActionKey == null) {
            lastBubbleActionKey = null
        }
        val notificationTimestamp = if (lastBubbleTimestampMs > 0L) {
            lastBubbleTimestampMs
        } else {
            System.currentTimeMillis().also { lastBubbleTimestampMs = it }
        }

        // Only populate BubbleFlyoutView text when a new action actually occurred;
        // otherwise keep MessagingStyle empty when the OS suppresses the shade notification
        // so closing/collapsing/refreshing the bubble never pops up left flyout text.
        val suppressFlyout = !showPeek && canAutoBubble
        val (peekTitle, peekSubtitle) = if (suppressFlyout) {
            "" to ""
        } else {
            buildBubblePeekLines(
                logs = logs,
                events = events,
                fallbackTitle = summary,
                appearance = appearance,
                isDarkMode = isDarkMode,
            )
        }
        val longLabel = appContext.getString(R.string.apptrace_notification_long_label)
        val senderName = resolveBubbleSenderName(
            peekTitle = peekTitle,
            fallbackName = longLabel,
        )
        // Map line 1 -> senderName (top slot) and line 2 -> message (bottom slot)
        // so SystemUI's BubbleFlyoutView renders zero blank header space above the endpoint.
        // MessagingStyle requires a non-empty Person name even when flyout text is suppressed.
        val bot = Person.Builder()
            .setName(senderName)
            .setIcon(icon)
            .setImportant(true)
            .build()

        val messagingStyle = NotificationCompat.MessagingStyle(bot)
            .addMessage(peekSubtitle, notificationTimestamp, bot)

        val desiredHeight = settingsRepository.settings.value.bubbleSize.heightDp
        val bubbleMetadata = NotificationCompat.BubbleMetadata.Builder(bubblePendingIntent, icon)
            .setDesiredHeight(desiredHeight)
            .setAutoExpandBubble(autoExpand)
            // Hide the shade notification ONLY when the OS guarantees floating bubble display.
            .setSuppressNotification(canAutoBubble)
            .build()

        val deletePendingIntent = PendingIntent.getBroadcast(
            appContext,
            BUBBLE_DELETE_REQUEST_CODE,
            Intent(ACTION_BUBBLE_DISMISSED).setPackage(appContext.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val countExtras = android.os.Bundle().apply {
            putInt("apptrace_api_count", apiCount)
            putInt("apptrace_event_count", eventCount)
            putInt("apptrace_issue_count", issueCount)
            putLong("apptrace_update_ts", notificationTimestamp)
        }

        val notification = NotificationCompat.Builder(appContext, BUBBLE_CHANNEL_ID)
            .setSmallIcon(ServiceR.drawable.ic_apptrace_notification)
            .setLargeIcon(badgeBitmap)
            .setContentTitle(longLabel)
            .setContentText(summary)
            .setNumber(totalCount)
            .setWhen(notificationTimestamp)
            .setShowWhen(true)
            .setExtras(countExtras)
            .setShortcutId(BUBBLE_SHORTCUT_ID)
            .setStyle(messagingStyle)
            .setBubbleMetadata(bubbleMetadata)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(bubblePendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setOnlyAlertOnce(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(BUBBLE_NOTIFICATION_ID, notification)
            _isBubbleShowing.value = true
            true
        }.getOrDefault(defaultValue = false)
    }

    override fun dismissBubble() {
        lastBubbleActionKey = null
        lastBubbleTimestampMs = 0L
        _isBubbleShowing.value = false
        syncTaskRemovedService(enabled = false)
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(BUBBLE_NOTIFICATION_ID)
        }
    }

    override fun syncBubbleState() {
        if (!_isBubbleShowing.value) return
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val stillActive = runCatching {
            manager.activeNotifications.any { it.id == BUBBLE_NOTIFICATION_ID }
        }.getOrDefault(defaultValue = false)
        if (!stillActive) {
            _isBubbleShowing.value = false
        }
    }

    private enum class BubbleBadgeKind { API, EVENT, CRASH, WARNING }

    private fun currentIssueCount(events: List<TraceEvent>): Int {
        val leakCount = runCatching {
            val clazz = Class.forName("com.apptrace.leaks.utils.LeakWatcher")
            val instance = clazz.getField("INSTANCE")[null]
            @Suppress("UNCHECKED_CAST")
            (clazz.getMethod("getLeaks").invoke(instance) as? StateFlow<List<*>>)
                ?.value?.size ?: 0
        }.getOrDefault(0)
        return events.count {
            it.type == TraceEventType.CRASH || it.type == TraceEventType.ANR
        } + leakCount
    }

    private fun isBubbleDarkMode(themeMode: AppTraceThemeMode): Boolean = when (themeMode) {
        AppTraceThemeMode.DARK -> true
        AppTraceThemeMode.LIGHT -> false
        AppTraceThemeMode.SYSTEM -> {
            (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
    }

    private fun updateBubbleShortcut(icon: IconCompat) {
        val shortcutIntent = openInspectorIntentFactory(appContext).apply {
            action = Intent.ACTION_VIEW
        }
        val shortcut = ShortcutInfoCompat.Builder(appContext, BUBBLE_SHORTCUT_ID)
            .setShortLabel(appContext.getString(R.string.apptrace_shortcut_short_label))
            .setLongLabel(appContext.getString(R.string.apptrace_shortcut_long_label))
            .setIcon(icon)
            .setLongLived(true)
            .setIntent(shortcutIntent)
            .build()
        runCatching {
            if (!bubbleShortcutRegistered) {
                ShortcutManagerCompat.pushDynamicShortcut(appContext, shortcut)
                bubbleShortcutRegistered = true
            } else {
                ShortcutManagerCompat.updateShortcuts(appContext, listOf(shortcut))
            }
        }
    }

    private fun createBubbleBadgeBitmap(
        apiCount: Int,
        eventCount: Int,
        issueCount: Int,
        isExpanded: Boolean,
        appearance: AppTraceBubbleAppearance,
        isDarkMode: Boolean,
    ): Bitmap {
        val size = 192
        val bitmap = createBitmap(width = size, height = size)
        val canvas = Canvas(bitmap)
        val center = size / 2f
        val circleRadius = 74f

        // Primary circle matching active interface palette with crisp white border
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = appearance.circleHex(isDarkMode = isDarkMode).toColorInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(center, center, circleRadius, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
        }
        canvas.drawCircle(center, center, circleRadius - 2.75f, borderPaint)

        // Centered interface icon inside safe zone (clear of rim badges)
        val logoDrawable = ContextCompat.getDrawable(appContext, appearance.iconRes)?.mutate()
        if (logoDrawable != null) {
            appearance.iconTint(isDarkMode = isDarkMode)?.let { tintHex ->
                DrawableCompat.setTint(logoDrawable, tintHex.toColorInt())
            }
            val logoHalf = if (appearance.layout == AppTraceBubbleLayout.SIMPLE) 38 else 40
            logoDrawable.setBounds(
                (center - logoHalf).toInt(),
                (center - logoHalf).toInt(),
                (center + logoHalf).toInt(),
                (center + logoHalf).toInt(),
            )
            logoDrawable.draw(canvas)
        }

        if (appearance.layout == AppTraceBubbleLayout.SIMPLE) {
            // Single top-right warning badge pill matching Stitch Simple Settings preview
            if (issueCount > 0) {
                drawCornerCountPill(
                    canvas = canvas,
                    count = issueCount,
                    kind = BubbleBadgeKind.WARNING,
                    bgColor = appearance.badgeHex(isDarkMode = isDarkMode).toColorInt(),
                    contentColor = appearance.badgeContent(isDarkMode = isDarkMode).toColorInt(),
                    anchorX = size - 10f,
                    anchorY = 14f,
                    alignRight = true,
                    alignBottom = false,
                )
            }
            return bitmap
        }

        // Left-center Event Count Badge (#B45309 amber pill with bolt icon)
        if (eventCount > 0) {
            drawCornerCountPill(
                canvas = canvas,
                count = eventCount,
                kind = BubbleBadgeKind.EVENT,
                bgColor = "#B45309".toColorInt(),
                anchorX = 4f,
                anchorY = center,
                alignRight = false,
                alignBottom = false,
                centerVertically = true,
            )
        }

        // Top-right API Call Count Badge (#004CCD pill straddling upper-right rim)
        if (apiCount > 0) {
            drawCornerCountPill(
                canvas = canvas,
                count = apiCount,
                kind = BubbleBadgeKind.API,
                bgColor = "#004CCD".toColorInt(),
                anchorX = size - 10f,
                anchorY = 14f,
                alignRight = true,
                alignBottom = false,
            )
        }

        // Crash / ANR / Leak Count Badge (#BA1A1A pill with bug icon):
        // bottom-right when collapsed, bottom-left when expanded (clear of OS host badge).
        if (issueCount > 0) {
            drawCornerCountPill(
                canvas = canvas,
                count = issueCount,
                kind = BubbleBadgeKind.CRASH,
                bgColor = "#BA1A1A".toColorInt(),
                anchorX = if (isExpanded) 10f else size - 10f,
                anchorY = size - 14f,
                alignRight = !isExpanded,
                alignBottom = true,
            )
        }

        return bitmap
    }

    private fun drawCornerCountPill(
        canvas: Canvas,
        count: Int,
        kind: BubbleBadgeKind,
        bgColor: Int,
        anchorX: Float,
        anchorY: Float,
        alignRight: Boolean,
        alignBottom: Boolean,
        centerVertically: Boolean = false,
        contentColor: Int = Color.WHITE,
    ) {
        val label = if (count > 99) "99+" else count.toString()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = contentColor
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 26f
        }
        val iconW = 20f
        val gap = 4f
        val textW = textPaint.measureText(label)
        val padH = 10f
        val pillH = 44f
        val pillW = maxOf(pillH, padH + iconW + gap + textW + padH)
        val rectLeft = if (alignRight) anchorX - pillW else anchorX
        val rectTop = when {
            centerVertically -> anchorY - pillH / 2f
            alignBottom -> anchorY - pillH
            else -> anchorY
        }
        val rect = RectF(rectLeft, rectTop, rectLeft + pillW, rectTop + pillH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, bgPaint)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        }
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, strokePaint)

        // Draw crisp vector glyph (no font dependency)
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = contentColor
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = contentColor
            style = Paint.Style.FILL
        }
        val ix = rect.left + padH + iconW / 2f
        val iy = rect.centerY()
        when (kind) {
            BubbleBadgeKind.API -> {
                // Up/down arrows (swap_vert)
                canvas.drawLine(ix - 4f, iy + 6f, ix - 4f, iy - 6f, iconPaint)
                canvas.drawLine(ix - 7f, iy - 3f, ix - 4f, iy - 6f, iconPaint)
                canvas.drawLine(ix - 1f, iy - 3f, ix - 4f, iy - 6f, iconPaint)
                canvas.drawLine(ix + 4f, iy - 6f, ix + 4f, iy + 6f, iconPaint)
                canvas.drawLine(ix + 1f, iy + 3f, ix + 4f, iy + 6f, iconPaint)
                canvas.drawLine(ix + 7f, iy + 3f, ix + 4f, iy + 6f, iconPaint)
            }

            BubbleBadgeKind.EVENT -> {
                // Crisp lightning bolt (bolt)
                val bolt = Path().apply {
                    moveTo(ix + 1.5f, iy - 8f)
                    lineTo(ix - 5.5f, iy + 1f)
                    lineTo(ix + 0.5f, iy + 1f)
                    lineTo(ix - 1.5f, iy + 8f)
                    lineTo(ix + 5.5f, iy - 1f)
                    lineTo(ix - 0.5f, iy - 1f)
                    close()
                }
                canvas.drawPath(bolt, fillPaint)
            }

            BubbleBadgeKind.CRASH -> {
                // Material bug_report silhouette (matches reference screenshot)
                val body = Path().apply {
                    addRoundRect(
                        RectF(ix - 4.8f, iy - 2.6f, ix + 4.8f, iy + 7.2f),
                        4.8f,
                        4.8f,
                        Path.Direction.CW,
                    )
                }
                canvas.drawPath(body, fillPaint)
                // Head dome sitting on top of body
                canvas.drawCircle(ix, iy - 4.6f, 2.7f, fillPaint)
                // Antennae
                val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = contentColor
                    style = Paint.Style.STROKE
                    strokeWidth = 2.0f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawLine(ix - 1.6f, iy - 6.6f, ix - 3.6f, iy - 8.6f, legPaint)
                canvas.drawLine(ix + 1.6f, iy - 6.6f, ix + 3.6f, iy - 8.6f, legPaint)
                // 3 pairs of angled legs (Material bug_report style)
                canvas.drawLine(ix - 4.4f, iy - 0.8f, ix - 7.8f, iy - 2.2f, legPaint)
                canvas.drawLine(ix - 4.8f, iy + 2.2f, ix - 8.0f, iy + 2.2f, legPaint)
                canvas.drawLine(ix - 4.4f, iy + 5.2f, ix - 7.8f, iy + 6.6f, legPaint)
                canvas.drawLine(ix + 4.4f, iy - 0.8f, ix + 7.8f, iy - 2.2f, legPaint)
                canvas.drawLine(ix + 4.8f, iy + 2.2f, ix + 8.0f, iy + 2.2f, legPaint)
                canvas.drawLine(ix + 4.4f, iy + 5.2f, ix + 7.8f, iy + 6.6f, legPaint)
                // Subtle vertical seam line matching bug_report icon
                val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(ix, iy - 1.4f, ix, iy + 5.8f, seamPaint)
                // Horizontal wing bar
                canvas.drawLine(ix - 2.8f, iy + 1.8f, ix + 2.8f, iy + 1.8f, seamPaint)
            }

            BubbleBadgeKind.WARNING -> {
                // Warning triangle with cutout exclamation mark matching Icons.Rounded.Warning
                val triangle = Path().apply {
                    moveTo(ix, iy - 7.5f)
                    lineTo(ix + 8f, iy + 6.5f)
                    lineTo(ix - 8f, iy + 6.5f)
                    close()
                }
                canvas.drawPath(triangle, fillPaint)
                val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    style = Paint.Style.STROKE
                    strokeWidth = 2.0f
                    strokeCap = Paint.Cap.ROUND
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    style = Paint.Style.FILL
                }
                canvas.drawLine(ix, iy - 2.8f, ix, iy + 1.6f, markPaint)
                canvas.drawCircle(ix, iy + 4.1f, 1.1f, dotPaint)
            }
        }

        val textX = rect.left + padH + iconW + gap
        val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, textX, textY, textPaint)
    }

    private fun buildBubblePeekLines(
        logs: List<NetworkLog>,
        events: List<TraceEvent>,
        fallbackTitle: String,
        appearance: AppTraceBubbleAppearance,
        isDarkMode: Boolean,
    ): Pair<CharSequence, CharSequence> {
        val latestLog = logs.maxByOrNull { it.requestTimeMillis }
        val latestEvent = events.maxByOrNull { it.timestampMillis }
        val useEvent = latestEvent != null &&
            (latestLog == null || latestEvent.timestampMillis >= latestLog.requestTimeMillis)

        val colors = bubblePeekColors(isDarkMode = isDarkMode, appearance = appearance)

        val line1: String
        val line1Color: Int
        val line2: String

        val now = System.currentTimeMillis()
        val isRecentEvent = latestEvent != null && (now - latestEvent.timestampMillis) < 30_000L
        val isRecentLog = latestLog != null && (now - latestLog.requestTimeMillis) < 30_000L

        when {
            useEvent && isRecentEvent -> {
                val isIssue = latestEvent.type == TraceEventType.CRASH ||
                    latestEvent.type == TraceEventType.ANR
                val shortTitle = latestEvent.title.replace(oldValue = "\n", newValue = " ").trim().take(n = 28)
                line1 = "$BUBBLE_PEEK_PREFIX${latestEvent.type.badgeLabel} $shortTitle"
                line1Color = (if (isIssue) colors.issueHex else colors.infoHex).toColorInt()
                line2 = formatBubblePeekSubtitle(durationMs = null)
            }
            latestLog != null && isRecentLog -> {
                val status = latestLog.statusCode?.toString() ?: if (latestLog.error != null) {
                    appContext.getString(R.string.apptrace_status_err)
                } else {
                    appContext.getString(R.string.apptrace_notification_status_pending)
                }
                val isError = (latestLog.statusCode ?: 0) >= 400 || latestLog.error != null
                val path = latestLog.path.ifBlank { "/" }.replace(oldValue = "\n", newValue = " ").trim()
                val shortPath = if (path.length > 24) "${path.take(23)}…" else path
                line1 = "$BUBBLE_PEEK_PREFIX$status ${latestLog.method} $shortPath"
                line1Color = (if (isError) colors.issueHex else colors.primaryHex).toColorInt()
                line2 = formatBubblePeekSubtitle(durationMs = latestLog.durationMs)
            }
            else -> {
                val longLabel = appContext.getString(R.string.apptrace_notification_long_label)
                val tapInspect = appContext.getString(R.string.apptrace_notification_tap_inspect)
                line1 = "$BUBBLE_PEEK_PREFIX$longLabel"
                line1Color = colors.primaryHex.toColorInt()
                line2 = "$BUBBLE_PEEK_PREFIX$tapInspect"
            }
        }

        val styledTitle = SpannableStringBuilder(line1).apply {
            setSpan(
                ForegroundColorSpan(line1Color),
                0,
                line1.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            setSpan(
                TypefaceSpan("monospace"),
                0,
                line1.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        val styledSubtitle = SpannableStringBuilder(line2).apply {
            setSpan(
                ForegroundColorSpan(Color.TRANSPARENT),
                0,
                BUBBLE_PEEK_PREFIX.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            setSpan(
                TypefaceSpan("monospace"),
                0,
                BUBBLE_PEEK_PREFIX.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            setSpan(
                ForegroundColorSpan(colors.subtitleHex.toColorInt()),
                BUBBLE_PEEK_PREFIX.length,
                line2.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            setSpan(
                RelativeSizeSpan(0.9f),
                BUBBLE_PEEK_PREFIX.length,
                line2.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        return styledTitle to styledSubtitle
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            // Remove legacy low-importance channel so upgraded installations show the notification in the tray.
            runCatching { manager?.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
            val summaryChannel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.apptrace_notification_channel_summary_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = appContext.getString(R.string.apptrace_notification_channel_summary_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
            val bubbleChannel = NotificationChannel(
                BUBBLE_CHANNEL_ID,
                appContext.getString(R.string.apptrace_notification_channel_bubble_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = appContext.getString(R.string.apptrace_notification_channel_bubble_description)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setAllowBubbles(true)
                }
            }
            manager?.createNotificationChannel(summaryChannel)
            manager?.createNotificationChannel(bubbleChannel)
        }
    }

    override fun cancel() {
        lastBubbleActionKey = null
        lastBubbleTimestampMs = 0L
        _isBubbleShowing.value = false
        runCatching {
            val nm = NotificationManagerCompat.from(appContext)
            nm.cancel(NOTIFICATION_ID)
            nm.cancel(BUBBLE_NOTIFICATION_ID)
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(clearReceiver) }
            receiverRegistered = false
        }
        cancel()
    }

    companion object {
        private const val TAG = "AppTraceNotification"
        const val NOTIFICATION_ID = 77101
        const val BUBBLE_NOTIFICATION_ID = 77103
        const val BUBBLE_REQUEST_CODE = 1003
        const val BUBBLE_DELETE_REQUEST_CODE = 1004
        private const val BUBBLE_RESIZE_REOPEN_DELAY_MS = 300L
        const val BUBBLE_SHORTCUT_ID = "apptrace_bubble_shortcut"
        const val CHANNEL_ID = "apptrace_inspector_v2"
        private const val LEGACY_CHANNEL_ID = "apptrace_inspector"
        const val BUBBLE_CHANNEL_ID = "apptrace_bubbles"
        const val ACTION_CLEAR = "com.apptrace.ACTION_CLEAR_FEED"
        const val ACTION_BUBBLE_DISMISSED = "com.apptrace.ACTION_BUBBLE_DISMISSED"
        const val ACTION_BUBBLE_EXPANDED = "com.apptrace.ACTION_BUBBLE_EXPANDED"
        const val ACTION_BUBBLE_COLLAPSED = "com.apptrace.ACTION_BUBBLE_COLLAPSED"
        const val EXTRA_FROM_BUBBLE = "apptrace_from_bubble"
        internal const val SUMMARY_NOTIFICATION_AUTO_CANCEL = false
        internal const val BUBBLE_PEEK_PREFIX = "● "

        /**
         * Returns a stable identity key for the latest captured network log or trace event,
         * or `null` when no action has been recorded yet.
         */
        internal fun latestBubbleActionKey(
            logs: List<NetworkLog>,
            events: List<TraceEvent>,
        ): String? {
            val latestLog = logs.maxByOrNull { it.requestTimeMillis }
            val latestEvent = events.maxByOrNull { it.timestampMillis }
            val useEvent = latestEvent != null &&
                (latestLog == null || latestEvent.timestampMillis >= latestLog.requestTimeMillis)
            return when {
                useEvent -> "event:${latestEvent.id}:${latestEvent.timestampMillis}"
                latestLog != null -> "log:${latestLog.id}:${latestLog.statusCode}:${latestLog.requestTimeMillis}"
                else -> null
            }
        }

        /**
         * Returns `true` only when [allowPeek] is enabled and a new non-null action arrived.
         */
        internal fun shouldShowBubblePeek(
            allowPeek: Boolean,
            latestActionKey: String?,
            previousActionKey: String?,
        ): Boolean = allowPeek && latestActionKey != null && latestActionKey != previousActionKey

        /**
         * Ensures `MessagingStyle` always receives a non-empty [Person] name even when
         * bubble flyout text is suppressed or localized fallback text is blank.
         */
        internal fun resolveBubbleSenderName(
            peekTitle: CharSequence,
            fallbackName: String,
        ): CharSequence = when {
            peekTitle.isNotBlank() -> peekTitle
            fallbackName.isNotBlank() -> fallbackName
            else -> "App Trace"
        }

        internal fun formatBubblePeekSubtitle(durationMs: Long?): String = if (durationMs != null) {
            "$BUBBLE_PEEK_PREFIX$durationMs ms • Tap to inspect"
        } else {
            "${BUBBLE_PEEK_PREFIX}Tap to inspect"
        }

        internal data class BubblePeekColors(
            val primaryHex: String,
            val issueHex: String,
            val infoHex: String,
            val subtitleHex: String,
        )

        internal fun bubblePeekColors(
            isDarkMode: Boolean,
            appearance: AppTraceBubbleAppearance = AppTraceBubbleAppearance.Classic,
        ): BubblePeekColors = if (isDarkMode) {
            BubblePeekColors(
                primaryHex = appearance.peekPrimaryDarkHex,
                issueHex = appearance.peekIssueDarkHex,
                infoHex = appearance.peekInfoDarkHex,
                subtitleHex = appearance.peekSubtitleDarkHex,
            )
        } else {
            BubblePeekColors(
                primaryHex = appearance.peekPrimaryLightHex,
                issueHex = appearance.peekIssueLightHex,
                infoHex = appearance.peekInfoLightHex,
                subtitleHex = appearance.peekSubtitleLightHex,
            )
        }
    }
}
