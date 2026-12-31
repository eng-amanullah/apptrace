package com.apptrace.domain.repository

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.MultipartPartMetadata
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for API mock rules. */
interface MockRuleRepository {
    val rules: StateFlow<List<MockRule>>
    val isLoaded: StateFlow<Boolean> get() = MutableStateFlow(value = true)
    fun add(rule: MockRule)
    fun toggle(id: String)
    fun remove(id: String)
    fun findMatch(method: String, url: String): MockRule?
    fun findMatch(
        method: String,
        url: String,
        multipartParts: List<MultipartPartMetadata>,
    ): MockRule? = findMatch(method = method, url = url)
    fun clear()
}
