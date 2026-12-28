package com.apptrace.leaks.utils

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class LeakReport(
    val id: Long,
    val className: String,
    val reason: String,
    val retainedMillis: Long,
    val detectedAtMillis: Long,
    val heapUsedMb: Long,
    val visitId: String? = null,
)

data class LeakVisitSnapshot(
    val visitId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val reports: List<LeakReport>,
)

private class WatchedObject(
    val ref: WeakReference<Any>,
    val className: String,
    val reason: String,
    val watchedAtMillis: Long,
    val visitId: String?,
)

/** Lightweight process-scoped leak detector with visit-attributed reports. */
object LeakWatcher {
    private const val CHECK_DELAY_MS = 6_000L
    private const val MAX_REPORTS = 100
    private const val MAX_PENDING_WATCHES = 500
    private val installed = AtomicBoolean(false)
    private val checkRunning = AtomicBoolean(false)
    private val scope = CoroutineScope(context = SupervisorJob() + Dispatchers.Default)
    private val nextId = AtomicLong(1L)
    private val watched = mutableListOf<WatchedObject>()
    @Volatile
    private var activeVisitId: String? = null
    private var activeStartedAtMillis: Long = 0L

    private val _leaks = MutableStateFlow<List<LeakReport>>(emptyList())
    val leaks: StateFlow<List<LeakReport>> = _leaks.asStateFlow()
    private val _history = MutableStateFlow<List<LeakVisitSnapshot>>(emptyList())
    val history: StateFlow<List<LeakVisitSnapshot>> = _history.asStateFlow()
    private val _watchingCount = MutableStateFlow(value = 0)
    val watchingCount: StateFlow<Int> = _watchingCount.asStateFlow()

    fun install(application: Application) {
        if (!installed.compareAndSet(false, true)) return
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) {
                    watch(target = activity, reason = "Activity destroyed")
                }
            },
        )
    }

    @Synchronized
    fun startVisit(visitId: String, startedAtMillis: Long = System.currentTimeMillis()) {
        if (activeVisitId == visitId) return
        activeVisitId = visitId
        activeStartedAtMillis = startedAtMillis
        _leaks.value = emptyList()
    }

    @Synchronized
    fun finishVisit(visitId: String, endedAtMillis: Long = System.currentTimeMillis()): LeakVisitSnapshot? {
        if (activeVisitId != visitId) return null
        val snapshot = LeakVisitSnapshot(
            visitId = visitId,
            startedAtMillis = activeStartedAtMillis,
            endedAtMillis = endedAtMillis.coerceAtLeast(activeStartedAtMillis),
            reports = _leaks.value.toList(),
        )
        _history.value = (listOf(snapshot) + _history.value).take(DeviceStudioVisitManager.retention.limitFor("leaks"))
        activeVisitId = null
        activeStartedAtMillis = 0L
        _leaks.value = emptyList()
        return snapshot
    }

    /** Watches weakly; pending watches remain alive across viewer closes for late attribution. */
    fun watch(target: Any, reason: String = "Object destroyed") {
        synchronized(watched) {
            watched.add(
                WatchedObject(
                    ref = WeakReference(target),
                    className = target.javaClass.name,
                    reason = reason,
                    watchedAtMillis = System.currentTimeMillis(),
                    visitId = activeVisitId,
                ),
            )
            while (watched.size > MAX_PENDING_WATCHES) watched.removeAt(0)
            _watchingCount.value = watched.size
        }
        scope.launch {
            delay(timeMillis = CHECK_DELAY_MS)
            checkNow()
        }
    }

    /** Hints GC and checks all watched references for retained objects. */
    fun checkNow() {
        if (!checkRunning.compareAndSet(false, true)) return
        scope.launch {
            try {
                System.gc()
                delay(timeMillis = 250L)
                val now = System.currentTimeMillis()
                val runtime = Runtime.getRuntime()
                val usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
                val detected = mutableListOf<LeakReport>()
                synchronized(watched) {
                    val iterator = watched.iterator()
                    while (iterator.hasNext()) {
                        val item = iterator.next()
                        if (item.ref.get() == null) {
                            iterator.remove()
                        } else if (now - item.watchedAtMillis >= CHECK_DELAY_MS) {
                            detected.add(
                                LeakReport(
                                    id = nextId.getAndIncrement(),
                                    className = item.className,
                                    reason = item.reason,
                                    retainedMillis = now - item.watchedAtMillis,
                                    detectedAtMillis = now,
                                    heapUsedMb = usedMb,
                                    visitId = item.visitId,
                                ),
                            )
                            iterator.remove()
                        }
                    }
                    _watchingCount.value = watched.size
                }
                detected.forEach(::appendReport)
            } finally {
                checkRunning.set(false)
            }
        }
    }

    internal fun appendReport(report: LeakReport) {
        synchronized(this) {
            if (report.visitId != null && report.visitId == activeVisitId) {
                _leaks.value = (listOf(report) + _leaks.value).take(MAX_REPORTS)
                return
            }
            val index = _history.value.indexOfFirst { it.visitId == report.visitId }
            if (index >= 0) {
                _history.value = _history.value.toMutableList().also { visits ->
                    val visit = visits[index]
                    visits[index] = visit.copy(reports = (listOf(report) + visit.reports).take(MAX_REPORTS))
                }
            }
        }
    }

    /** Clears visible reports, leaving pending watches and completed snapshots intact. */
    fun clear() {
        _leaks.value = emptyList()
    }

    fun clearHistory() {
        _history.value = emptyList()
    }
}
