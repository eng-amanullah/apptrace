package com.apptrace.feature.curl.data

import com.apptrace.core.network.CurlParser
import java.util.Locale

internal data class CurlEndpointGroup(
    val key: String,
    val endpointLabel: String,
    val requests: List<StoredCurlRequest>,
)

/** Groups valid commands by normalized endpoint path only, ignoring method, host, query parameters, headers, and body. */
internal fun groupCurlRequestsByEndpoint(
    requests: List<StoredCurlRequest>,
): List<CurlEndpointGroup> {
    val grouped = linkedMapOf<String, MutableList<StoredCurlRequest>>()
    val endpointLabels = mutableMapOf<String, String>()

    requests.forEach { request ->
        val parsed = CurlParser.parse(raw = request.command)
        if (parsed == null) {
            val key = "invalid:${request.id}"
            grouped[key] = mutableListOf(request)
            endpointLabels[key] = "Unrecognized cURL"
        } else {
            val endpointPath = normalizeCurlEndpointPath(url = parsed.url)
            val key = endpointPath.lowercase(Locale.US)
            grouped.getOrPut(key) { mutableListOf() }.add(request)
            endpointLabels.getOrPut(key) { endpointPath }
        }
    }

    return grouped.map { (key, items) ->
        CurlEndpointGroup(
            key = key,
            endpointLabel = endpointLabels.getValue(key),
            requests = items,
        )
    }
}

/**
 * Extracts and normalizes the endpoint path from [url], ignoring scheme, host, port,
 * query string, fragment, and trailing slash.
 */
internal fun normalizeCurlEndpointPath(url: String): String {
    val noFragment = url.substringBefore(delimiter = '#')
    val noQuery = noFragment.substringBefore(delimiter = '?')
    val schemeIdx = noQuery.indexOf(string = "://")
    val rawPath = if (schemeIdx >= 0) {
        val afterScheme = noQuery.substring(startIndex = schemeIdx + 3)
        val slashIdx = afterScheme.indexOf(char = '/')
        if (slashIdx >= 0) afterScheme.substring(startIndex = slashIdx) else "/"
    } else {
        noQuery
    }
    val trimmed = rawPath.trim()
    if (trimmed.isEmpty() || trimmed == "/") return "/"
    val withLeadingSlash = if (trimmed.startsWith(prefix = "/")) trimmed else "/$trimmed"
    return withLeadingSlash.trimEnd('/').ifEmpty { "/" }
}
