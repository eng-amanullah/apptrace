package com.apptrace.profiler

import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProfilerLiveMetrics(
    val fps: Int = 0,
    val slowFrames: Int = 0,
    val totalFrames: Long = 0,
    val jankyFrames: Long = 0,
    val jvmUsedMb: Long = 0,
    val jvmMaxMb: Long = 0,
    val nativeHeapMb: Long = 0,
    val threadCount: Int = 0,
)

data class ProfilerVisitSnapshot(
    val visitId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val averageCpuPercent: Double? = null,
    val peakCpuPercent: Double? = null,
    val averageMemoryMb: Long?,
    val peakMemoryMb: Long?,
    val totalFrames: Long,
    val jankyFrames: Long,
) {
    val durationMillis: Long get() = (endedAtMillis - startedAtMillis).coerceAtLeast(0L)
    val jankPercent: Double?
        get() = if (totalFrames == 0L) null else jankyFrames * 100.0 / totalFrames
}

object ProfilerCollector {
    private val lock = Any()
    private val _live = MutableStateFlow(ProfilerLiveMetrics())
    val live: StateFlow<ProfilerLiveMetrics> = _live.asStateFlow()
    private val _history = MutableStateFlow<List<ProfilerVisitSnapshot>>(emptyList())
    val history: StateFlow<List<ProfilerVisitSnapshot>> = _history.asStateFlow()
    private var activeVisitId: String? = null
    private var startedAtMillis = 0L
    private var memoryTotal = 0L
    private var memorySamples = 0L
    private var peakMemoryMb = 0L
    private var totalFrames = 0L
    private var jankyFrames = 0L
    private var slowFrames = 0

    fun startVisit(visitId: String, nowMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            if (activeVisitId == visitId) return
            activeVisitId = visitId
            startedAtMillis = nowMillis
            memoryTotal = 0L
            memorySamples = 0L
            peakMemoryMb = 0L
            totalFrames = 0L
            jankyFrames = 0L
            slowFrames = 0
            _live.value = ProfilerLiveMetrics()
        }
    }

    fun onFrame(frameDurationMillis: Long) {
        synchronized(lock) {
            if (activeVisitId == null) return
            totalFrames += 1
            if (frameDurationMillis > 20L) {
                slowFrames += 1
                jankyFrames += 1
            }
        }
    }

    fun updateFps(fps: Int) {
        synchronized(lock) {
            if (activeVisitId != null) {
                _live.value = _live.value.copy(
                    fps = fps.coerceAtLeast(0),
                    slowFrames = slowFrames,
                    totalFrames = totalFrames,
                    jankyFrames = jankyFrames,
                )
            }
        }
    }

    fun sampleMemory(jvmUsedMb: Long, jvmMaxMb: Long, nativeHeapMb: Long, threadCount: Int) {
        synchronized(lock) {
            if (activeVisitId == null) return
            val used = (jvmUsedMb + nativeHeapMb).coerceAtLeast(0L)
            memoryTotal += used
            memorySamples += 1
            peakMemoryMb = maxOf(peakMemoryMb, used)
            _live.value = _live.value.copy(
                jvmUsedMb = jvmUsedMb,
                jvmMaxMb = jvmMaxMb,
                nativeHeapMb = nativeHeapMb,
                threadCount = threadCount,
            )
        }
    }

    fun resetJankCounter() {
        synchronized(lock) {
            slowFrames = 0
            jankyFrames = 0
            _live.value = _live.value.copy(slowFrames = 0, jankyFrames = 0)
        }
    }

    fun finishVisit(visitId: String, nowMillis: Long = System.currentTimeMillis()): ProfilerVisitSnapshot? =
        synchronized(lock) {
            if (activeVisitId != visitId) return null
            val snapshot = ProfilerVisitSnapshot(
                visitId = visitId,
                startedAtMillis = startedAtMillis,
                endedAtMillis = nowMillis.coerceAtLeast(startedAtMillis),
                averageMemoryMb = if (memorySamples == 0L) null else memoryTotal / memorySamples,
                peakMemoryMb = if (memorySamples == 0L) null else peakMemoryMb,
                totalFrames = totalFrames,
                jankyFrames = jankyFrames,
            )
            _history.value = (listOf(snapshot) + _history.value).take(DeviceStudioVisitManager.retention.limitFor("profiler"))
            activeVisitId = null
            startedAtMillis = 0L
            _live.value = ProfilerLiveMetrics()
            snapshot
        }

    fun clearHistory() {
        _history.value = emptyList()
    }
}
