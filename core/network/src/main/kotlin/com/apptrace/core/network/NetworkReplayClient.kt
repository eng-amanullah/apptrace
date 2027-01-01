package com.apptrace.core.network

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.domain.model.NetworkLog
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale
import java.util.concurrent.TimeUnit

data class NetworkReplayResult(
    val statusCode: Int? = null,
    val statusMessage: String = "",
    val durationMs: Long = 0L,
    val responseHeaders: Map<String, String> = emptyMap(),
    val responseBody: String = "",
    val responseBytes: Long = 0L,
    val error: String? = null,
) {
    val isSuccess: Boolean get() = error == null && statusCode != null

    fun summary(): String = when {
        error != null -> "Replay failed: $error"
        statusCode != null -> "Replayed: $statusCode ${statusMessage.ifBlank { "OK" }} (${durationMs}ms)"
        else -> "Replay finished"
    }
}

/**
 * Lightweight on-device HTTP request replayer (re-fires any captured [NetworkLog]).
 * Host/SDK may register [interceptorProvider] so replayed calls are captured back
 * into the Activity Feed and respect active mocks/simulation modes.
 */
object NetworkReplayClient {
    @Volatile
    var interceptorProvider: (() -> Interceptor)? = null

    private const val MAX_PREVIEW_BYTES = 256L * 1024L
    private val skipHeaders = setOf("content-length", "host", "accept-encoding")

    fun buildRequest(
        log: NetworkLog,
        overrideUrl: String = log.url,
        overrideMethod: String = log.method,
        overrideHeaders: Map<String, String> = log.requestHeaders,
        overrideBody: String? = log.requestBody,
    ): Request {
        val method = overrideMethod.uppercase(Locale.US)
        val headersBuilder = Headers.Builder()
        overrideHeaders.forEach { (k, v) ->
            val key = k.trim()
            if (key.isEmpty() || key.lowercase(Locale.US) in skipHeaders) return@forEach
            // Never send masked placeholder values back to the server.
            if (v == AppTraceConstants.REDACTED_PLACEHOLDER) return@forEach
            runCatching { headersBuilder.add(name = key, value = v) }
        }
        val headers = headersBuilder.build()
        val contentType = (overrideHeaders.entries
            .firstOrNull { it.key.equalsIgnoreCase(AppTraceConstants.HEADER_CONTENT_TYPE) }
            ?.value ?: log.contentType ?: AppTraceConstants.MIME_JSON)
            .toMediaTypeOrNull()

        val body = if (AppTraceHttpMethod.permitsRequestBody(method)) {
            (overrideBody ?: "").toRequestBody(contentType)
        } else {
            null
        }

        return Request.Builder()
            .url(overrideUrl)
            .headers(headers)
            .method(method, body)
            .build()
    }

    fun replay(
        log: NetworkLog,
        overrideUrl: String = log.url,
        overrideMethod: String = log.method,
        overrideHeaders: Map<String, String> = log.requestHeaders,
        overrideBody: String? = log.requestBody,
        clientOverride: OkHttpClient? = null,
    ): NetworkReplayResult {
        val start = System.currentTimeMillis()
        return runCatching {
            val client = clientOverride ?: OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .apply {
                    interceptorProvider?.invoke()?.let { addInterceptor(it) }
                }
                .build()
            val req = buildRequest(
                log = log,
                overrideUrl = overrideUrl,
                overrideMethod = overrideMethod,
                overrideHeaders = overrideHeaders,
                overrideBody = overrideBody,
            )
            client.newCall(req).execute().use { res ->
                val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(0L)
                val headersMap = res.headers.toMultimap()
                    .mapValues { (_, values) -> values.joinToString(separator = ", ") }
                val bodyText = runCatching {
                    res.peekBody(MAX_PREVIEW_BYTES).string()
                }.getOrDefault(defaultValue = "")
                val bodyBytes = res.body?.contentLength()?.takeIf { it >= 0L }
                    ?: bodyText.toByteArray(Charsets.UTF_8).size.toLong()
                NetworkReplayResult(
                    statusCode = res.code,
                    statusMessage = res.message,
                    durationMs = elapsed,
                    responseHeaders = headersMap,
                    responseBody = bodyText,
                    responseBytes = bodyBytes,
                )
            }
        }.getOrElse { err ->
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(0L)
            NetworkReplayResult(
                durationMs = elapsed,
                error = err.message ?: err::class.java.simpleName,
            )
        }
    }
}
