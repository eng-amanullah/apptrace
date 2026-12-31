package com.apptrace.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.util.Locale

private const val MAX_JSON_NORMALIZE_CHARS = 50_000

/**
 * Returns `true` when [other] defines the exact same mock rule configuration
 * (ignoring [MockRule.id] and [MockRule.enabled]), matching saved cURL dedup semantics.
 *
 * Cheap metadata checks run before inspecting potentially large response bodies.
 */
fun MockRule.hasSameContentAs(other: MockRule): Boolean {
    if (statusCode != other.statusCode) return false
    if (delayMs.coerceAtLeast(minimumValue = 0L) != other.delayMs.coerceAtLeast(minimumValue = 0L)) {
        return false
    }
    if (responseBodyBase64 != other.responseBodyBase64) return false
    if (!hasSameMultipartCriteriaAs(other = other)) return false
    if (!method.trim().equals(other = other.method.trim(), ignoreCase = true)) return false
    if (normalizeMockPath(pathPattern = pathPattern) != normalizeMockPath(pathPattern = other.pathPattern)) {
        return false
    }
    if (normalizeMockHeaders(headers = responseHeaders) != normalizeMockHeaders(headers = other.responseHeaders)) {
        return false
    }
    return mockBodiesEqual(first = responseBody, second = other.responseBody)
}

/**
 * Finds all rules in [rules] whose normalized content matches [candidate],
 * optionally ignoring [excludeId] when editing an existing rule.
 */
fun findMatchingMockRules(
    rules: List<MockRule>,
    candidate: MockRule,
    excludeId: String? = null,
): List<MockRule> {
    if (candidate.pathPattern.isBlank() || candidate.method.isBlank()) return emptyList()
    return rules.filter { existing ->
        existing.id != excludeId && existing.hasSameContentAs(other = candidate)
    }
}

/**
 * Keeps only the first rule per ID and per normalized content configuration.
 * Expects [rules] ordered from highest priority (newest) to lowest priority.
 */
fun deduplicateMockRules(rules: List<MockRule>): List<MockRule> {
    if (rules.size <= 1) return rules
    val result = ArrayList<MockRule>(rules.size)
    val seenIds = HashSet<String>(rules.size)
    for (rule in rules) {
        if (!seenIds.add(element = rule.id)) continue
        if (result.none { existing -> existing.hasSameContentAs(other = rule) }) {
            result.add(element = rule)
        }
    }
    return result
}

private fun normalizeMockPath(pathPattern: String): String =
    pathPattern.trim().trimEnd('/').lowercase(locale = Locale.US)

private fun normalizeMockHeaders(headers: Map<String, String>): Map<String, String> =
    headers.entries
        .filter { (key, _) -> key.isNotBlank() }
        .associate { (key, value) -> key.trim().lowercase(locale = Locale.US) to value.trim() }

private fun mockBodiesEqual(first: String, second: String): Boolean {
    if (first == second) return true
    val cleanFirst = normalizeBodyWhitespace(body = first)
    val cleanSecond = normalizeBodyWhitespace(body = second)
    if (cleanFirst == cleanSecond) return true
    if (cleanFirst.length > MAX_JSON_NORMALIZE_CHARS || cleanSecond.length > MAX_JSON_NORMALIZE_CHARS) {
        return false
    }
    val jsonFirst = parseJsonForEquality(body = cleanFirst) ?: return false
    val jsonSecond = parseJsonForEquality(body = cleanSecond) ?: return false
    return jsonFirst == jsonSecond
}

private fun normalizeBodyWhitespace(body: String): String =
    if (body.contains(char = '\r')) {
        body.replace(oldValue = "\r\n", newValue = "\n").trim()
    } else {
        body.trim()
    }

private fun parseJsonForEquality(body: String): JsonElement? {
    if (body.isEmpty()) return null
    val firstChar = body[0]
    if (firstChar != '{' && firstChar != '[') return null
    return runCatching { Json.parseToJsonElement(string = body) }.getOrNull()
}
