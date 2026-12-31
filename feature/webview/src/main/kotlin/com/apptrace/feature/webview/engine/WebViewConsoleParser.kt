package com.apptrace.feature.webview.engine

import com.apptrace.feature.webview.model.WebViewDomNode
import com.apptrace.feature.webview.model.WebViewNetworkEvent
import com.apptrace.feature.webview.model.WebViewPerformanceMetrics
import com.apptrace.feature.webview.model.WebViewStorageEntry
import com.apptrace.feature.webview.model.WebViewStorageType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.UUID

/**
 * Pure Kotlin parsers turning bounded JS evaluation JSON outputs into typed toolkit models.
 */
object WebViewConsoleParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun unquoteJsString(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        return runCatching {
            json.decodeFromString<String>(string = raw)
        }.getOrElse {
            raw.trim().removeSurrounding("\"")
        }
    }

    fun parseDomNodes(rawEvalResult: String?): List<WebViewDomNode> {
        val text = unquoteJsString(raw = rawEvalResult)
        if (text.isBlank()) return emptyList()
        return runCatching {
            json.parseToJsonElement(text).jsonArray.mapIndexed { index, element ->
                val obj = element.jsonObject
                WebViewDomNode(
                    id = "dom_$index",
                    tag = obj["tag"]?.jsonPrimitive?.content.orEmpty(),
                    depth = obj["depth"]?.jsonPrimitive?.intOrNull ?: 0,
                    domId = obj["domId"]?.jsonPrimitive?.content.orEmpty(),
                    className = obj["className"]?.jsonPrimitive?.content.orEmpty(),
                    textPreview = obj["text"]?.jsonPrimitive?.content.orEmpty(),
                )
            }
        }.getOrDefault(defaultValue = emptyList())
    }

    fun parseStorageEntries(sessionId: String, rawEvalResult: String?): List<WebViewStorageEntry> {
        val text = unquoteJsString(raw = rawEvalResult)
        if (text.isBlank()) return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(text).jsonObject
            val origin = root["origin"]?.jsonPrimitive?.content.orEmpty()
            val out = mutableListOf<WebViewStorageEntry>()
            root["local"]?.jsonArray?.forEachIndexed { idx, el ->
                val obj = el.jsonObject
                out.add(
                    WebViewStorageEntry(
                        id = "${sessionId}_ls_$idx",
                        sessionId = sessionId,
                        type = WebViewStorageType.LOCAL_STORAGE,
                        key = obj["key"]?.jsonPrimitive?.content.orEmpty(),
                        value = obj["value"]?.jsonPrimitive?.content.orEmpty(),
                        origin = origin,
                    ),
                )
            }
            root["session"]?.jsonArray?.forEachIndexed { idx, el ->
                val obj = el.jsonObject
                out.add(
                    WebViewStorageEntry(
                        id = "${sessionId}_ss_$idx",
                        sessionId = sessionId,
                        type = WebViewStorageType.SESSION_STORAGE,
                        key = obj["key"]?.jsonPrimitive?.content.orEmpty(),
                        value = obj["value"]?.jsonPrimitive?.content.orEmpty(),
                        origin = origin,
                    ),
                )
            }
            out
        }.getOrDefault(defaultValue = emptyList())
    }

    fun parsePerformanceMetrics(
        sessionId: String,
        url: String,
        errorCount: Int,
        rawEvalResult: String?,
    ): WebViewPerformanceMetrics {
        val runtime = Runtime.getRuntime()
        val usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024.0 * 1024.0)
        val maxMb = runtime.maxMemory() / (1024.0 * 1024.0)
        val text = unquoteJsString(raw = rawEvalResult)
        val obj = runCatching {
            if (text.isBlank()) null else json.parseToJsonElement(text).jsonObject
        }.getOrNull()
        return WebViewPerformanceMetrics(
            sessionId = sessionId,
            url = url,
            pageLoadMs = obj?.get("pageLoadMs")?.jsonPrimitive?.longOrNull?.takeIf { it >= 0L },
            ttfbMs = obj?.get("ttfbMs")?.jsonPrimitive?.longOrNull?.takeIf { it >= 0L },
            domContentLoadedMs = obj?.get("domContentLoadedMs")?.jsonPrimitive?.longOrNull?.takeIf { it >= 0L },
            resourceCount = obj?.get("resourceCount")?.jsonPrimitive?.intOrNull,
            errorCount = errorCount,
            jvmUsedMb = usedMb,
            jvmMaxMb = maxMb,
        )
    }

    fun parseHookedNetworkLog(sessionId: String, consoleMessage: String): WebViewNetworkEvent? {
        if (!consoleMessage.startsWith(WebViewInstrumentationScripts.NETWORK_LOG_PREFIX)) return null
        val payload = consoleMessage.removePrefix(WebViewInstrumentationScripts.NETWORK_LOG_PREFIX)
        return runCatching {
            val obj = json.parseToJsonElement(payload).jsonObject
            WebViewNetworkEvent(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                method = obj["method"]?.jsonPrimitive?.content.orEmpty().ifBlank { "GET" },
                url = obj["url"]?.jsonPrimitive?.content.orEmpty(),
                source = obj["source"]?.jsonPrimitive?.content.orEmpty().ifBlank { "fetch" },
                statusCode = obj["status"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
                durationMs = obj["durationMs"]?.jsonPrimitive?.longOrNull,
                error = obj["error"]?.jsonPrimitive?.content,
                requestBodyNote = "JS hook metadata only (bounded)",
            )
        }.getOrNull()
    }
}
