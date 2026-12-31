package com.apptrace.feature.curl.util

import com.apptrace.core.network.NetworkReplayResult
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure formatting helpers for live cURL replay responses.
 */
object CurlResponseFormatter {
    private const val MAX_PRETTY_JSON_CHARS = 50_000
    private const val JSON_INDENT_SPACES = 2

    /**
     * Pretty-prints JSON response bodies when small enough, otherwise returns raw text.
     */
    fun formatBody(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_PRETTY_JSON_CHARS) return raw
        return when {
            trimmed.startsWith('{') -> runCatching {
                JSONObject(trimmed).toString(JSON_INDENT_SPACES)
            }.getOrDefault(defaultValue = raw)

            trimmed.startsWith('[') -> runCatching {
                JSONArray(trimmed).toString(JSON_INDENT_SPACES)
            }.getOrDefault(defaultValue = raw)

            else -> raw
        }
    }

    /**
     * Builds a copyable status, headers, and body summary for a [NetworkReplayResult].
     */
    fun toCopyText(result: NetworkReplayResult): String {
        if (result.error != null) {
            return result.summary()
        }
        return buildString {
            append("HTTP ")
            append(result.statusCode ?: 0)
            if (result.statusMessage.isNotBlank()) {
                append(' ')
                append(result.statusMessage)
            }
            append(" (${result.durationMs}ms)\n")
            if (result.responseHeaders.isNotEmpty()) {
                append('\n')
                result.responseHeaders.forEach { (key, value) ->
                    append(key)
                    append(": ")
                    append(value)
                    append('\n')
                }
            }
            if (result.responseBody.isNotBlank()) {
                append('\n')
                append(formatBody(raw = result.responseBody))
            }
        }.trimEnd()
    }

    /**
     * Builds copyable text scoped to the selected response tab:
     * tab `0` copies only the formatted body, and tab `1` copies only response headers.
     */
    fun toCopyTextForTab(result: NetworkReplayResult, tabIndex: Int): String {
        if (result.error != null) return result.summary()
        return when (tabIndex) {
            1 -> result.responseHeaders.entries.joinToString(separator = "\n") { (key, value) ->
                "$key: $value"
            }
            else -> formatBody(raw = result.responseBody)
        }
    }
}
