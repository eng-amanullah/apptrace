package com.apptrace.data.repository

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.repository.TraceEventRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe newest-first ring buffer implementation of [TraceEventRepository].
 * Call [attachPersistence] to flush crashes, ANRs, and events to disk so they
 * survive app crashes and restarts. Non-crash disk I/O runs on [Dispatchers.IO].
 */
class InMemoryTraceEventRepository(
    override var maxEvents: Int = 500,
    private var storageFile: File? = null,
) : TraceEventRepository {
    private val ioScope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private var loadJob: Job? = null
    private var persistJob: Job? = null
    private val mutationSeq = AtomicLong(0L)
    private val persistedSeq = AtomicLong(0L)
    @Volatile
    private var lastWriteMillis = 0L
    private val _events = MutableStateFlow<List<TraceEvent>>(value = emptyList())
    override val events: StateFlow<List<TraceEvent>> = _events.asStateFlow()
    private val _isLoaded = MutableStateFlow(value = storageFile == null)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    /** Optional provider returning the oldest timestamp (epoch millis) to retain. */
    @Volatile
    var retentionCutoffProvider: (() -> Long)? = null

    init {
        storageFile?.let { file ->
            loadFromDisk(file = file)
        }
    }

    fun attachPersistence(file: File) {
        loadJob?.cancel()
        persistJob?.cancel()
        persistJob = null
        storageFile = file
        _isLoaded.value = false
        loadFromDisk(file = file)
    }

    private fun loadFromDisk(file: File) {
        val job = ioScope.launch {
            try {
                val saved = AppTraceJsonStore.readList(file = file, serializer = TraceEvent.serializer())
                val cutoff = retentionCutoffProvider?.invoke()
                val (validSaved, expiredSaved) = if (cutoff != null) {
                    saved.partition { it.timestampMillis >= cutoff }
                } else {
                    saved to emptyList()
                }
                var prunedInMemory = false
                var mergedSnapshot: List<TraceEvent> = emptyList()
                _events.update { current ->
                    val merged = (current + validSaved).distinctBy { it.id }
                    val kept = if (cutoff != null) {
                        val filtered = merged.filter { it.timestampMillis >= cutoff }
                        prunedInMemory = filtered.size != merged.size
                        filtered
                    } else {
                        merged
                    }
                    mergedSnapshot = kept
                        .sortedByDescending { it.timestampMillis }
                        .take(n = maxEvents.coerceAtLeast(minimumValue = 1))
                    mergedSnapshot
                }
                val hasPendingWrite = mutationSeq.get() > persistedSeq.get()
                if (hasPendingWrite || expiredSaved.isNotEmpty() || prunedInMemory) {
                    writeEvents(file = file, snapshot = mergedSnapshot, seq = mutationSeq.get())
                }
            } finally {
                _isLoaded.value = true
            }
        }
        loadJob = job
    }

    fun detachPersistence() {
        flushSync()
        loadJob?.cancel()
        loadJob = null
        storageFile = null
        persistJob?.cancel()
        persistJob = null
        _isLoaded.value = true
    }

    override fun add(event: TraceEvent) {
        val cutoff = retentionCutoffProvider?.invoke()
        var snapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            val combined = listOf(event) + current
            val retained = if (cutoff != null) {
                combined.filter { it.timestampMillis >= cutoff }
            } else {
                combined
            }
            snapshot = retained.take(n = maxEvents.coerceAtLeast(minimumValue = 1))
            snapshot
        }
        val seq = mutationSeq.incrementAndGet()
        val file = storageFile ?: return
        if (event.type == TraceEventType.CRASH) {
            // Merge with disk if initial load has not completed yet so prior history is preserved.
            val toWrite = if (_isLoaded.value) {
                snapshot
            } else {
                mergeWithDisk(file = file, current = snapshot)
            }
            persistJob?.cancel()
            persistJob = null
            writeEvents(file = file, snapshot = toWrite, seq = seq)
        } else {
            persistAsync(snapshot = snapshot, seq = seq)
        }
    }

    override fun removeByIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        var changed = false
        var snapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            val filtered = current.filterNot { it.id in ids }
            changed = filtered.size != current.size
            snapshot = filtered
            filtered
        }
        if (changed) {
            persistAsync(snapshot = snapshot, seq = mutationSeq.incrementAndGet())
        }
    }

    override fun clear() {
        loadJob?.cancel()
        loadJob = null
        _isLoaded.value = true
        _events.value = emptyList()
        persistAsync(snapshot = emptyList(), seq = mutationSeq.incrementAndGet())
    }

    /** Merges [events] from an external backup and persists them immediately. */
    fun restoreFromBackup(events: List<TraceEvent>) {
        if (events.isEmpty()) return
        var mergedSnapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            mergedSnapshot = (current + events)
                .distinctBy { it.id }
                .sortedByDescending { it.timestampMillis }
                .take(n = maxEvents.coerceAtLeast(minimumValue = 1))
            mergedSnapshot
        }
        val seq = mutationSeq.incrementAndGet()
        val file = storageFile ?: return
        writeEvents(file = file, snapshot = mergedSnapshot, seq = seq)
    }

    /** Removes events older than [cutoffMillis] from memory and disk cache. */
    fun pruneOlderThan(cutoffMillis: Long) {
        var changed = false
        var snapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            val filtered = current.filter { it.timestampMillis >= cutoffMillis }
            changed = filtered.size != current.size
            snapshot = filtered
            filtered
        }
        if (changed) {
            persistAsync(snapshot = snapshot, seq = mutationSeq.incrementAndGet())
        }
    }

    /**
     * Synchronously writes pending trace events to disk so crashes and recent events
     * survive uncaught exceptions or immediate process teardown.
     */
    fun flushSync() {
        val file = storageFile ?: return
        val targetSeq = mutationSeq.get()
        if (targetSeq <= persistedSeq.get() && _isLoaded.value) return
        if (targetSeq == 0L && !_isLoaded.value) return

        persistJob?.cancel()
        persistJob = null

        val snapshot = if (_isLoaded.value) {
            _events.value
        } else {
            mergeWithDisk(file = file, current = _events.value)
        }
        writeEvents(file = file, snapshot = snapshot, seq = targetSeq)
    }

    private fun mergeWithDisk(file: File, current: List<TraceEvent>): List<TraceEvent> {
        val saved = AppTraceJsonStore.readList(file = file, serializer = TraceEvent.serializer())
        val cutoff = retentionCutoffProvider?.invoke()
        val validSaved = if (cutoff != null) {
            saved.filter { it.timestampMillis >= cutoff }
        } else {
            saved
        }
        return (current + validSaved)
            .distinctBy { it.id }
            .sortedByDescending { it.timestampMillis }
            .take(n = maxEvents.coerceAtLeast(minimumValue = 1))
    }

    private fun persistAsync(snapshot: List<TraceEvent>, seq: Long) {
        val file = storageFile ?: return
        // Avoid overwriting persisted history with a partial snapshot before initial disk load finishes.
        if (!_isLoaded.value) return
        val now = System.currentTimeMillis()
        if (now - lastWriteMillis > 2000L) {
            persistJob?.cancel()
            persistJob = ioScope.launch {
                if (storageFile != null) {
                    writeEvents(file = file, snapshot = snapshot, seq = seq)
                }
            }
        } else {
            persistJob?.cancel()
            persistJob = ioScope.launch {
                delay(timeMillis = 200L)
                if (storageFile != null) {
                    writeEvents(file = file, snapshot = snapshot, seq = seq)
                }
            }
        }
    }

    private fun writeEvents(file: File, snapshot: List<TraceEvent>, seq: Long) {
        AppTraceJsonStore.writeList(file = file, serializer = TraceEvent.serializer(), items = snapshot)
        persistedSeq.updateAndGet { current -> maxOf(current, seq) }
        lastWriteMillis = System.currentTimeMillis()
    }
}
