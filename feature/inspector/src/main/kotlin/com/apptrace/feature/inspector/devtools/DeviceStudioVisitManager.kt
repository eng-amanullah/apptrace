package com.apptrace.feature.inspector.devtools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class DeviceStudioVisitStatus {
    ACTIVE,
    COMPLETED,
}

data class DeviceStudioVisit(
    val visitId: String,
    val toolKey: String,
    val visitNumber: Int,
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val status: DeviceStudioVisitStatus = DeviceStudioVisitStatus.ACTIVE,
    val summary: Map<String, String> = emptyMap(),
) {
    val durationMillis: Long?
        get() = endedAtMillis?.let { (it - startedAtMillis).coerceAtLeast(0L) }
}

data class DeviceStudioVisitRetention(
    val defaultCompletedVisits: Int = 20,
    val completedVisitsByTool: Map<String, Int> = mapOf(
        "logcat" to 10,
        "leaks" to 20,
        "profiler" to 20,
        "recomposition" to 20,
        "lifecycle" to 20,
    ),
) {
    fun limitFor(toolKey: String): Int =
        (completedVisitsByTool[toolKey] ?: defaultCompletedVisits).coerceAtLeast(0)
}

/**
 * Shared process-memory visit metadata for Device Studio collectors.
 *
 * Feature modules keep their typed, bounded detail snapshots keyed by [visitId]; this
 * manager owns visit identity, active/completed state, ordering, retention, and summaries.
 */
object DeviceStudioVisitManager {
    private val lock = Any()
    private val activeByTool = linkedMapOf<String, DeviceStudioVisit>()
    private val completedByTool = linkedMapOf<String, List<DeviceStudioVisit>>()
    private val nextVisitNumberByTool = linkedMapOf<String, Int>()
    private val historyClearers = linkedMapOf<String, () -> Unit>()
    private val _visits = MutableStateFlow<List<DeviceStudioVisit>>(emptyList())
    val visits: StateFlow<List<DeviceStudioVisit>> = _visits.asStateFlow()

    @Volatile
    var retention: DeviceStudioVisitRetention = DeviceStudioVisitRetention()

    fun begin(toolKey: String, nowMillis: Long = System.currentTimeMillis()): DeviceStudioVisit {
        require(toolKey.isNotBlank()) { "toolKey must not be blank" }
        synchronized(lock) {
            activeByTool[toolKey]?.let { return it }
            val number = (nextVisitNumberByTool[toolKey] ?: 0) + 1
            nextVisitNumberByTool[toolKey] = number
            val visit = DeviceStudioVisit(
                visitId = UUID.randomUUID().toString(),
                toolKey = toolKey,
                visitNumber = number,
                startedAtMillis = nowMillis,
            )
            activeByTool[toolKey] = visit
            publishLocked()
            return visit
        }
    }

    fun active(toolKey: String): DeviceStudioVisit? = synchronized(lock) {
        activeByTool[toolKey]
    }

    fun finish(
        toolKey: String,
        visitId: String,
        summary: Map<String, String> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis(),
    ): DeviceStudioVisit? = synchronized(lock) {
        val active = activeByTool[toolKey] ?: return null
        if (active.visitId != visitId) return null
        val completed = active.copy(
            endedAtMillis = nowMillis.coerceAtLeast(active.startedAtMillis),
            status = DeviceStudioVisitStatus.COMPLETED,
            summary = summary.toMap(),
        )
        activeByTool.remove(toolKey)
        val limit = retention.limitFor(toolKey)
        completedByTool[toolKey] = if (limit == 0) {
            emptyList()
        } else {
            (listOf(completed) + completedByTool[toolKey].orEmpty()).take(limit)
        }
        publishLocked()
        completed
    }

    fun completed(toolKey: String): List<DeviceStudioVisit> = synchronized(lock) {
        completedByTool[toolKey].orEmpty()
    }

    fun registerHistoryClearer(toolKey: String, clearDetails: () -> Unit) {
        synchronized(lock) { historyClearers[toolKey] = clearDetails }
    }

    fun clearHistory(toolKey: String? = null) {
        val clearers = synchronized(lock) {
            val selected = if (toolKey == null) {
                completedByTool.clear()
                historyClearers.values.toList()
            } else {
                completedByTool.remove(toolKey)
                listOfNotNull(historyClearers[toolKey])
            }
            publishLocked()
            selected
        }
        clearers.forEach { runCatching(it) }
    }

    /** Clears completed history while leaving every active visit and collector intact. */
    fun clearAll() = clearHistory()

    private fun publishLocked() {
        _visits.value = activeByTool.values.toList() +
            completedByTool.values.flatten().sortedByDescending { it.startedAtMillis }
    }
}
