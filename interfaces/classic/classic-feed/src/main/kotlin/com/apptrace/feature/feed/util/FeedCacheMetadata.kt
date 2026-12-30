package com.apptrace.feature.feed.util

private val MAX_AGE_REGEX = Regex(pattern = """max-age\s*=\s*(\d+)""", option = RegexOption.IGNORE_CASE)

/**
 * Extracts a compact `max-age` token (e.g. `"300s"`) from a `Cache-Control` response header.
 */
internal fun extractCacheMaxAge(responseHeaders: Map<String, String>): String? {
    val cacheControl = responseHeaders.headerIgnoreCase(name = "cache-control") ?: return null
    val seconds = MAX_AGE_REGEX.find(input = cacheControl)?.groupValues?.getOrNull(index = 1) ?: return null
    return "${seconds}s"
}

/**
 * Builds concise monospace summary lines from HTTP cache response headers for inline previews.
 */
internal fun buildCacheSummaryLines(responseHeaders: Map<String, String>): List<String> {
    val lines = mutableListOf<String>()
    val cacheControl = responseHeaders.headerIgnoreCase(name = "cache-control")
    if (!cacheControl.isNullOrBlank()) {
        lines.add("Cache-Control: $cacheControl")
    }
    val age = responseHeaders.headerIgnoreCase(name = "age")
    val etag = responseHeaders.headerIgnoreCase(name = "etag")
    val metaParts = buildList {
        if (!age.isNullOrBlank()) add("Age: ${age}s")
        if (!etag.isNullOrBlank()) add("ETag: $etag")
    }
    if (metaParts.isNotEmpty()) {
        lines.add(metaParts.joinToString(separator = " · "))
    }
    return lines
}

/**
 * Returns the first header value matching [name] case-insensitively, or `null` if absent.
 */
private fun Map<String, String>.headerIgnoreCase(name: String): String? =
    entries.firstOrNull { (key, _) -> key.equals(other = name, ignoreCase = true) }?.value?.trim()
