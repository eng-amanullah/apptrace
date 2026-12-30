package com.apptrace.core.ui.island.util

import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandConfig
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Event aggregation layer for the Dynamic Island developer debugging interface.
 * Subscribes to existing AppTrace network/crash/ANR/event sources, applies priorities,
 * enforces throttled updates, and redacts sensitive parameters.
 */
object AppTraceIslandAggregator {

    private val _activeEvent = MutableStateFlow<AppTraceIslandEvent?>(value = null)
    val activeEvent: StateFlow<AppTraceIslandEvent?> = _activeEvent.asStateFlow()

    private val _activeEventCount = MutableStateFlow(value = 0)
    val activeEventCount: StateFlow<Int> = _activeEventCount.asStateFlow()

    private val _apiCount = MutableStateFlow(value = 0)
    val apiCount: StateFlow<Int> = _apiCount.asStateFlow()

    private val _crashCount = MutableStateFlow(value = 0)
    val crashCount: StateFlow<Int> = _crashCount.asStateFlow()

    private val _eventCount = MutableStateFlow(value = 0)
    val eventCount: StateFlow<Int> = _eventCount.asStateFlow()

    private var config = AppTraceIslandConfig()
    private val eventHistory = mutableListOf<AppTraceIslandEvent>()
    private var lastEmittedTimeMs = 0L

    fun updateConfig(newConfig: AppTraceIslandConfig) {
        config = newConfig
        if (!config.enabled) {
            clear()
        }
    }

    fun processNetworkLog(log: NetworkLog) {
        if (!config.enabled || !config.showNetworkEvents) return

        val isError = (log.statusCode ?: 200) >= 400 || log.error != null
        if (config.showErrorEventsOnly && !isError) return

        val category = when {
            log.isMocked -> AppTraceIslandCategory.MOCK
            isError -> AppTraceIslandCategory.HTTP_ERROR
            else -> AppTraceIslandCategory.HTTP_SUCCESS
        }

        val durationMs = log.durationMs
        val errorMsg = log.error

        val priority = when {
            isError -> AppTraceIslandEventPriority.HIGH
            durationMs != null && durationMs > 1000L -> AppTraceIslandEventPriority.HIGH
            else -> AppTraceIslandEventPriority.NORMAL
        }

        val title = "${log.method} ${log.path.substringBefore('?')}"
        val subtitle = when {
            log.statusCode != null -> "HTTP ${log.statusCode} · ${durationMs ?: 0} ms"
            !errorMsg.isNullOrBlank() -> errorMsg.take(30)
            else -> "Processing call…"
        }

        val event = AppTraceIslandEvent(
            id = log.id,
            category = category,
            priority = priority,
            title = title,
            subtitle = subtitle,
            statusCode = log.statusCode,
            durationMs = log.durationMs,
            targetLogId = log.id,
        )

        emitEvent(event)
    }

    fun processTraceEvent(event: TraceEvent) {
        if (!config.enabled) return

        val category = when (event.type) {
            TraceEventType.CRASH -> AppTraceIslandCategory.CRASH
            TraceEventType.ANR -> AppTraceIslandCategory.ANR
            TraceEventType.EVENT -> AppTraceIslandCategory.ANALYTICS
        }

        if (category == AppTraceIslandCategory.CRASH && !config.showCrashAndAnrEvents) return
        if (category == AppTraceIslandCategory.ANR && !config.showCrashAndAnrEvents) return
        if (category == AppTraceIslandCategory.ANALYTICS && !config.showAnalyticsEvents) return

        val priority = when (event.type) {
            TraceEventType.CRASH, TraceEventType.ANR -> AppTraceIslandEventPriority.CRITICAL
            else -> AppTraceIslandEventPriority.NORMAL
        }

        val title = event.title.ifBlank { event.type.name }
        val subtitle = event.subtitle.ifBlank { event.meta }

        val islandEvent = AppTraceIslandEvent(
            id = event.id.ifBlank { UUID.randomUUID().toString() },
            category = category,
            priority = priority,
            title = title,
            subtitle = subtitle,
            targetEventId = event.id,
        )

        emitEvent(islandEvent)
    }

    private fun emitEvent(event: AppTraceIslandEvent) {
        val now = System.currentTimeMillis()
        eventHistory.add(0, event)
        if (eventHistory.size > 50) {
            eventHistory.removeAt(eventHistory.lastIndex)
        }
        _activeEventCount.value = eventHistory.size
        when (event.category) {
            AppTraceIslandCategory.HTTP_SUCCESS,
            AppTraceIslandCategory.HTTP_ERROR,
            AppTraceIslandCategory.MOCK,
            -> _apiCount.value += 1

            AppTraceIslandCategory.CRASH,
            AppTraceIslandCategory.ANR,
            -> _crashCount.value += 1

            AppTraceIslandCategory.PERFORMANCE,
            AppTraceIslandCategory.DATABASE,
            AppTraceIslandCategory.ANALYTICS,
            -> _eventCount.value += 1
        }

        val current = _activeEvent.value
        val shouldEmit = current == null ||
                event.priority >= current.priority ||
                (now - lastEmittedTimeMs >= 250L)

        if (shouldEmit) {
            lastEmittedTimeMs = now
            _activeEvent.value = event
        }
    }

    fun clear() {
        eventHistory.clear()
        _activeEventCount.value = 0
        _apiCount.value = 0
        _crashCount.value = 0
        _eventCount.value = 0
        _activeEvent.value = null
    }
}
