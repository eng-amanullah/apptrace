package com.apptrace.logcat.utils

import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicLong

data class LogcatVisitSnapshot(
    val visitId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val entries: List<LogcatEntry>,
)

/** Process-scoped Logcat reader with a bounded, per-visit in-memory segment. */
object LogcatBuffer {
    private val scope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private val nextId = AtomicLong(1L)
    private val lock = Any()
    private val _entries = MutableStateFlow<List<LogcatEntry>>(emptyList())
    val entries: StateFlow<List<LogcatEntry>> = _entries.asStateFlow()
    private val _history = MutableStateFlow<List<LogcatVisitSnapshot>>(emptyList())
    val history: StateFlow<List<LogcatVisitSnapshot>> = _history.asStateFlow()

    private var activePid: Int? = null
    private var readerJob: Job? = null
    private var process: Process? = null
    private var activeVisitId: String? = null
    private var visitStartedAtMillis: Long = 0L
    private val seenIdentity = linkedSetOf<String>()

    fun startVisit(visitId: String, startedAtMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            if (activeVisitId == visitId) return
            activeVisitId?.let { currentId -> finishVisitLocked(currentId, startedAtMillis) }
            activeVisitId = visitId
            visitStartedAtMillis = startedAtMillis
            _entries.value = emptyList()
        }
    }

    fun finishVisit(
        visitId: String,
        endedAtMillis: Long = System.currentTimeMillis(),
    ): LogcatVisitSnapshot? = synchronized(lock) {
        finishVisitLocked(visitId, endedAtMillis)
    }

    private fun finishVisitLocked(visitId: String, endedAtMillis: Long): LogcatVisitSnapshot? {
        if (activeVisitId != visitId) return null
        stop()
        val snapshot = LogcatVisitSnapshot(
            visitId = visitId,
            startedAtMillis = visitStartedAtMillis,
            endedAtMillis = endedAtMillis.coerceAtLeast(visitStartedAtMillis),
            entries = _entries.value.toList(),
        )
        _history.value = (listOf(snapshot) + _history.value).take(DeviceStudioVisitManager.retention.limitFor("logcat"))
        activeVisitId = null
        visitStartedAtMillis = 0L
        _entries.value = emptyList()
        return snapshot
    }

    fun start(pid: Int) {
        synchronized(lock) {
            if (activeVisitId == null) return
            if (readerJob?.isActive == true && activePid == pid) return
            stop()
            val expectedVisitId = activeVisitId
            activePid = pid
            readerJob = scope.launch {
                var proc: Process? = null
                try {
                    proc = ProcessBuilder(
                        "logcat", "-v", "threadtime", "-T", "500", "--pid=$pid",
                    ).redirectErrorStream(true).start()
                    val shouldAttach = synchronized(lock) {
                        if (!isActive || activeVisitId != expectedVisitId || activePid != pid) {
                            false
                        } else {
                            process = proc
                            true
                        }
                    }
                    if (!shouldAttach) return@launch
                    BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            val parsed = LogcatParser.parseLine(
                                id = nextId.getAndIncrement(),
                                line = line,
                                targetPid = pid,
                            ) ?: continue
                            if (LogcatParser.isSystemNoise(parsed)) continue
                            appendParsed(parsed)
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // Logcat process unavailable; keep inspector stable.
                } finally {
                    runCatching { proc?.destroy() }
                    synchronized(lock) {
                        if (process === proc) {
                            process = null
                        }
                    }
                }
            }
        }
    }

    internal fun isRunningFor(pid: Int): Boolean = synchronized(lock) {
        readerJob?.isActive == true && activePid == pid
    }

    internal fun appendParsed(entry: LogcatEntry): Boolean = synchronized(lock) {
        if (activeVisitId == null) return false
        val identity = listOf(
            entry.timestamp,
            entry.pid?.toString().orEmpty(),
            entry.tid?.toString().orEmpty(),
            entry.level,
            entry.tag,
            entry.message,
        ).joinToString(separator = "\u0000")
        if (!seenIdentity.add(identity)) return false
        while (seenIdentity.size > 5_000) {
            val oldest = seenIdentity.firstOrNull() ?: break
            seenIdentity.remove(oldest)
        }
        val current = _entries.value
        _entries.value = (listOf(entry.copy(visitId = activeVisitId)) + current).take(LogcatParser.MAX_LINES)
        true
    }

    /** Clears only the active segment; completed visit snapshots remain available. */
    fun clear() {
        _entries.value = emptyList()
    }

    /** Removes only the entries matching [ids] from the active segment. */
    fun removeEntries(ids: Set<Long>) {
        if (ids.isEmpty()) return
        synchronized(lock) {
            _entries.value = _entries.value.filterNot { it.id in ids }
        }
    }

    fun clearHistory() {
        synchronized(lock) {
            _history.value = emptyList()
            seenIdentity.clear()
        }
    }

    fun stopAndClear() {
        synchronized(lock) {
            stop()
            activeVisitId = null
            visitStartedAtMillis = 0L
            clear()
        }
    }

    private fun stop() {
        readerJob?.cancel()
        readerJob = null
        activePid = null
        runCatching { process?.destroy() }
        process = null
    }
}
