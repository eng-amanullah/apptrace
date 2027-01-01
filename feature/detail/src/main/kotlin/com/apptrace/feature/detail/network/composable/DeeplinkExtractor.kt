package com.apptrace.feature.detail.network.composable

import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.domain.model.NetworkLog
import java.util.Locale

/** Detected URI / Deeplink entry extracted from response headers or body. */
data class DetectedDeeplink(
    val url: String,
    val scheme: String,
    val source: String,
)

/** Extracts custom app schemes, URIs, and HTTP deeplinks from response headers and payload. */
object DeeplinkExtractor {
    internal const val MAX_BODY_SCAN_CHARS = 512_000
    internal const val MAX_DETECTED_DEEPLINKS = 200

    private val deeplinkRegex = Regex(
        pattern = """(?i)\b([a-z][a-z0-9+\-.]*://[^\s"'>\\}{]+)""",
    )

    fun extractDeeplinks(
        log: NetworkLog,
        maxBodyScanChars: Int = MAX_BODY_SCAN_CHARS,
        maxResults: Int = MAX_DETECTED_DEEPLINKS,
    ): List<DetectedDeeplink> {
        val result = mutableListOf<DetectedDeeplink>()
        val seenUrls = mutableSetOf<String>()

        fun addUrl(rawUrl: String, source: String): Boolean {
            if (result.size >= maxResults) return false
            val clean = rawUrl.trim()
                .removeSuffix(",")
                .removeSuffix(";")
                .removeSuffix("\"")
                .removeSuffix("'")
            if (clean.length > 5 && seenUrls.add(clean)) {
                val scheme = if (clean.contains("://")) clean.substringBefore("://").lowercase(Locale.US) else "url"
                result.add(DetectedDeeplink(url = clean, scheme = scheme, source = source))
            }
            return result.size < maxResults
        }

        // 1. Scan Response Headers (Location, Link, X-Redirect-Url)
        for ((key, value) in log.responseHeaders) {
            if (result.size >= maxResults) break
            if (key.equalsIgnoreCase("Location") || key.equalsIgnoreCase("Link") || key.equalsIgnoreCase("X-Redirect-Url")) {
                val matches = deeplinkRegex.findAll(value).toList()
                if (matches.isNotEmpty()) {
                    for (match in matches) {
                        if (!addUrl(match.value, "Response Header ($key)")) break
                    }
                } else if (value.isNotBlank() && (value.startsWith("/") || value.contains("://"))) {
                    addUrl(value, "Response Header ($key)")
                }
            }
        }

        // 2. Scan Response Body (bounded to keep regex fast on multi-MB payloads)
        val body = log.responseBody
        if (result.size < maxResults && !body.isNullOrBlank()) {
            val scanTarget = if (body.length > maxBodyScanChars) {
                body.substring(startIndex = 0, endIndex = maxBodyScanChars)
            } else {
                body
            }
            for (match in deeplinkRegex.findAll(scanTarget)) {
                if (!addUrl(match.value, "Response Body")) break
            }
        }

        return result
    }
}
