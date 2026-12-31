package com.apptrace.core.network

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.MultipartPartMetadata
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPOutputStream

class AppTraceOkHttpInterceptorTest {
    private class FakeLogs : NetworkLogRepository {
        val state = MutableStateFlow<List<NetworkLog>>(value = emptyList())
        override val logs: StateFlow<List<NetworkLog>> = state
        override var maxLogs: Int = 500
        override fun add(log: NetworkLog) {
            state.value = listOf(log) + state.value
        }

        override fun clear() {
            state.value = emptyList()
        }
    }

    private class FakeMocks : MockRuleRepository {
        val state = MutableStateFlow<List<MockRule>>(value = emptyList())
        override val rules: StateFlow<List<MockRule>> = state
        override fun add(rule: MockRule) {
            state.value = listOf(rule) + state.value
        }

        override fun toggle(id: String) {}
        override fun remove(id: String) {}
        override fun findMatch(method: String, url: String): MockRule? =
            findMatch(method = method, url = url, multipartParts = emptyList())

        override fun findMatch(
            method: String,
            url: String,
            multipartParts: List<MultipartPartMetadata>,
        ): MockRule? =
            state.value
                .filter { it.matches(requestMethod = method, requestUrl = url, multipartParts = multipartParts) }
                .maxByOrNull { it.multipartSpecificity }

        override fun clear() {
            state.value = emptyList()
        }
    }

    @Test
    fun capturesProtocolHeadersAndBody() {
        val server = MockWebServer()
        server.enqueue(
            response = MockResponse().setResponseCode(200)
                .setHeader(name = "Content-Type", value = "application/json")
                .setBody("""{"ok":true}""")
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false })
                )
                .build()

            client.newCall(
                Request.Builder().url(server.url(path = "/ping"))
                    .addHeader(name = "Authorization", value = "Bearer secret").build(),
            ).execute().use { assertEquals(200, it.code) }

            val captured = logs.state.value.first()
            assertEquals("http/1.1", captured.protocol)
            assertEquals("••••••", captured.requestHeaders["Authorization"])
            assertEquals("""{"ok":true}""", captured.responseBody)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun capturesUnmaskedHeadersWhenRedactionDisabled() {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader(name = "Set-Cookie", value = "session=abc123")
                .setBody("""{"ok":true}"""),
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false },
                        redactHeadersProvider = { false },
                    ),
                )
                .build()

            client.newCall(
                Request.Builder().url(server.url(path = "/ping"))
                    .addHeader(name = "Authorization", value = "Bearer secret").build(),
            ).execute().use { assertEquals(200, it.code) }

            val captured = logs.state.value.first()
            assertEquals("Bearer secret", captured.requestHeaders["Authorization"])
            assertEquals("session=abc123", captured.responseHeaders["Set-Cookie"])
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun servesActiveMockRuleWithoutNetworkCall() {
        val logs = FakeLogs()
        val mocks = FakeMocks()
        mocks.add(
            MockRule(
                id = "m1",
                method = "GET",
                pathPattern = "/mocked",
                statusCode = 201,
                responseBody = """{"m":1}"""
            )
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logs,
                    mockRuleRepository = mocks,
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false })
            )
            .build()

        client.newCall(Request.Builder().url("https://example.invalid/mocked").build()).execute()
            .use {
                assertEquals(201, it.code)
                assertEquals("""{"m":1}""", it.body?.string())
            }
        assertTrue(logs.state.value.first().isMocked)
    }

    @Test
    fun matchesSpecificMultipartRuleAndLogsCleanImageSummary() {
        val logs = FakeLogs()
        val mocks = FakeMocks()
        // Add specific rule first, then a general catch-all rule (added last = higher list index 0)
        mocks.add(
            MockRule(
                id = "mp-avatar",
                method = "POST",
                pathPattern = "/upload",
                statusCode = 201,
                responseBody = """{"kind":"avatar"}""",
                multipartFieldPattern = "avatar",
                multipartFilenamePattern = ".png",
                multipartContentTypePattern = "image/",
            ),
        )
        mocks.add(
            MockRule(
                id = "mp-fallback",
                method = "POST",
                pathPattern = "/upload",
                statusCode = 200,
                responseBody = """{"kind":"fallback"}""",
            ),
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logs,
                    mockRuleRepository = mocks,
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false },
                ),
            )
            .build()

        val fakePngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(name = "caption", value = "Profile photo")
            .addFormDataPart(
                name = "avatar",
                filename = "me.png",
                body = fakePngBytes.toRequestBody(contentType = "image/png".toMediaType()),
            )
            .build()

        client.newCall(
            Request.Builder()
                .url("https://example.invalid/upload")
                .post(multipartBody)
                .build(),
        ).execute().use {
            assertEquals(201, it.code)
            assertEquals("""{"kind":"avatar"}""", it.body?.string())
        }

        val captured = logs.state.value.first()
        assertEquals("mp-avatar", captured.mockRuleId)
        val loggedReqBody = captured.requestBody.orEmpty()
        assertTrue(loggedReqBody.contains("multipart/form-data"))
        assertTrue(loggedReqBody.contains("file: me.png"))
        assertTrue(loggedReqBody.contains("image/png"))
        assertTrue(loggedReqBody.contains("caption"))
        assertTrue(loggedReqBody.contains("Profile photo"))
    }

    @Test
    fun servesBase64BinaryMockResponseAndLogsSummary() {
        val logs = FakeLogs()
        val mocks = FakeMocks()
        // "PNG\r\n" encoded as base64 with a data URI prefix
        mocks.add(
            MockRule(
                id = "bin-1",
                method = "GET",
                pathPattern = "/avatar.png",
                statusCode = 200,
                responseBody = "data:image/png;base64,iVBORw0K",
                responseHeaders = mapOf("content-type" to "image/png"),
                responseBodyBase64 = true,
            ),
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logs,
                    mockRuleRepository = mocks,
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false },
                ),
            )
            .build()

        val expectedBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A)
        client.newCall(Request.Builder().url("https://example.invalid/avatar.png").build())
            .execute()
            .use {
                assertEquals(200, it.code)
                assertEquals("image/png", it.header("content-type"))
                org.junit.Assert.assertArrayEquals(expectedBytes, it.body?.bytes())
            }

        val captured = logs.state.value.first()
        assertEquals(expectedBytes.size.toLong(), captured.responseSizeBytes)
        assertTrue(captured.responseBody.orEmpty().contains("binary mocked response"))
        assertTrue(captured.responseBody.orEmpty().contains("image/png"))
    }

    @Test
    fun invalidBase64MockResponseDoesNotCrash() {
        val logs = FakeLogs()
        val mocks = FakeMocks()
        mocks.add(
            MockRule(
                id = "bin-bad",
                method = "GET",
                pathPattern = "/bad.bin",
                statusCode = 200,
                responseBody = "!!!not-base64!!!",
                responseHeaders = mapOf("content-type" to "application/octet-stream"),
                responseBodyBase64 = true,
            ),
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logs,
                    mockRuleRepository = mocks,
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false },
                ),
            )
            .build()

        client.newCall(Request.Builder().url("https://example.invalid/bad.bin").build())
            .execute()
            .use {
                assertEquals(200, it.code)
                assertEquals(0, it.body?.bytes()?.size)
            }
        assertTrue(logs.state.value.first().responseBody.orEmpty().contains("invalid base64"))
    }

    @Test
    fun mapsUnknownHostToNoInternetConnection() {
        val logs = FakeLogs()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logs,
                    mockRuleRepository = FakeMocks(),
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false })
            )
            .build()

        val res = runCatching {
            client.newCall(Request.Builder().url("https://doesnotexist.invalid.test/a").build())
                .execute()
        }
        assertTrue(res.isFailure)
        assertEquals("No internet connection", logs.state.value.first().error)
    }

    @Test
    fun mapsTimeoutToRequestTimedOut() {
        val server = MockWebServer()
        server.enqueue(
            response = MockResponse().setHeadersDelay(500, unit = TimeUnit.MILLISECONDS)
                .setBody("slow")
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .readTimeout(100, TimeUnit.MILLISECONDS)
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false })
                )
                .build()

            val res = runCatching {
                client.newCall(Request.Builder().url(server.url("/slow")).build()).execute()
            }
            assertTrue(res.isFailure)
            assertEquals("Request timed out", logs.state.value.first().error)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun truncatesLargeRequestBodyAndAddsNotice() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(200).setBody("ok"))
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig(maxBodyLength = 100) },
                        isPausedProvider = { false },
                    ),
                )
                .build()

            val largeBody = "x".repeat(500)
            val request = Request.Builder()
                .url(server.url("/large"))
                .post(largeBody.toRequestBody("text/plain".toMediaTypeOrNull()))
                .build()

            client.newCall(request).execute().close()

            val captured = logs.state.value.first()
            assertTrue(captured.requestBody?.contains("truncated") == true)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun replayClientFiltersRedactedPlaceholderHeaders() {
        val log = NetworkLog(
            id = "r1",
            method = "GET",
            url = "https://api.example.com/data",
            requestTimeMillis = 1000L,
            requestHeaders = mapOf(
                "Authorization" to "••••••",
                "User-Agent" to "AppTraceTest",
            ),
        )

        val req = NetworkReplayClient.buildRequest(log)
        assertEquals(null, req.header("Authorization"))
        assertEquals("AppTraceTest", req.header("User-Agent"))
    }

    @Test
    fun capturesGrpcRequestAndResponseFrameSummaries() {
        val reqPayload = "id:402".toByteArray(StandardCharsets.UTF_8)
        val respPayload = "name:Amina".toByteArray(StandardCharsets.UTF_8)
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader(name = "Content-Type", value = "application/grpc+proto")
                .setHeader(name = "grpc-status", value = "0")
                .setBody(Buffer().write(encodeGrpcTestFrame(respPayload))),
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false },
                    ),
                )
                .build()

            client.newCall(
                Request.Builder()
                    .url(server.url(path = "/grpc.user.UserService/GetProfile"))
                    .post(encodeGrpcTestFrame(reqPayload).toRequestBody("application/grpc+proto".toMediaType()))
                    .build(),
            ).execute().close()

            val captured = logs.state.value.first()
            assertTrue(captured.requestBody.orEmpty().contains("[gRPC request"))
            assertTrue(captured.requestBody.orEmpty().contains("frame=${reqPayload.size} B"))
            assertTrue(captured.requestBody.orEmpty().contains("ascii: id:402"))
            assertTrue(captured.responseBody.orEmpty().contains("[gRPC response"))
            assertTrue(captured.responseBody.orEmpty().contains("grpc-status=0"))
            assertTrue(captured.responseBody.orEmpty().contains("ascii: name:Amina"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun capturesBinaryPngResponseSummaryWithoutGarbage() {
        val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader(name = "Content-Type", value = "image/png")
                .setBody(Buffer().write(pngBytes)),
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false },
                    ),
                )
                .build()

            client.newCall(Request.Builder().url(server.url(path = "/avatar.png")).build())
                .execute()
                .close()

            val captured = logs.state.value.first()
            assertEquals(pngBytes.size.toLong(), captured.responseSizeBytes)
            assertTrue(captured.responseBody.orEmpty().contains("binary response"))
            assertTrue(captured.responseBody.orEmpty().contains("image/png"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun decompressesGzipResponseBodyForLogging() {
        val json = """{"encoded":"gzip","ok":true}"""
        val gzipBytes = ByteArrayOutputStream().use { out ->
            GZIPOutputStream(out).use { it.write(json.toByteArray(StandardCharsets.UTF_8)) }
            out.toByteArray()
        }
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader(name = "Content-Type", value = "application/json")
                .setHeader(name = "Content-Encoding", value = "gzip")
                .setBody(Buffer().write(gzipBytes)),
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false },
                    ),
                )
                .build()

            client.newCall(
                Request.Builder()
                    .url(server.url(path = "/gzip"))
                    .header(name = "Accept-Encoding", value = "gzip")
                    .build(),
            ).execute().close()

            val captured = logs.state.value.first()
            assertEquals(json, captured.responseBody)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun decompressesDeflateResponseBodyForLogging() {
        val json = """{"encoded":"deflate","ok":true}"""
        val deflateBytes = ByteArrayOutputStream().use { out ->
            DeflaterOutputStream(out).use { it.write(json.toByteArray(StandardCharsets.UTF_8)) }
            out.toByteArray()
        }
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader(name = "Content-Type", value = "application/json")
                .setHeader(name = "Content-Encoding", value = "deflate")
                .setBody(Buffer().write(deflateBytes)),
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false },
                    ),
                )
                .build()

            client.newCall(
                Request.Builder()
                    .url(server.url(path = "/deflate"))
                    .header(name = "Accept-Encoding", value = "deflate")
                    .build(),
            ).execute().close()

            val captured = logs.state.value.first()
            assertEquals(json, captured.responseBody)
        } finally {
            server.shutdown()
        }
    }

    private fun encodeGrpcTestFrame(payload: ByteArray): ByteArray {
        val len = payload.size
        val frame = ByteArray(size = 5 + len)
        frame[0] = 0
        frame[1] = ((len ushr 24) and 0xFF).toByte()
        frame[2] = ((len ushr 16) and 0xFF).toByte()
        frame[3] = ((len ushr 8) and 0xFF).toByte()
        frame[4] = (len and 0xFF).toByte()
        System.arraycopy(payload, 0, frame, 5, len)
        return frame
    }
}
