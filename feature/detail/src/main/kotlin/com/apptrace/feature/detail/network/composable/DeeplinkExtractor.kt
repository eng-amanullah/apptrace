package com.apptrace.feature.detail.network.composable

import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.domain.model.NetworkLog

/** Detected URI / Deeplink entry extracted from response headers or body. */
data class DetectedDeeplink(
    val url: String,
    val scheme: String,
    val source: String,
)

/** Extracts custom app schemes, URIs, and HTTP deeplinks from response headers and payload. */
object DeeplinkExtractor {
    private val deeplinkRegex = Regex(
        pattern = """(?i)\b([a-z][a-z0-9+\-.]*://[^\s"'>\\}{]+)""",
    )

    fun extractDeeplinks(log: NetworkLog): List<DetectedDeeplink> {
        val result = mutableListOf<DetectedDeeplink>()
        val seenUrls = mutableSetOf<String>()

        fun addUrl(rawUrl: String, source: String) {
            val clean = rawUrl.trim()
                .removeSuffix(",")
                .removeSuffix(";")
                .removeSuffix("\"")
                .removeSuffix("'")
            if (clean.length > 5 && seenUrls.add(clean)) {
                val scheme = if (clean.contains("://")) clean.substringBefore("://").lowercase() else "url"
                result.add(DetectedDeeplink(url = clean, scheme = scheme, source = source))
            }
        }

        // 1. Scan Response Headers (Location, Link, X-Redirect-Url)
        log.responseHeaders.forEach { (key, value) ->
            if (key.equalsIgnoreCase("Location") || key.equalsIgnoreCase("Link") || key.equalsIgnoreCase("X-Redirect-Url")) {
                val matches = deeplinkRegex.findAll(value).toList()
                if (matches.isNotEmpty()) {
                    matches.forEach { addUrl(it.value, "Response Header ($key)") }
                } else if (value.isNotBlank() && (value.startsWith("/") || value.contains("://"))) {
                    addUrl(value, "Response Header ($key)")
                }
            }
        }

        // 2. Scan Response Body
        val body = log.responseBody
        if (!body.isNullOrBlank()) {
            deeplinkRegex.findAll(body).forEach { match ->
                addUrl(match.value, "Response Body")
            }
        }

        return result
    }
}
