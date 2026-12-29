package com.apptrace.core.ui.island

import android.content.Context
import com.apptrace.core.ui.island.model.AppTraceIslandConfig
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.util.AppTraceCutoutDetector
import com.apptrace.core.ui.island.util.AppTraceIslandAggregator
import com.apptrace.core.ui.island.util.AppTraceIslandNotification
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import kotlinx.coroutines.flow.StateFlow

/**
 * Public SDK Controller for the AppTrace Dynamic Island developer debugging interface.
 * Lazy-initialized, lightweight, and offline-first.
 */
object AppTraceIslandManager {

    private var currentConfig = AppTraceIslandConfig()

    val activeEvent: StateFlow<AppTraceIslandEvent?> get() = AppTraceIslandAggregator.activeEvent
    val activeEventCount: StateFlow<Int> get() = AppTraceIslandAggregator.activeEventCount

    fun configure(config: AppTraceIslandConfig) {
        currentConfig = config
        AppTraceIslandAggregator.updateConfig(newConfig = config)
    }

    fun isEnabled(): Boolean = currentConfig.enabled

    fun onNetworkLogCaptured(context: Context, log: NetworkLog) {
        if (!currentConfig.enabled) return
        AppTraceIslandAggregator.processNetworkLog(log = log)
        deliverEvent(context)
    }

    fun onTraceEventCaptured(context: Context, event: TraceEvent) {
        if (!currentConfig.enabled) return
        AppTraceIslandAggregator.processTraceEvent(event = event)
        deliverEvent(context)
    }

    private fun deliverEvent(context: Context) {
        val event = AppTraceIslandAggregator.activeEvent.value ?: return
        val hasOverlay = AppTracePermissionUtils.canDrawOverlays(context = context)

        if (!hasOverlay) {
            AppTraceIslandNotification.postNotification(context = context, event = event)
        }
    }

    fun clear(context: Context) {
        AppTraceIslandAggregator.clear()
        AppTraceIslandNotification.clearNotification(context = context)
    }

    fun getCutoutInfo(context: Context) = AppTraceCutoutDetector.detect(context = context)
}
