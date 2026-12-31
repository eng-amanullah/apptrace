package com.apptrace.data.repository

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.repository.NetworkLogRepository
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
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe newest-first ring buffer implementation of [NetworkLogRepository].
 * Call [attachPersistence] to survive app crashes and restarts automatically.
 *
 * Metadata is persisted in `network_logs.json` (tiny, loads instantly alongside
 * `trace_events.json`) while large request/response bodies are stored separately
 * under `network_bodies/` and hydrated lazily via [loadBodies].
 */
class InMemoryNetworkLogRepository(
    override var maxLogs: Int = 500,
    private var storageFile: File? = null,
) : NetworkLogRepository {
    private val ioScope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private var loadJob: Job? = null
    private var persistJob: Job? = null
    private val mutationSeq = AtomicLong(0L)
    private val persistedSeq = AtomicLong(0L)
    @Volatile
    private var lastWriteMillis = 0L
    private val _logs = MutableStateFlow<List<NetworkLog>>(value = emptyList())
    override val logs: StateFlow<List<NetworkLog>> = _logs.asStateFlow()
    private val _isLoaded = MutableStateFlow(value = storageFile == null)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    /** Optional provider returning the oldest timestamp (epoch millis) to retain. */
    @Volatile
    var retentionCutoffProvider: (() -> Long)? = null

    init {
        storageFile?.let { file ->
            loadIndexFromDisk(file = file)
        }
    }

    fun attachPersistence(file: File) {
        loadJob?.cancel()
        persistJob?.cancel()
        persistJob = null
        storageFile = file
        _isLoaded.value = false
        loadIndexFromDisk(file = file)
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

    override fun add(log: NetworkLog) {
        val cutoff = retentionCutoffProvider?.invoke()
        var snapshot: List<NetworkLog> = emptyList()
        var expiredIds: List<String> = emptyList()
        _logs.update { current ->
            val combined = listOf(log) + current
            val retained = if (cutoff != null) {
                val (kept, removed) = combined.partition { it.requestTimeMillis >= cutoff }
                expiredIds = removed.map { it.id }
                kept
            } else {
                combined
            }
            snapshot = retained.take(n = maxLogs.coerceAtLeast(minimumValue = 1))
            snapshot
        }
        val seq = mutationSeq.incrementAndGet()
        val file = storageFile ?: return
        val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
        ioScope.launch {
            if (expiredIds.isNotEmpty()) {
                NetworkBodyStore.deleteBodies(dir = bodyDir, ids = expiredIds)
            }
            if (cutoff == null || log.requestTimeMillis >= cutoff) {
                NetworkBodyStore.writeBodies(dir = bodyDir, log = log)
            }
        }
        persistIndexAsync(snapshot = snapshot, seq = seq)
    }

    override fun removeByIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        var changed = false
        var snapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            val filtered = current.filterNot { it.id in ids }
            changed = filtered.size != current.size
            snapshot = filtered
            filtered
        }
        if (changed) {
            val seq = mutationSeq.incrementAndGet()
            storageFile?.let { file ->
                val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
                ioScope.launch {
                    NetworkBodyStore.deleteBodies(dir = bodyDir, ids = ids)
                }
            }
            persistIndexAsync(snapshot = snapshot, seq = seq)
        }
    }

    override fun clear() {
        loadJob?.cancel()
        loadJob = null
        _isLoaded.value = true
        _logs.value = emptyList()
        val seq = mutationSeq.incrementAndGet()
        storageFile?.let { file ->
            val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
            ioScope.launch {
                NetworkBodyStore.clearAll(dir = bodyDir)
            }
        }
        persistIndexAsync(snapshot = emptyList(), seq = seq)
    }

    override suspend fun loadBodies(log: NetworkLog): NetworkLog {
        val file = storageFile ?: return log
        if (log.requestBody != null && log.responseBody != null) return log
        val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
        return withContext(context = Dispatchers.IO) {
            val req = log.requestBody ?: NetworkBodyStore.readBody(dir = bodyDir, id = log.id, isRequest = true)
            val res = log.responseBody ?: NetworkBodyStore.readBody(dir = bodyDir, id = log.id, isRequest = false)
            if (req === log.requestBody && res === log.responseBody) {
                log
            } else {
                log.copy(requestBody = req, responseBody = res)
            }
        }
    }

    /** Merges [logs] from an external backup, hydrating body files and persisting immediately. */
    fun restoreFromBackup(logs: List<NetworkLog>) {
        if (logs.isEmpty()) return
        var mergedSnapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            mergedSnapshot = (current + logs)
                .distinctBy { it.id }
                .sortedByDescending { it.requestTimeMillis }
                .take(n = maxLogs.coerceAtLeast(minimumValue = 1))
            mergedSnapshot
        }
        val seq = mutationSeq.incrementAndGet()
        val file = storageFile ?: return
        val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
        logs.forEach { log ->
            NetworkBodyStore.writeBodies(dir = bodyDir, log = log)
        }
        writeMetadata(file = file, snapshot = mergedSnapshot, seq = seq)
    }

    /** Removes logs older than [cutoffMillis] from memory and disk cache. */
    fun pruneOlderThan(cutoffMillis: Long) {
        var removedIds: List<String> = emptyList()
        var snapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            val (kept, removed) = current.partition { it.requestTimeMillis >= cutoffMillis }
            removedIds = removed.map { it.id }
            snapshot = kept
            kept
        }
        if (removedIds.isNotEmpty()) {
            val seq = mutationSeq.incrementAndGet()
            storageFile?.let { file ->
                val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
                ioScope.launch {
                    NetworkBodyStore.deleteBodies(dir = bodyDir, ids = removedIds)
                }
            }
            persistIndexAsync(snapshot = snapshot, seq = seq)
        }
    }

    /**
     * Synchronously writes pending network log metadata to disk so captured API calls
     * survive uncaught crashes or immediate process teardown.
     */
    fun flushSync() {
        val file = storageFile ?: return
        val targetSeq = mutationSeq.get()
        if (targetSeq <= persistedSeq.get() && _isLoaded.value) return
        if (targetSeq == 0L && !_isLoaded.value) return

        persistJob?.cancel()
        persistJob = null

        val snapshot = if (_isLoaded.value) {
            _logs.value
        } else {
            mergeWithDisk(file = file, current = _logs.value)
        }
        writeMetadata(file = file, snapshot = snapshot, seq = targetSeq)
    }

    private fun loadIndexFromDisk(file: File) {
        val job = ioScope.launch {
            try {
                val saved = AppTraceJsonStore.readList(file = file, serializer = NetworkLog.serializer())
                val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
                val cutoff = retentionCutoffProvider?.invoke()
                val (validSaved, expiredSaved) = if (cutoff != null) {
                    saved.partition { it.requestTimeMillis >= cutoff }
                } else {
                    saved to emptyList()
                }
                if (expiredSaved.isNotEmpty()) {
                    NetworkBodyStore.deleteBodies(dir = bodyDir, ids = expiredSaved.map { it.id })
                }

                var migratedLegacyBodies = false
                val metadataOnly = validSaved.map { log ->
                    if (log.requestBody != null || log.responseBody != null) {
                        migratedLegacyBodies = true
                        NetworkBodyStore.writeBodies(dir = bodyDir, log = log)
                        NetworkBodyStore.stripBodies(log = log)
                    } else {
                        log
                    }
                }

                var expiredInMemoryIds: List<String> = emptyList()
                var mergedSnapshot: List<NetworkLog> = emptyList()
                _logs.update { current ->
                    val merged = (current + metadataOnly).distinctBy { it.id }
                    val kept = if (cutoff != null) {
                        val (valid, removed) = merged.partition { it.requestTimeMillis >= cutoff }
                        expiredInMemoryIds = removed.map { it.id }
                        valid
                    } else {
                        merged
                    }
                    mergedSnapshot = kept
                        .sortedByDescending { it.requestTimeMillis }
                        .take(n = maxLogs.coerceAtLeast(minimumValue = 1))
                    mergedSnapshot
                }

                if (expiredInMemoryIds.isNotEmpty()) {
                    NetworkBodyStore.deleteBodies(dir = bodyDir, ids = expiredInMemoryIds)
                }

                val hasPendingWrite = mutationSeq.get() > persistedSeq.get()
                if (
                    hasPendingWrite ||
                    migratedLegacyBodies ||
                    expiredSaved.isNotEmpty() ||
                    expiredInMemoryIds.isNotEmpty()
                ) {
                    writeMetadata(file = file, snapshot = mergedSnapshot, seq = mutationSeq.get())
                }
            } finally {
                _isLoaded.value = true
            }
        }
        loadJob = job
    }

    private fun mergeWithDisk(file: File, current: List<NetworkLog>): List<NetworkLog> {
        val saved = AppTraceJsonStore.readList(file = file, serializer = NetworkLog.serializer())
        val cutoff = retentionCutoffProvider?.invoke()
        val validSaved = if (cutoff != null) {
            saved.filter { it.requestTimeMillis >= cutoff }
        } else {
            saved
        }
        return (current + validSaved)
            .distinctBy { it.id }
            .sortedByDescending { it.requestTimeMillis }
            .take(n = maxLogs.coerceAtLeast(minimumValue = 1))
    }

    private fun persistIndexAsync(snapshot: List<NetworkLog>, seq: Long) {
        val file = storageFile ?: return
        // Avoid overwriting persisted history with a partial snapshot before initial disk load finishes.
        if (!_isLoaded.value) return
        val now = System.currentTimeMillis()
        if (now - lastWriteMillis > 2000L) {
            persistJob?.cancel()
            persistJob = ioScope.launch {
                if (storageFile != null) {
                    writeMetadata(file = file, snapshot = snapshot, seq = seq)
                }
            }
        } else {
            persistJob?.cancel()
            persistJob = ioScope.launch {
                delay(timeMillis = 250L)
                if (storageFile != null) {
                    writeMetadata(file = file, snapshot = snapshot, seq = seq)
                }
            }
        }
    }

    private fun writeMetadata(file: File, snapshot: List<NetworkLog>, seq: Long) {
        val metadataOnly = snapshot.map { NetworkBodyStore.stripBodies(log = it) }
        AppTraceJsonStore.writeList(file = file, serializer = NetworkLog.serializer(), items = metadataOnly)
        persistedSeq.updateAndGet { current -> maxOf(current, seq) }
        lastWriteMillis = System.currentTimeMillis()
    }
}
