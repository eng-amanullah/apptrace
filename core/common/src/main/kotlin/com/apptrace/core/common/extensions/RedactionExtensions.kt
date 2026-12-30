package com.apptrace.core.common.extensions

import com.apptrace.core.common.constants.AppTraceConstants
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val jsonLenient = Json {
    ignoreUnknownKeys = true
    isLenient = true
    prettyPrint = false
}

/**
 * Returns a copy of [url] with sensitive query parameter values masked
 * case-insensitively if present in [keysToRedact].
 */
fun String.redactQueryParams(
    keysToRedact: Set<String>,
    placeholder: String = AppTraceConstants.REDACTED_PLACEHOLDER,
): String {
    if (keysToRedact.isEmpty() || !contains('?')) return this
    val queryStart = indexOf('?')
    if (queryStart < 0 || queryStart == length - 1) return this

    val baseUrl = substring(0, queryStart + 1)
    val queryString = substring(queryStart + 1)
    val loweredKeys = keysToRedact.map { it.lowercase(Locale.US) }.toSet()

    val redactedQuery = queryString.split('&').joinToString("&") { param ->
        val eqIndex = param.indexOf('=')
        if (eqIndex > 0) {
            val key = param.substring(0, eqIndex)
            if (key.lowercase(Locale.US) in loweredKeys) {
                "$key=$placeholder"
            } else {
                param
            }
        } else {
            param
        }
    }

    return baseUrl + redactedQuery
}

/**
 * Returns a copy of JSON text [json] with any field matching [fieldsToRedact]
 * (matched case-insensitively) replaced with [placeholder], preserving nested
 * objects and arrays.
 */
fun String?.redactJsonFields(
    fieldsToRedact: Set<String>,
    placeholder: String = AppTraceConstants.REDACTED_PLACEHOLDER,
): String? {
    if (isNullOrBlank() || fieldsToRedact.isEmpty() || !isJsonCandidate()) return this
    val loweredFields = fieldsToRedact.map { it.lowercase(Locale.US) }.toSet()

    return runCatching {
        val element = jsonLenient.parseToJsonElement(this)
        redactJsonElement(element, loweredFields, placeholder).toString()
    }.getOrDefault(this)
}

private fun redactJsonElement(
    element: JsonElement,
    loweredFields: Set<String>,
    placeholder: String,
): JsonElement {
    return when (element) {
        is JsonObject -> {
            val newMap = mutableMapOf<String, JsonElement>()
            for ((key, value) in element) {
                if (key.lowercase(Locale.US) in loweredFields) {
                    newMap[key] = JsonPrimitive(placeholder)
                } else {
                    newMap[key] = redactJsonElement(value, loweredFields, placeholder)
                }
            }
            JsonObject(newMap)
        }
        is JsonArray -> {
            JsonArray(element.map { redactJsonElement(it, loweredFields, placeholder) })
        }
        else -> element
    }
}
