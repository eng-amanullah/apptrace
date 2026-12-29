package com.apptrace.core.ui.island

import android.content.Context
import android.content.Intent
import android.os.Build
import com.apptrace.core.ui.island.model.AppTraceCutoutPosition
import com.apptrace.core.ui.island.model.AppTraceIslandConfig
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandMode
import com.apptrace.core.ui.island.service.ComposeIslandService
import com.apptrace.core.ui.island.state.IslandStateHolder
import com.apptrace.core.ui.island.util.AppTraceCutoutDetector
import com.apptrace.core.ui.island.util.AppTraceIslandAggregator
import com.apptrace.core.ui.island.util.AppTraceIslandNotification
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import kotlinx.coroutines.flow.StateFlow

/**
 * Public SDK Controller for the AppTrace Dynamic Island developer debugging interface.
 * Enabled by default for supported devices with display cutouts on Android 9+ (API 28+).
 */
object AppTraceIslandManager {

    private var currentConfig = AppTraceIslandConfig()
    private var appContext: Context? = null

    val activeEvent: StateFlow<AppTraceIslandEvent?> get() = AppTraceIslandAggregator.activeEvent
    val activeEventCount: StateFlow<Int> get() = AppTraceIslandAggregator.activeEventCount

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun configure(config: AppTraceIslandConfig) {
        currentConfig = config
        AppTraceIslandAggregator.updateConfig(newConfig = config)
    }

    /** Returns true if the device running Android 9+ (API 28+) has a display cutout or notch. */
    fun isSupported(context: Context? = appContext): Boolean {
        val targetContext = context ?: appContext ?: return false
        return AppTraceCutoutDetector.isSupportedDevice(targetContext)
    }

    /** Returns true if Dynamic Island is enabled AND supported on this device. */
    fun isEnabled(context: Context? = appContext): Boolean {
        return currentConfig.enabled && isSupported(context)
    }

    fun onNetworkLogCaptured(log: NetworkLog) {
        val ctx = appContext ?: return
        onNetworkLogCaptured(ctx, log)
    }

    fun onNetworkLogCaptured(context: Context, log: NetworkLog) {
        appContext = context.applicationContext
        if (!isEnabled(context)) return
        AppTraceIslandAggregator.processNetworkLog(log = log)
        deliverEvent(context)
    }

    fun onTraceEventCaptured(event: TraceEvent) {
        val ctx = appContext ?: return
        onTraceEventCaptured(ctx, event)
    }

    fun onTraceEventCaptured(context: Context, event: TraceEvent) {
        appContext = context.applicationContext
        if (!isEnabled(context)) return
        AppTraceIslandAggregator.processTraceEvent(event = event)
        deliverEvent(context)
    }

    private fun deliverEvent(context: Context) {
        val event = AppTraceIslandAggregator.activeEvent.value ?: return
        val count = AppTraceIslandAggregator.activeEventCount.value
        val hasOverlay = AppTracePermissionUtils.canDrawOverlays(context = context)

        if (hasOverlay && currentConfig.mode != AppTraceIslandMode.NOTIFICATION_ONLY) {
            val cutoutInfo = AppTraceCutoutDetector.detect(context)
            val isLeft = cutoutInfo.position == AppTraceCutoutPosition.LEFT_PUNCH_HOLE
            val cutoutWidthDp = (cutoutInfo.cutoutWidthPx / context.resources.displayMetrics.density).toInt().coerceAtLeast(16)

            IslandStateHolder.update {
                it.copy(
                    isVisible = true,
                    activeEvent = event,
                    activeEventCount = count,
                    cutoutWidthDp = cutoutWidthDp,
                    isLeftCutout = isLeft,
                )
            }

            val intent = Intent(context, ComposeIslandService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.startForegroundService(intent) }
            } else {
                runCatching { context.startService(intent) }
            }
        } else {
            AppTraceIslandNotification.postNotification(context = context, event = event)
        }
    }

    fun clear(context: Context? = appContext) {
        AppTraceIslandAggregator.clear()
        IslandStateHolder.clear()
        val targetContext = context ?: appContext
        if (targetContext != null) {
            AppTraceIslandNotification.clearNotification(context = targetContext)
            runCatching { targetContext.stopService(Intent(targetContext, ComposeIslandService::class.java)) }
        }
    }

    fun getCutoutInfo(context: Context? = appContext) =
        (context ?: appContext)?.let { AppTraceCutoutDetector.detect(context = it) }
}
