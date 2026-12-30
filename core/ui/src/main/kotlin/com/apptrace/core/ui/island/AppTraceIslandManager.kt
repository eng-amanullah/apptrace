package com.apptrace.core.ui.island

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.apptrace.core.ui.island.model.AppTraceCutoutPosition
import com.apptrace.core.ui.island.model.AppTraceIslandConfig
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.IslandDeliveryTier
import com.apptrace.core.ui.island.service.AppTraceIslandAccessibilityService
import com.apptrace.core.ui.island.service.ComposeIslandService
import com.apptrace.core.ui.island.state.IslandStateHolder
import com.apptrace.core.ui.island.util.AppTraceCutoutDetector
import com.apptrace.core.ui.island.util.AppTraceIslandAggregator
import com.apptrace.core.ui.island.util.AppTraceIslandNotification
import com.apptrace.core.ui.island.util.IslandDeliverySelector
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import kotlinx.coroutines.flow.StateFlow

/**
 * Public SDK controller for the AppTrace Dynamic Island across Android API 24–36+.
 * Automatically selects the best available delivery tier:
 * Accessibility camera-hole overlay → Below-StatusBar overlay → Android 16+ Live Update → Notification.
 */
object AppTraceIslandManager {

    private var currentConfig = AppTraceIslandConfig()
    private var appContext: Context? = null
    private var onInspectListener: ((Context, AppTraceIslandEvent) -> Unit)? = null
    private var inspectPendingIntentFactory: ((Context) -> PendingIntent?)? = null
    @Volatile
    private var isCapturePaused: Boolean = false

    val activeEvent: StateFlow<AppTraceIslandEvent?> get() = AppTraceIslandAggregator.activeEvent
    val activeEventCount: StateFlow<Int> get() = AppTraceIslandAggregator.activeEventCount

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** Toggles paused visual delivery state from the expanded Dynamic Island header. */
    internal fun togglePaused() {
        val next = !isCapturePaused
        isCapturePaused = next
        IslandStateHolder.update { it.copy(isPaused = next) }
    }

    /** Registers a host callback invoked when the user taps Inspect on the Dynamic Island. */
    fun setOnInspectListener(listener: ((Context, AppTraceIslandEvent) -> Unit)?) {
        onInspectListener = listener
    }

    /** Registers a [PendingIntent] factory used by Live Updates and fallback notifications. */
    fun setInspectPendingIntentFactory(factory: ((Context) -> PendingIntent?)?) {
        inspectPendingIntentFactory = factory
    }

    /** Dispatches an inspect action from the overlay service to the registered host listener. */
    internal fun onInspectClicked(context: Context, event: AppTraceIslandEvent) {
        onInspectListener?.invoke(context, event)
    }

    fun configure(config: AppTraceIslandConfig) {
        currentConfig = config
        AppTraceIslandAggregator.updateConfig(newConfig = config)
    }

    /** Returns true for all supported Android SDKs (API 24+) via the 4-tier delivery fallback. */
    fun isSupported(context: Context? = appContext): Boolean {
        return (context ?: appContext) != null
    }

    /** Returns true if Dynamic Island is enabled in config and initialized with a context. */
    fun isEnabled(context: Context? = appContext): Boolean {
        return currentConfig.enabled && isSupported(context)
    }

    /** Returns true if Android 16+ promoted Live Update notifications are permitted. */
    fun canPostPromotedNotifications(context: Context): Boolean {
        return AppTraceIslandNotification.canPostPromotedNotifications(context = context)
    }

    /** Returns true if the optional camera-hole Accessibility overlay service is enabled. */
    fun isAccessibilityOverlayEnabled(context: Context): Boolean {
        return AppTraceIslandAccessibilityService.isEnabled(context = context)
    }

    /** Creates an intent opening Android's Live Update / notification promotion settings. */
    fun createPromotedNotificationSettingsIntent(context: Context): Intent {
        return AppTraceIslandNotification.createPromotedNotificationSettingsIntent(context = context)
    }

    /** Creates an intent opening Android Accessibility Settings for the camera-hole overlay. */
    fun createAccessibilitySettingsIntent(): Intent {
        return AppTraceIslandAccessibilityService.createSettingsIntent()
    }

    /** Resolves which [IslandDeliveryTier] will currently be used on this device. */
    fun resolveActiveTier(context: Context): IslandDeliveryTier {
        return IslandDeliverySelector.selectTier(
            mode = currentConfig.mode,
            sdkInt = Build.VERSION.SDK_INT,
            canPostPromotedNotifications = canPostPromotedNotifications(context = context),
            isAccessibilityOverlayEnabled = isAccessibilityOverlayEnabled(context = context),
            canDrawOverlays = AppTracePermissionUtils.canDrawOverlays(context = context),
        )
    }

    fun onNetworkLogCaptured(log: NetworkLog) {
        val ctx = appContext ?: return
        onNetworkLogCaptured(ctx, log)
    }

    fun onNetworkLogCaptured(context: Context, log: NetworkLog) {
        appContext = context.applicationContext
        if (!isEnabled(context) || isCapturePaused) return
        AppTraceIslandAggregator.processNetworkLog(log = log)
        deliverEvent(context)
    }

    fun onTraceEventCaptured(event: TraceEvent) {
        val ctx = appContext ?: return
        onTraceEventCaptured(ctx, event)
    }

    fun onTraceEventCaptured(context: Context, event: TraceEvent) {
        appContext = context.applicationContext
        if (!isEnabled(context) || isCapturePaused) return
        AppTraceIslandAggregator.processTraceEvent(event = event)
        deliverEvent(context)
    }

    private fun deliverEvent(context: Context) {
        val event = AppTraceIslandAggregator.activeEvent.value ?: return
        val count = AppTraceIslandAggregator.activeEventCount.value
        val tier = resolveActiveTier(context = context)
        val contentIntent = inspectPendingIntentFactory?.invoke(context)

        when (tier) {
            IslandDeliveryTier.LIVE_UPDATE -> {
                stopComposeOverlayService(context = context)
                updateIslandState(
                    context = context,
                    event = event,
                    count = count,
                    isVisible = false,
                    isOverCutout = false,
                    tier = tier,
                )
                AppTraceIslandNotification.postLiveUpdateOrNotification(
                    context = context,
                    event = event,
                    eventCount = count,
                    contentIntent = contentIntent,
                )
            }

            IslandDeliveryTier.ACCESSIBILITY_OVERLAY -> {
                stopComposeOverlayService(context = context)
                AppTraceIslandNotification.clearNotification(context = context)
                updateIslandState(
                    context = context,
                    event = event,
                    count = count,
                    isVisible = true,
                    isOverCutout = true,
                    tier = tier,
                )
            }

            IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR -> {
                AppTraceIslandNotification.clearNotification(context = context)
                updateIslandState(
                    context = context,
                    event = event,
                    count = count,
                    isVisible = true,
                    isOverCutout = false,
                    tier = tier,
                )
                val started = startComposeOverlayService(context = context)
                if (!started) {
                    AppTraceIslandNotification.postNotification(
                        context = context,
                        event = event,
                        contentIntent = contentIntent,
                    )
                }
            }

            IslandDeliveryTier.NOTIFICATION -> {
                stopComposeOverlayService(context = context)
                updateIslandState(
                    context = context,
                    event = event,
                    count = count,
                    isVisible = false,
                    isOverCutout = false,
                    tier = tier,
                )
                AppTraceIslandNotification.postNotification(
                    context = context,
                    event = event,
                    contentIntent = contentIntent,
                )
            }
        }
    }

    private fun updateIslandState(
        context: Context,
        event: AppTraceIslandEvent,
        count: Int,
        isVisible: Boolean,
        isOverCutout: Boolean,
        tier: IslandDeliveryTier,
    ) {
        val cutoutInfo = AppTraceCutoutDetector.detect(context)
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val cutoutWidthDp = (cutoutInfo.cutoutWidthPx / density).toInt().coerceAtLeast(18)
        val cutoutHeightDp = (cutoutInfo.cutoutHeightPx / density).toInt().coerceAtLeast(32)
        val statusBarHeightDp = (cutoutInfo.statusBarHeightPx / density).toInt().coerceAtLeast(32)
        val isLeft = cutoutInfo.position == AppTraceCutoutPosition.LEFT_PUNCH_HOLE

        val hostAppName = runCatching {
            context.applicationInfo.loadLabel(context.packageManager).toString()
        }.getOrDefault(defaultValue = "")

        IslandStateHolder.update {
            it.copy(
                isVisible = isVisible,
                activeEvent = event,
                activeEventCount = count,
                apiCount = AppTraceIslandAggregator.apiCount.value,
                crashCount = AppTraceIslandAggregator.crashCount.value,
                eventCount = AppTraceIslandAggregator.eventCount.value,
                isPaused = isCapturePaused,
                hostAppName = hostAppName,
                peekSequence = if (isVisible) it.peekSequence + 1 else it.peekSequence,
                cutoutWidthDp = cutoutWidthDp,
                cutoutHeightDp = cutoutHeightDp,
                statusBarHeightDp = statusBarHeightDp,
                cutoutPosition = cutoutInfo.position,
                isLeftCutout = isLeft,
                isOverCutout = isOverCutout,
                deliveryTier = tier,
                autoCollapseDelayMs = currentConfig.autoCollapseDelayMs,
            )
        }
    }

    private fun startComposeOverlayService(context: Context): Boolean {
        val intent = Intent(context, ComposeIslandService::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.startForegroundService(intent) }.isSuccess
        } else {
            runCatching { context.startService(intent) }.isSuccess
        }
    }

    private fun stopComposeOverlayService(context: Context) {
        runCatching { context.stopService(Intent(context, ComposeIslandService::class.java)) }
    }

    fun clear(context: Context? = appContext) {
        isCapturePaused = false
        AppTraceIslandAggregator.clear()
        IslandStateHolder.clear()
        val targetContext = context ?: appContext
        if (targetContext != null) {
            AppTraceIslandNotification.clearNotification(context = targetContext)
            stopComposeOverlayService(context = targetContext)
        }
    }

    fun getCutoutInfo(context: Context? = appContext) =
        (context ?: appContext)?.let { AppTraceCutoutDetector.detect(context = it) }
}
