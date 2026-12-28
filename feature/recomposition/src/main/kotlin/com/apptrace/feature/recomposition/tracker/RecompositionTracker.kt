package com.apptrace.feature.recomposition.tracker

import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RecompositionStability(val label: String) {
    STABLE("STABLE"),
    WARM("WARM"),
    UNSTABLE("UNSTABLE"),
}

data class RecompositionEntry(
    val name: String,
    val tag: String,
    val count: Int,
    val firstTimestampMillis: Long,
    val lastTimestampMillis: Long,
    val avgIntervalMs: Long,
    val ratePerSecond: Float,
    val stability: RecompositionStability,
)

data class RecompositionVisitSnapshot(
    val visitId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val entries: List<RecompositionEntry>,
) {
    val totalCount: Int get() = entries.sumOf { it.count }
}

/** Visit-scoped in-memory recomposition counter and stability estimator. */
object RecompositionTracker {
    val FILTERS = listOf("ALL", "UNSTABLE", "WARM", "STABLE")
    private const val MAX_COMPOSABLE_NAMES_PER_VISIT = 1_000

    private data class MutableRecord(
        val name: String,
        val tag: String,
        var count: Int,
        val firstTs: Long,
        var lastTs: Long,
    )

    private val lock = Any()
    private val records = linkedMapOf<String, MutableRecord>()
    private val _entries = MutableStateFlow<List<RecompositionEntry>>(emptyList())
    val entries: StateFlow<List<RecompositionEntry>> = _entries.asStateFlow()
    private val _history = MutableStateFlow<List<RecompositionVisitSnapshot>>(emptyList())
    val history: StateFlow<List<RecompositionVisitSnapshot>> = _history.asStateFlow()
    private var activeVisitId: String? = null
    private var activeStartedAtMillis: Long = 0L

    fun startVisit(visitId: String, startedAtMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            if (activeVisitId == visitId) return
            if (activeVisitId != null) finishVisitLocked(activeVisitId!!, startedAtMillis)
            activeVisitId = visitId
            activeStartedAtMillis = startedAtMillis
            records.clear()
            _entries.value = emptyList()
        }
    }

    fun finishVisit(
        visitId: String,
        endedAtMillis: Long = System.currentTimeMillis(),
    ): RecompositionVisitSnapshot? = synchronized(lock) {
        finishVisitLocked(visitId, endedAtMillis)
    }

    fun record(
        name: String,
        tag: String = "",
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val now = timestampMillis
        synchronized(lock) {
            if (activeVisitId == null) return
            val existing = records[cleanName]
            if (existing == null) {
                if (records.size >= MAX_COMPOSABLE_NAMES_PER_VISIT) return
                records[cleanName] = MutableRecord(cleanName, tag.trim(), 1, now, now)
            } else {
                existing.count += 1
                existing.lastTs = now
            }
            emitSnapshotLocked()
        }
    }

    /** Clears live counts while preserving completed visit history. */
    fun clear() {
        synchronized(lock) {
            records.clear()
            _entries.value = emptyList()
        }
    }

    fun clearHistory() {
        synchronized(lock) {
            _history.value = emptyList()
        }
    }

    private fun finishVisitLocked(visitId: String, endedAtMillis: Long): RecompositionVisitSnapshot? {
        if (activeVisitId != visitId) return null
        val snapshot = RecompositionVisitSnapshot(
            visitId = visitId,
            startedAtMillis = activeStartedAtMillis,
            endedAtMillis = endedAtMillis.coerceAtLeast(activeStartedAtMillis),
            entries = _entries.value.toList(),
        )
        _history.value = (listOf(snapshot) + _history.value).take(DeviceStudioVisitManager.retention.limitFor("recomposition"))
        activeVisitId = null
        activeStartedAtMillis = 0L
        records.clear()
        _entries.value = emptyList()
        return snapshot
    }

    private fun emitSnapshotLocked() {
        _entries.value = records.values.map { r ->
            val elapsedMs = (r.lastTs - r.firstTs).coerceAtLeast(1L)
            val avgIntervalMs = if (r.count <= 1) 0L else elapsedMs / (r.count - 1)
            val ratePerSecond = if (r.count <= 1) 0f else (r.count - 1) * 1000f / elapsedMs.coerceAtLeast(250L)
            val stability = when {
                ratePerSecond >= 5f || (r.count >= 20 && avgIntervalMs in 1L..249L) ->
                    RecompositionStability.UNSTABLE
                ratePerSecond >= 1.5f || (r.count >= 8 && avgIntervalMs in 1L..699L) ->
                    RecompositionStability.WARM
                else -> RecompositionStability.STABLE
            }
            RecompositionEntry(
                name = r.name,
                tag = r.tag,
                count = r.count,
                firstTimestampMillis = r.firstTs,
                lastTimestampMillis = r.lastTs,
                avgIntervalMs = avgIntervalMs,
                ratePerSecond = ratePerSecond,
                stability = stability,
            )
        }.sortedWith(
            compareByDescending<RecompositionEntry> { it.stability == RecompositionStability.UNSTABLE }
                .thenByDescending { it.count },
        )
    }
}
