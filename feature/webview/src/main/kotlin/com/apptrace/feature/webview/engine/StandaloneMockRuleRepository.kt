package com.apptrace.feature.webview.engine

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.repository.MockRuleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Lightweight fallback [MockRuleRepository] used only when `:feature:webview` runs
 * standalone without an initialized AppTrace container (or in unit tests).
 */
class StandaloneMockRuleRepository : MockRuleRepository {
    private val _rules = MutableStateFlow<List<MockRule>>(value = emptyList())
    override val rules: StateFlow<List<MockRule>> = _rules.asStateFlow()

    override fun add(rule: MockRule) {
        _rules.update { current ->
            listOf(rule) + current.filterNot { it.id == rule.id }
        }
    }

    override fun toggle(id: String) {
        _rules.update { current ->
            current.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        }
    }

    override fun remove(id: String) {
        _rules.update { current -> current.filterNot { it.id == id } }
    }

    override fun findMatch(method: String, url: String): MockRule? =
        _rules.value.firstOrNull { it.matches(requestMethod = method, requestUrl = url) }

    override fun clear() {
        _rules.value = emptyList()
    }
}
