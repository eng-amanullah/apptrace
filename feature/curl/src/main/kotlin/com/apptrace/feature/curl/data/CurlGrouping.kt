package com.apptrace.feature.curl.data

import com.apptrace.core.network.CurlParser
import java.net.URI
import java.util.Locale

internal data class CurlEndpointGroup(
    val key: String,
    val endpointLabel: String,
    val requests: List<StoredCurlRequest>,
)

/** Groups valid commands by method and normalized endpoint, excluding query parameters. */
internal fun groupCurlRequestsByEndpoint(
    requests: List<StoredCurlRequest>,
): List<CurlEndpointGroup> {
    val grouped = linkedMapOf<String, MutableList<StoredCurlRequest>>()
    val endpointLabels = mutableMapOf<String, String>()

    requests.forEach { request ->
        val parsed = CurlParser.parse(raw = request.command)
        if (parsed == null) {
            val key = "invalid:" + request.id
            grouped[key] = mutableListOf(request)
            endpointLabels[key] = "Unrecognized cURL"
        } else {
            val endpoint = normalizeCurlEndpoint(parsed.url)
            val key = parsed.method.uppercase(Locale.US) + " " + endpoint
            grouped.getOrPut(key) { mutableListOf() }.add(request)
            endpointLabels[key] = key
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

private fun normalizeCurlEndpoint(url: String): String =
    runCatching {
        val uri = URI(url)
        buildString {
            append(uri.scheme?.lowercase(Locale.US) ?: "http")
            append("://")
            append(uri.host?.lowercase(Locale.US) ?: uri.rawAuthority.orEmpty())
            if (uri.port != -1) append(":").append(uri.port)
            append(uri.rawPath?.ifBlank { "/" } ?: "/")
        }
    }.getOrElse {
        url.substringBefore('?').trimEnd('/').ifBlank { url }
    }
