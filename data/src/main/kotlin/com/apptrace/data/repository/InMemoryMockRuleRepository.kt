package com.apptrace.data.repository

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.MultipartPartMetadata
import com.apptrace.domain.model.deduplicateMockRules
import com.apptrace.domain.model.hasSameContentAs
import com.apptrace.domain.repository.MockRuleRepository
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

/**
 * Thread-safe implementation of [MockRuleRepository].
 * Call [attachPersistence] to cache mock rules across crashes and restarts until
 * explicitly disabled or deleted. Disk I/O runs asynchronously on [Dispatchers.IO].
 */
class InMemoryMockRuleRepository(
    private var storageFile: File? = null,
) : MockRuleRepository {
    private val ioScope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private var persistJob: Job? = null
    private val _rules = MutableStateFlow<List<MockRule>>(value = emptyList())
    override val rules: StateFlow<List<MockRule>> = _rules.asStateFlow()
    private val _isLoaded = MutableStateFlow(value = storageFile == null)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        storageFile?.let { file ->
            ioScope.launch {
                try {
                    val saved = AppTraceJsonStore.readList(file = file, serializer = MockRule.serializer())
                    if (saved.isNotEmpty()) {
                        _rules.update { current ->
                            deduplicateMockRules(rules = current + saved)
                        }
                    }
                } finally {
                    _isLoaded.value = true
                }
            }
        }
    }

    fun attachPersistence(file: File) {
        storageFile = file
        _isLoaded.value = false
        ioScope.launch {
            try {
                val saved = AppTraceJsonStore.readList(file = file, serializer = MockRule.serializer())
                if (saved.isNotEmpty()) {
                    _rules.update { current ->
                        deduplicateMockRules(rules = current + saved)
                    }
                }
            } finally {
                _isLoaded.value = true
            }
        }
    }

    fun detachPersistence() {
        storageFile = null
        persistJob?.cancel()
        persistJob = null
        _isLoaded.value = true
    }

    override fun add(rule: MockRule) {
        var snapshot: List<MockRule> = emptyList()
        _rules.update { current ->
            val sameById = current.firstOrNull { it.id == rule.id }
            val resolvedRule = if (sameById == null) {
                val sameByContent = current.firstOrNull { it.hasSameContentAs(other = rule) }
                if (sameByContent != null) {
                    rule.copy(id = sameByContent.id)
                } else {
                    rule
                }
            } else {
                rule
            }
            val withoutDuplicates = current.filterNot {
                it.id == resolvedRule.id || it.hasSameContentAs(other = resolvedRule)
            }
            snapshot = listOf(resolvedRule) + withoutDuplicates
            snapshot
        }
        persist(snapshot)
    }

    override fun toggle(id: String) {
        var snapshot: List<MockRule> = emptyList()
        _rules.update { current ->
            snapshot = current.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            snapshot
        }
        persist(snapshot)
    }

    override fun remove(id: String) {
        var snapshot: List<MockRule> = emptyList()
        _rules.update { current ->
            snapshot = current.filterNot { it.id == id }
            snapshot
        }
        persist(snapshot)
    }

    override fun findMatch(method: String, url: String): MockRule? =
        findMatch(method = method, url = url, multipartParts = emptyList())

    override fun findMatch(
        method: String,
        url: String,
        multipartParts: List<MultipartPartMetadata>,
    ): MockRule? =
        _rules.value
            .filter { it.matches(requestMethod = method, requestUrl = url, multipartParts = multipartParts) }
            .maxByOrNull { it.multipartSpecificity }

    /** Merges [rules] from an external backup and persists them immediately. */
    fun restoreFromBackup(rules: List<MockRule>) {
        if (rules.isEmpty()) return
        var mergedSnapshot: List<MockRule> = emptyList()
        _rules.update { current ->
            mergedSnapshot = deduplicateMockRules(rules = current + rules)
            mergedSnapshot
        }
        val file = storageFile ?: return
        persistJob?.cancel()
        persistJob = null
        AppTraceJsonStore.writeList(file = file, serializer = MockRule.serializer(), items = mergedSnapshot)
    }

    override fun clear() {
        _rules.value = emptyList()
        persist(snapshot = emptyList())
    }

    private fun persist(snapshot: List<MockRule>) {
        val file = storageFile ?: return
        persistJob?.cancel()
        persistJob = ioScope.launch {
            delay(timeMillis = 200L)
            AppTraceJsonStore.writeList(file = file, serializer = MockRule.serializer(), items = snapshot)
        }
    }
}
