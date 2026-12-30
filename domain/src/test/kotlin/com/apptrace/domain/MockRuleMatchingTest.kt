package com.apptrace.domain

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.deduplicateMockRules
import com.apptrace.domain.model.findMatchingMockRules
import com.apptrace.domain.model.hasSameContentAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MockRuleMatchingTest {

    @Test
    fun hasSameContentAsMatchesNormalizedSmallRulesIgnoringIdAndEnabled() {
        val saved = MockRule(
            id = "m1",
            method = "POST",
            pathPattern = "/api/v1/users/",
            statusCode = 200,
            delayMs = 0L,
            responseBody = """{"a":1,"b":2}""",
            responseHeaders = mapOf(
                "Content-Type" to "application/json",
                "X-Custom" to " value ",
            ),
            enabled = true,
        )
        val duplicate = MockRule(
            id = "m2",
            method = " post ",
            pathPattern = " /api/v1/USERS ",
            statusCode = 200,
            delayMs = -5L,
            responseBody = "{\r\n    \"b\": 2,\r\n    \"a\": 1\r\n}",
            responseHeaders = mapOf(
                "x-custom" to "value",
                "content-type" to "application/json",
                "   " to "ignored",
            ),
            enabled = false,
        )

        assertTrue(saved.hasSameContentAs(other = duplicate))
    }

    @Test
    fun hasSameContentAsDistinguishesStatusDelayHeadersMethodPathAndBody() {
        val base = MockRule(
            id = "m1",
            method = "GET",
            pathPattern = "/items",
            statusCode = 200,
            delayMs = 0L,
            responseBody = """{"ok":true}""",
            responseHeaders = mapOf("content-type" to "application/json"),
        )

        assertFalse(base.hasSameContentAs(base.copy(statusCode = 500)))
        assertFalse(base.hasSameContentAs(base.copy(delayMs = 250L)))
        assertFalse(base.hasSameContentAs(base.copy(method = "POST")))
        assertFalse(base.hasSameContentAs(base.copy(pathPattern = "/orders")))
        assertFalse(base.hasSameContentAs(base.copy(responseBody = """{"ok":false}""")))
        assertFalse(base.hasSameContentAs(base.copy(responseBody = "")))
        assertFalse(
            base.hasSameContentAs(
                base.copy(responseHeaders = mapOf("content-type" to "text/plain")),
            ),
        )
    }

    @Test
    fun hasSameContentAsHandlesLargeBodiesWithoutJsonParsing() {
        val largeJson = buildString(capacity = 120_000) {
            append('[')
            repeat(times = 2_500) { index ->
                if (index > 0) append(',')
                append("{\"id\":$index,\"name\":\"Product item number $index\"}")
            }
            append(']')
        }
        val first = MockRule(
            id = "big-1",
            method = "GET",
            pathPattern = "/catalog",
            statusCode = 200,
            responseBody = largeJson,
        )
        val sameWithCrlf = first.copy(
            id = "big-2",
            responseBody = "  $largeJson\r\n",
            enabled = false,
        )
        val modified = first.copy(
            id = "big-3",
            responseBody = largeJson.replaceFirst("Product item number 0", "Changed item"),
        )

        assertTrue(first.hasSameContentAs(other = sameWithCrlf))
        assertFalse(first.hasSameContentAs(other = modified))
    }

    @Test
    fun findMatchingMockRulesRespectsExcludeIdAndIgnoresBlankTargets() {
        val ruleA = MockRule(id = "a", method = "GET", pathPattern = "/users", statusCode = 200, responseBody = "{}")
        val ruleADup = ruleA.copy(id = "a-dup", pathPattern = "/users/", enabled = false)
        val ruleB = MockRule(id = "b", method = "GET", pathPattern = "/users", statusCode = 404, responseBody = "{}")
        val rules = listOf(ruleA, ruleADup, ruleB)

        assertEquals(
            listOf("a", "a-dup"),
            findMatchingMockRules(rules = rules, candidate = ruleA.copy(id = "new")).map { it.id },
        )
        assertEquals(
            listOf("a-dup"),
            findMatchingMockRules(rules = rules, candidate = ruleA, excludeId = "a").map { it.id },
        )
        assertTrue(
            findMatchingMockRules(rules = rules, candidate = ruleA.copy(pathPattern = "   ")).isEmpty(),
        )
        assertTrue(
            findMatchingMockRules(rules = rules, candidate = ruleA.copy(method = " ")).isEmpty(),
        )
    }

    @Test
    fun deduplicateMockRulesKeepsFirstEntryPerIdAndContent() {
        val first = MockRule(id = "r1", method = "GET", pathPattern = "/users", statusCode = 200, responseBody = "{}")
        val dupContent = first.copy(id = "r2", pathPattern = "/users/", enabled = false)
        val dupId = first.copy(id = "r1", statusCode = 500)
        val distinct = MockRule(id = "r3", method = "GET", pathPattern = "/users", statusCode = 401, responseBody = "{}")

        val deduped = deduplicateMockRules(rules = listOf(first, dupContent, dupId, distinct))

        assertEquals(listOf("r1", "r3"), deduped.map { it.id })
        assertEquals(200, deduped.first().statusCode)
    }
}
