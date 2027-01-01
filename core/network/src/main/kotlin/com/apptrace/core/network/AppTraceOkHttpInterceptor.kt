package com.apptrace.core.network

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsAnyIgnoreCase
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.MultipartPartMetadata
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.NetworkSimulationMode
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.ForwardingSink
import okio.Sink
import okio.buffer
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import kotlin.random.Random
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * OkHttp [Interceptor] that captures HTTP transactions into [logRepository]
 * and serves active [Mock Rule] responses from [mockRuleRepository] when matched.
 *
 * Performance & Memory Safety:
 * - Request and response body capture is bounded by `config.maxBodyLength` using a limiting sink.
 * - Sensitive query parameters and JSON fields are sanitized before persistence.
 * - Heavy or unlimited request streams (duplex/one-shot) are handled without buffering into heap.
 */
class AppTraceOkHttpInterceptor(
    private val logRepository: NetworkLogRepository,
    private val mockRuleRepository: MockRuleRepository,
    private val configProvider: () -> AppTraceConfig,
    private val isPausedProvider: () -> Boolean,
    private val simulationModeProvider: () -> NetworkSimulationMode = { NetworkSimulationMode.NONE },
    private val redactHeadersProvider: () -> Boolean = { true },
    private val onLogCaptured: ((NetworkLog) -> Unit)? = null,
) : Interceptor {

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val config = configProvider()
        val shouldCapture = config.enabled && !isPausedProvider()
        val shouldRedactHeaders = redactHeadersProvider()
        fun captureHeaders(headers: Map<String, String>): Map<String, String> =
            if (shouldRedactHeaders) config.sanitizeHeaders(headers = headers) else headers

        val requestTime = System.currentTimeMillis()
        val method = request.method
        val url = config.sanitizeUrl(request.url.toString())
        val reqHeaders = captureHeaders(request.headers.toSingleMap())
        val multipartParts = extractMultipartParts(body = request.body)
        val reqBodyStr = readRequestBody(body = request.body, multipartParts = multipartParts, config = config)
        val reqSize = request.body?.contentLength()?.coerceAtLeast(minimumValue = 0L)
            ?: reqBodyStr?.toByteArray(charset = StandardCharsets.UTF_8)?.size?.toLong()
            ?: 0L

        // Serve matching mock rule without hitting the real network
        val matchedRule = if (config.enabled) {
            mockRuleRepository.findMatch(
                method = method,
                url = url,
                multipartParts = multipartParts,
            )
        } else {
            null
        }
        if (matchedRule != null) {
            if (matchedRule.delayMs > 0L) {
                runCatching { Thread.sleep(matchedRule.delayMs) }
            }
            val mockHeadersBuilder = Headers.Builder()
            matchedRule.responseHeaders.forEach { (k, v) -> mockHeadersBuilder.add(k, v) }
            val mockHeaders = mockHeadersBuilder.build()
            val contentTypeHeader = matchedRule.responseHeaders.entries
                .firstOrNull { (k, _) -> k.equals(other = AppTraceConstants.HEADER_CONTENT_TYPE, ignoreCase = true) }
                ?.value
            val fallbackMime = if (matchedRule.responseBodyBase64) {
                AppTraceConstants.MIME_OCTET_STREAM
            } else {
                AppTraceConstants.MIME_JSON
            }
            val resolvedContentType = contentTypeHeader ?: fallbackMime
            val contentType = resolvedContentType.toMediaTypeOrNull()
            val decodedBinary = if (matchedRule.responseBodyBase64) {
                decodeBase64Payload(raw = matchedRule.responseBody)
            } else {
                null
            }
            val responseBytes = when {
                matchedRule.responseBodyBase64 && decodedBinary != null -> decodedBinary
                matchedRule.responseBodyBase64 -> ByteArray(size = 0)
                else -> matchedRule.responseBody.toByteArray(charset = StandardCharsets.UTF_8)
            }
            val loggedResponseBody = when {
                matchedRule.responseBodyBase64 && decodedBinary != null -> formatBinaryBodySummary(
                    contentType = contentType,
                    sizeBytes = decodedBinary.size.toLong(),
                    label = "binary mocked response",
                )
                matchedRule.responseBodyBase64 -> "[invalid base64 mocked response]"
                else -> config.sanitizeBody(body = matchedRule.responseBody)
            }
            val response = Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(matchedRule.statusCode)
                .message("MOCKED")
                .headers(mockHeaders)
                .body(responseBytes.toResponseBody(contentType = contentType))
                .build()

            if (shouldCapture) {
                val responseTime = System.currentTimeMillis()
                logRepository.add(
                    NetworkLog(
                        id = UUID.randomUUID().toString(),
                        method = method,
                        url = url,
                        requestTimeMillis = requestTime,
                        responseTimeMillis = responseTime,
                        durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                        statusCode = matchedRule.statusCode,
                        statusMessage = "MOCKED",
                        requestHeaders = reqHeaders,
                        responseHeaders = captureHeaders(mockHeaders.toSingleMap()),
                        requestBody = reqBodyStr,
                        responseBody = loggedResponseBody,
                        requestSizeBytes = reqSize,
                        responseSizeBytes = responseBytes.size.toLong(),
                        protocol = Protocol.HTTP_1_1.toString(),
                        contentType = resolvedContentType,
                        isMocked = true,
                        mockRuleId = matchedRule.id,
                    ),
                )
            }
            return response
        }

        // Apply simulated network condition (latency, offline, flaky packet loss, or synthetic HTTP errors)
        val simulationMode =
            if (config.enabled) simulationModeProvider() else NetworkSimulationMode.NONE
        if (simulationMode != NetworkSimulationMode.NONE) {
            if (simulationMode.latencyMs > 0L) {
                runCatching { Thread.sleep(simulationMode.latencyMs) }
            }
            val isFlakyDrop = simulationMode.failFlaky && (Random.nextInt(until = 100) < 50)
            if (simulationMode.failOffline || isFlakyDrop) {
                val errorMsg = if (isFlakyDrop) "Simulated flaky connection drop (50%)" else "Simulated offline mode"
                if (shouldCapture) {
                    val responseTime = System.currentTimeMillis()
                    logRepository.add(
                        NetworkLog(
                            id = UUID.randomUUID().toString(),
                            method = method,
                            url = url,
                            requestTimeMillis = requestTime,
                            responseTimeMillis = responseTime,
                            durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                            requestHeaders = reqHeaders,
                            requestBody = reqBodyStr,
                            requestSizeBytes = reqSize,
                            error = errorMsg,
                        ),
                    )
                }
                throw UnknownHostException(errorMsg)
            }
            val failCode = simulationMode.failStatusCode
            if (failCode != null) {
                val simBody = """{"error":"Simulated HTTP $failCode by App Trace"}"""
                val simBytes = simBody.toByteArray(charset = StandardCharsets.UTF_8)
                val simResponse = Response.Builder()
                    .request(request = request)
                    .protocol(protocol = Protocol.HTTP_1_1)
                    .code(code = failCode)
                    .message(message = "SIMULATED")
                    .header(name = AppTraceConstants.HEADER_CONTENT_TYPE, value = AppTraceConstants.MIME_JSON)
                    .body(simBody.toResponseBody(contentType = AppTraceConstants.MIME_JSON.toMediaTypeOrNull()))
                    .build()
                if (shouldCapture) {
                    val responseTime = System.currentTimeMillis()
                    logRepository.add(
                        NetworkLog(
                            id = UUID.randomUUID().toString(),
                            method = method,
                            url = url,
                            requestTimeMillis = requestTime,
                            responseTimeMillis = responseTime,
                            durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                            statusCode = failCode,
                            statusMessage = "SIMULATED",
                            requestHeaders = reqHeaders,
                            responseHeaders = mapOf(AppTraceConstants.HEADER_CONTENT_TYPE to AppTraceConstants.MIME_JSON),
                            requestBody = reqBodyStr,
                            responseBody = simBody,
                            requestSizeBytes = reqSize,
                            responseSizeBytes = simBytes.size.toLong(),
                            protocol = Protocol.HTTP_1_1.toString(),
                            contentType = AppTraceConstants.MIME_JSON,
                        ),
                    )
                }
                return simResponse
            }
        }

        val response = try {
            chain.proceed(request)
        } catch (ioe: IOException) {
            if (shouldCapture) {
                val responseTime = System.currentTimeMillis()
                val errLog = NetworkLog(
                    id = UUID.randomUUID().toString(),
                    method = method,
                    url = url,
                    requestTimeMillis = requestTime,
                    responseTimeMillis = responseTime,
                    durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                    requestHeaders = reqHeaders,
                    requestBody = reqBodyStr,
                    requestSizeBytes = reqSize,
                    error = friendlyNetworkError(error = ioe),
                )
                logRepository.add(errLog)
                onLogCaptured?.invoke(errLog)
            }
            throw ioe
        }

        if (shouldCapture) {
            val responseTime = System.currentTimeMillis()
            val maxBytes = config.maxBodyLength.toLong().coerceAtLeast(minimumValue = 1024L)
            val resMediaType = response.body?.contentType()
                ?: response.header(name = AppTraceConstants.HEADER_CONTENT_TYPE)?.toMediaTypeOrNull()
            val contentEncoding = response.header(name = "Content-Encoding")
            val peeked = runCatching {
                response.peekBody(byteCount = maxBytes)
            }.getOrNull()
            val resSize = response.body?.contentLength()?.takeIf { it >= 0L }
                ?: peeked?.contentLength()?.takeIf { it >= 0L }
                ?: 0L
            val resBodyRaw: String? = when {
                isGrpcMediaType(mediaType = resMediaType) -> {
                    val bytes = runCatching { peeked?.bytes() }.getOrNull() ?: ByteArray(size = 0)
                    formatGrpcBodySummary(
                        bytes = bytes,
                        contentType = resMediaType,
                        grpcStatus = response.header(name = "grpc-status"),
                        grpcMessage = response.header(name = "grpc-message"),
                        label = "gRPC response",
                    )
                }
                isBinaryMediaType(mediaType = resMediaType) -> {
                    formatBinaryBodySummary(
                        contentType = resMediaType,
                        sizeBytes = resSize,
                        label = "binary response",
                    )
                }
                !contentEncoding.isNullOrBlank() &&
                    (contentEncoding.equals(other = "gzip", ignoreCase = true) ||
                        contentEncoding.equals(other = "x-gzip", ignoreCase = true) ||
                        contentEncoding.equals(other = "deflate", ignoreCase = true)) -> {
                    val bytes = runCatching { peeked?.bytes() }.getOrNull() ?: ByteArray(size = 0)
                    tryDecompressEncodedBytes(
                        bytes = bytes,
                        contentEncoding = contentEncoding,
                        maxBytes = maxBytes,
                    ) ?: peeked?.string()
                }
                else -> peeked?.string()
            }
            val finalResSize = if (resSize > 0L) {
                resSize
            } else {
                resBodyRaw?.toByteArray(charset = StandardCharsets.UTF_8)?.size?.toLong() ?: 0L
            }

            val capturedLog = NetworkLog(
                id = UUID.randomUUID().toString(),
                method = method,
                url = url,
                requestTimeMillis = requestTime,
                responseTimeMillis = responseTime,
                durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                statusCode = response.code,
                statusMessage = response.message,
                requestHeaders = reqHeaders,
                responseHeaders = captureHeaders(response.headers.toSingleMap()),
                requestBody = reqBodyStr,
                responseBody = config.sanitizeBody(body = resBodyRaw),
                requestSizeBytes = reqSize,
                responseSizeBytes = finalResSize,
                protocol = response.protocol.toString(),
                tlsVersion = response.handshake?.tlsVersion?.javaName,
                cipherSuite = response.handshake?.cipherSuite?.javaName,
                contentType = response.header(name = AppTraceConstants.HEADER_CONTENT_TYPE),
                isCached = response.cacheResponse != null && response.networkResponse == null,
                cachedFromMillis = if (response.cacheResponse != null && response.networkResponse == null) {
                    response.cacheResponse?.receivedResponseAtMillis?.takeIf { it > 0L }
                } else {
                    null
                },
            )
            logRepository.add(capturedLog)
            onLogCaptured?.invoke(capturedLog)
        }

        return response
    }

    private fun readRequestBody(
        body: okhttp3.RequestBody?,
        multipartParts: List<MultipartPartMetadata>,
        config: AppTraceConfig,
    ): String? {
        if (body == null) return null
        if (body is MultipartBody) {
            return formatMultipartBodySummary(body = body, parts = multipartParts, config = config)
        }
        val mediaType = body.contentType()
        if (isGrpcMediaType(mediaType = mediaType)) {
            if (body.isOneShot() || body.isDuplex()) {
                val sizeBytes = runCatching { body.contentLength() }.getOrDefault(defaultValue = -1L)
                    .coerceAtLeast(minimumValue = 0L)
                return formatBinaryBodySummary(contentType = mediaType, sizeBytes = sizeBytes, label = "gRPC request")
            }
            return runCatching {
                val maxBytes = config.maxBodyLength.toLong().coerceAtLeast(minimumValue = 1024L)
                val buffer = Buffer()
                val limitingSink = BoundedSink(buffer, maxBytes)
                val bufferedSink = (limitingSink as Sink).buffer()
                body.writeTo(sink = bufferedSink)
                bufferedSink.flush()
                formatGrpcBodySummary(
                    bytes = buffer.readByteArray(),
                    contentType = mediaType,
                    label = "gRPC request",
                )
            }.getOrNull()
        }
        if (isBinaryMediaType(mediaType = mediaType)) {
            val sizeBytes = runCatching { body.contentLength() }.getOrDefault(defaultValue = -1L)
                .coerceAtLeast(minimumValue = 0L)
            val label = if (mediaType?.type.equals(other = "multipart", ignoreCase = true)) {
                "multipart body"
            } else {
                "binary body"
            }
            return formatBinaryBodySummary(contentType = mediaType, sizeBytes = sizeBytes, label = label)
        }
        if (body.isOneShot() || body.isDuplex()) return null
        return runCatching {
            val maxBytes = config.maxBodyLength.toLong().coerceAtLeast(minimumValue = 1024L)
            val buffer = Buffer()
            val limitingSink = BoundedSink(buffer, maxBytes)
            val bufferedSink = (limitingSink as Sink).buffer()
            body.writeTo(sink = bufferedSink)
            bufferedSink.flush()
            val charset = body.contentType()?.charset(defaultValue = StandardCharsets.UTF_8)
                ?: StandardCharsets.UTF_8
            val rawText = buffer.readString(charset)
            val truncatedText = if (limitingSink.isTruncated) {
                "$rawText\n… [truncated request body exceeds capture limit]"
            } else {
                rawText
            }
            config.sanitizeBody(truncatedText)
        }.getOrNull()
    }

    private class BoundedSink(
        delegate: Sink,
        private val maxBytes: Long,
    ) : ForwardingSink(delegate) {
        private var bytesWritten = 0L
        var isTruncated = false
            private set

        override fun write(source: Buffer, byteCount: Long) {
            if (byteCount <= 0L) return
            val remaining = maxBytes - bytesWritten
            if (remaining > 0L) {
                val toWrite = minOf(byteCount, remaining)
                super.write(source, toWrite)
                bytesWritten += toWrite
                if (byteCount > toWrite) {
                    isTruncated = true
                    source.skip(byteCount - toWrite)
                }
            } else {
                isTruncated = true
                source.skip(byteCount)
            }
        }
    }

    private fun Headers.toSingleMap(): Map<String, String> =
        names().associateWith { name -> values(name).joinToString(separator = ", ") }

    private fun friendlyNetworkError(error: IOException): String {
        val msg = error.message.orEmpty()
        return when {
            error is UnknownHostException ||
                    error is NoRouteToHostException ||
                    error is ConnectException ||
                    msg.containsAnyIgnoreCase(
                        "Unable to resolve host",
                        "Network is unreachable",
                        "ENETUNREACH",
                        "EAI_NODATA",
                    ) -> "No internet connection"

            error is SocketTimeoutException -> "Request timed out"
            msg.isNotBlank() -> msg
            else -> error::class.java.simpleName
        }
    }
}
