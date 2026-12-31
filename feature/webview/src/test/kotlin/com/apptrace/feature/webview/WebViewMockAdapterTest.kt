package com.apptrace.feature.webview

import com.apptrace.data.repository.InMemoryMockRuleRepository
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.webview.engine.WebViewMockAdapter
import com.apptrace.feature.webview.model.WebViewMockRuleMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests covering request matching and response stubbing in [WebViewMockAdapter].
 */
class WebViewMockAdapterTest {

    private lateinit var repository: InMemoryMockRuleRepository
    private lateinit var adapter: WebViewMockAdapter

    @Before
    fun setUp() {
        repository = InMemoryMockRuleRepository()
        adapter = WebViewMockAdapter(mockRuleRepository = repository)
    }

    @Test
    fun matchRequest_matchesEnabledRuleByPathAndMethod() {
        val rule = MockRule(
            id = "rule_1",
            method = "GET",
            pathPattern = "/api/user",
            statusCode = 200,
            delayMs = 0L,
            responseBody = "{\"name\":\"Alice\"}",
            enabled = true,
        )
        adapter.saveRule(rule = rule, meta = WebViewMockRuleMeta(ruleId = "rule_1", priority = 10))

        val match = adapter.matchRequest(
            sessionId = "s1",
            method = "GET",
            url = "https://example.com/api/user",
            headers = emptyMap(),
        )

        assertNotNull(match)
        assertEquals(200, match?.statusCode)
        assertEquals("{\"name\":\"Alice\"}", match?.resolvedBody)
        assertEquals(1, adapter.history.value.size)
    }

    @Test
    fun matchRequest_ignoresDisabledRule() {
        val rule = MockRule(
            id = "rule_2",
            method = "GET",
            pathPattern = "/api/user",
            statusCode = 200,
            enabled = false,
        )
        adapter.saveRule(rule = rule, meta = WebViewMockRuleMeta(ruleId = "rule_2"))

        val match = adapter.matchRequest(
            sessionId = "s1",
            method = "GET",
            url = "https://example.com/api/user",
            headers = emptyMap(),
        )

        assertNull(match)
    }

    @Test
    fun matchRequest_handlesSimulatedOffline() {
        val rule = MockRule(
            id = "rule_offline",
            method = "POST",
            pathPattern = "/api/checkout",
            statusCode = 500,
            enabled = true,
        )
        adapter.saveRule(
            rule = rule,
            meta = WebViewMockRuleMeta(ruleId = "rule_offline", simulateOffline = true),
        )

        val match = adapter.matchRequest(
            sessionId = "s1",
            method = "POST",
            url = "https://example.com/api/checkout",
            headers = emptyMap(),
        )

        assertNotNull(match)
        assertEquals(503, match?.statusCode)
        assertTrue(match?.outcome?.contains("SIMULATED_OFFLINE") == true)
    }

    @Test
    fun createRuleFromUrl_parsesPathCorrectly() {
        val rule = adapter.createRuleFromUrl(url = "https://api.site.com/v1/products?cat=shoes", method = "POST")
        assertEquals("POST", rule.method)
        assertEquals("/v1/products", rule.pathPattern)
        assertEquals(200, rule.statusCode)
        assertTrue(rule.enabled)
    }
}
