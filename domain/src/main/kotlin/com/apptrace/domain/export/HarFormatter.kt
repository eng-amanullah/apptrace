package com.apptrace.domain.export

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.version.AppTraceVersion
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Exports captured network traffic and events as HAR 1.2 JSON, session bundles,
 * or human-readable bug summaries.
 */
object HarFormatter {
    private val json = Json { prettyPrint = true }

    fun toHar(
        logs: List<NetworkLog>,
        config: com.apptrace.core.config.AppTraceConfig = com.apptrace.core.config.AppTraceConfig(),
        redactHeaders: Boolean = true,
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val root = buildJsonObject {
            putJsonObject(key = "log") {
                put("version", "1.2")
                putJsonObject("creator") {
                    put("name", "App Trace Android")
                    put("version", AppTraceVersion.NAME)
                }
                put(key = "entries", element = buildJsonArray {
                    logs.forEach { log ->
                        val sanitizedUrl = config.sanitizeUrl(log.url)
                        val reqHeaders = if (redactHeaders) config.sanitizeHeaders(log.requestHeaders) else log.requestHeaders
                        val resHeaders = if (redactHeaders) config.sanitizeHeaders(log.responseHeaders) else log.responseHeaders
                        val reqBody = config.sanitizeBody(log.requestBody)
                        val resBody = config.sanitizeBody(log.responseBody)

                        add(buildJsonObject {
                            put(
                                "startedDateTime",
                                dateFormat.format(Date(log.requestTimeMillis))
                            )
                            put("time", log.durationMs ?: 0L)
                            val httpVersion = when (log.protocol?.lowercase(Locale.US)) {
                                "h2", "http/2" -> "HTTP/2.0"
                                "http/1.0" -> "HTTP/1.0"
                                else -> "HTTP/1.1"
                            }
                            putJsonObject(key = "request") {
                                put("method", log.method)
                                put("url", sanitizedUrl)
                                put("httpVersion", httpVersion)
                                put(key = "queryString", element = buildJsonArray {
                                    parseQueryParams(sanitizedUrl).forEach { (k, v) ->
                                        add(buildJsonObject {
                                            put("name", k)
                                            put("value", v)
                                        })
                                    }
                                })
                                put(key = "headers", element = buildJsonArray {
                                    reqHeaders.forEach { (k, v) ->
                                        add(buildJsonObject {
                                            put("name", k)
                                            put("value", v)
                                        })
                                    }
                                })
                                put("bodySize", log.requestSizeBytes)
                                if (reqBody != null) {
                                    putJsonObject(key = "postData") {
                                        put(
                                            "mimeType",
                                            reqHeaders[AppTraceConstants.HEADER_CONTENT_TYPE]
                                                ?: AppTraceConstants.MIME_JSON
                                        )
                                        put("text", reqBody)
                                    }
                                }
                            }
                            putJsonObject(key = "response") {
                                put("status", log.statusCode ?: 0)
                                put("statusText", log.statusMessage ?: log.error.orEmpty())
                                put("httpVersion", httpVersion)
                                put(key = "headers", element = buildJsonArray {
                                    resHeaders.forEach { (k, v) ->
                                        add(buildJsonObject {
                                            put("name", k)
                                            put("value", v)
                                        })
                                    }
                                })
                                put("bodySize", log.responseSizeBytes)
                                putJsonObject(key = "content") {
                                    put("size", log.responseSizeBytes)
                                    put(
                                        "mimeType",
                                        log.contentType ?: resHeaders[AppTraceConstants.HEADER_CONTENT_TYPE]
                                        ?: "text/plain"
                                    )
                                    if (resBody != null) put("text", resBody)
                                }
                            }
                            putJsonObject(key = "timings") {
                                put("send", 0)
                                put("wait", log.durationMs ?: 0L)
                                put("receive", 0)
                            }
                        })
                    }
                })
            }
        }
        return json.encodeToString(value = root)
    }

    fun toQaSummary(
        logs: List<NetworkLog>,
        events: List<TraceEvent>,
        config: com.apptrace.core.config.AppTraceConfig = com.apptrace.core.config.AppTraceConfig(),
    ): String = buildString {
        val failedLogs = logs.filter { it.isClientError || it.isServerOrNetworkError }
        val crashes = events.filter { it.type == TraceEventType.CRASH }
        val anrs = events.filter { it.type == TraceEventType.ANR }

        appendLine(value = "=== App Trace Summary ===")
        appendLine(value = "API Calls: ${logs.size} (Failed: ${failedLogs.size})")
        appendLine(value = "Crashes: ${crashes.size}")
        appendLine(value = "ANRs: ${anrs.size}")
        appendLine(value = "Events: ${events.size - crashes.size - anrs.size}")

        if (crashes.isNotEmpty()) {
            appendLine(value = "\n--- Crashes ---")
            crashes.forEach { appendLine(value = "• ${it.title} (${it.subtitle})") }
        }
        if (anrs.isNotEmpty()) {
            appendLine(value = "\n--- ANRs ---")
            anrs.forEach { appendLine(value = "• ${it.title} [${it.secondaryLabel}]") }
        }
        if (failedLogs.isNotEmpty()) {
            appendLine(value = "\n--- Failed Requests ---")
            failedLogs.forEach {
                val reason = it.error ?: it.statusMessage.orEmpty()
                val dur = it.durationMs?.let { ms -> " · ${ms}ms" }.orEmpty()
                val sanitizedUrl = config.sanitizeUrl(it.url)
                appendLine(value = "• [${it.statusCode ?: "ERROR"}] ${it.method} $sanitizedUrl$dur ${if (reason.isNotBlank()) "($reason)" else ""}".trim())
            }
        }
    }.trim()

    private fun parseQueryParams(url: String): List<Pair<String, String>> {
        val queryStart = url.indexOf('?')
        if (queryStart < 0 || queryStart == url.length - 1) return emptyList()
        val raw = url.substring(queryStart + 1)
        if (raw.isBlank()) return emptyList()
        return raw.split("&").mapNotNull { pair ->
            if (pair.isBlank()) return@mapNotNull null
            val idx = pair.indexOf('=')
            if (idx < 0) {
                pair to ""
            } else {
                pair.substring(0, idx) to pair.substring(idx + 1)
            }
        }
    }
}
