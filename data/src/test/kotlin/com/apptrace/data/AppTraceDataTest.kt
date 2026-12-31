package com.apptrace.data

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.network.AppTraceOkHttpInterceptor
import com.apptrace.data.repository.AppTraceJsonStore
import com.apptrace.data.repository.InMemoryLocalDbRepository
import com.apptrace.data.repository.InMemoryMockRuleRepository
import com.apptrace.data.repository.InMemoryNetworkLogRepository
import com.apptrace.data.repository.InMemorySettingsRepository
import com.apptrace.data.repository.InMemoryTraceEventRepository
import com.apptrace.data.repository.NetworkBodyStore
import com.apptrace.data.security.AppTraceCrypto
import com.apptrace.domain.export.HarFormatter
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.MultipartPartMetadata
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import javax.crypto.KeyGenerator

class AppTraceDataTest {
    @Test
    fun interceptorCapturesRealTrafficAndRedactsHeaders() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))
        server.start()
        try {
            val logs = InMemoryNetworkLogRepository()
            val mocks = InMemoryMockRuleRepository()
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

            val request = Request.Builder()
                .url(server.url("/hello"))
                .addHeader("Authorization", "Bearer top-secret")
                .build()
            client.newCall(request).execute().use { res ->
                assertEquals(200, res.code)
                assertEquals("""{"ok":true}""", res.body?.string())
            }

            assertEquals(1, logs.logs.value.size)
            val captured = logs.logs.value.first()
            assertEquals("GET", captured.method)
            assertEquals("••••••", captured.requestHeaders["Authorization"])
            assertEquals("""{"ok":true}""", captured.responseBody)
            assertEquals("http/1.1", captured.protocol)
            assertEquals(false, captured.isHttps)
            assertTrue(captured.totalSizeBytes > 0L)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun interceptorServesActiveMockRuleWithoutHittingServer() {
        val logs = InMemoryNetworkLogRepository()
        val mocks = InMemoryMockRuleRepository()
        mocks.add(
            MockRule(
                id = "m1",
                method = "GET",
                pathPattern = "/products/1",
                statusCode = 201,
                responseBody = """{"mocked":true}""",
                enabled = true,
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

        val request = Request.Builder().url("https://dummyjson.com/products/1").build()
        client.newCall(request).execute().use { res ->
            assertEquals(201, res.code)
            assertEquals("""{"mocked":true}""", res.body?.string())
        }

        val captured = logs.logs.value.first()
        assertTrue(captured.isMocked)
        assertEquals("m1", captured.mockRuleId)
    }

    @Test
    fun localDbRepositorySupportsUpsertAndClearRows() {
        val repo = InMemoryLocalDbRepository()
        repo.upsertTable(
            DbTable(
                name = "users",
                type = DbStoreType.ROOM,
                columns = listOf("id", "name"),
                rows = listOf(mapOf("id" to "1", "name" to "Amina")),
                updatedAtMillis = 1000L,
            ),
        )
        assertEquals(1, repo.tables.value.size)
        assertEquals(1, repo.tables.value.first().rowCount)

        repo.clearTableRows("users")
        assertEquals(0, repo.tables.value.first().rowCount)
    }

    @Test
    fun interceptorSkipsCaptureWhenPaused() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(200).setBody("ok"))
        server.start()
        try {
            val logs = InMemoryNetworkLogRepository()
            val mocks = InMemoryMockRuleRepository()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = mocks,
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { true },
                    ),
                )
                .build()

            client.newCall(Request.Builder().url(server.url("/paused")).build()).execute().close()
            assertTrue(logs.logs.value.isEmpty())
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun interceptorMapsUnknownHostExceptionToNoInternetMessage() {
        val logs = InMemoryNetworkLogRepository()
        val mocks = InMemoryMockRuleRepository()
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

        val result = runCatching {
            client.newCall(Request.Builder().url("https://nonexistent.invalid.apptrace.test/ping").build()).execute()
        }
        assertTrue(result.isFailure)
        assertEquals("No internet connection", logs.logs.value.first().error)
    }

    @Test
    fun mockRuleRepositorySupportsFullCrudAndMatching() {
        val repo = InMemoryMockRuleRepository()
        val rule = MockRule(id = "m1", method = "GET", pathPattern = "/users", statusCode = 200, enabled = true)
        repo.add(rule)
        assertEquals("m1", repo.findMatch("GET", "https://api.example.com/v1/users")?.id)

        // Edit existing rule
        repo.add(rule.copy(statusCode = 404))
        assertEquals(1, repo.rules.value.size)
        assertEquals(404, repo.rules.value.first().statusCode)

        // Toggle off disables matching
        repo.toggle("m1")
        assertEquals(null, repo.findMatch("GET", "https://api.example.com/v1/users"))

        repo.remove("m1")
        assertTrue(repo.rules.value.isEmpty())
    }

    @Test
    fun mockRuleRepositoryPrefersSpecificMultipartRuleOverCatchAll() {
        val repo = InMemoryMockRuleRepository()
        val specific = MockRule(
            id = "mp-avatar",
            method = "POST",
            pathPattern = "/upload",
            statusCode = 201,
            multipartFieldPattern = "avatar",
            multipartFilenamePattern = ".png",
        )
        val catchAll = MockRule(
            id = "mp-any",
            method = "POST",
            pathPattern = "/upload",
            statusCode = 200,
        )
        repo.add(specific)
        // Added later so it sits ahead of `specific` in newest-first order
        repo.add(catchAll)

        val pngParts = listOf(
            MultipartPartMetadata(
                fieldName = "avatar",
                filename = "me.png",
                contentType = "image/png",
            ),
        )
        val jpgParts = listOf(
            MultipartPartMetadata(
                fieldName = "doc",
                filename = "notes.pdf",
                contentType = "application/pdf",
            ),
        )

        assertEquals("mp-avatar", repo.findMatch("POST", "https://api.example.com/upload", pngParts)?.id)
        assertEquals("mp-any", repo.findMatch("POST", "https://api.example.com/upload", jpgParts)?.id)
    }

    @Test
    fun mockRuleRepositoryDeduplicatesIdenticalContentAndAllowsVariants() {
        val repo = InMemoryMockRuleRepository()
        val first = MockRule(
            id = "m1",
            method = "POST",
            pathPattern = "/login",
            statusCode = 200,
            delayMs = 0L,
            responseBody = """{"ok":true,"token":"abc"}""",
            responseHeaders = mapOf("Content-Type" to "application/json"),
            enabled = true,
        )
        repo.add(first)
        assertEquals(1, repo.rules.value.size)

        // Adding identical config with a different ID reuses the existing rule ID and stays single
        repo.add(
            first.copy(
                id = "m2",
                pathPattern = "/login/",
                responseBody = "{\n  \"token\": \"abc\",\n  \"ok\": true\n}",
                responseHeaders = mapOf("content-type" to "application/json"),
                enabled = false,
            ),
        )
        assertEquals(1, repo.rules.value.size)
        assertEquals("m1", repo.rules.value.first().id)
        assertFalse(repo.rules.value.first().enabled)

        // Different status code for the same endpoint is still allowed
        repo.add(first.copy(id = "m3", statusCode = 401, responseBody = """{"error":"unauthorized"}"""))
        assertEquals(2, repo.rules.value.size)
    }

    @Test
    fun repositoriesRespectMaxCapacityAndClear() {
        val logs = InMemoryNetworkLogRepository(maxLogs = 2)
        repeat(3) { i ->
            logs.add(NetworkLog(id = "l$i", method = "GET", url = "https://a.test/$i", requestTimeMillis = i.toLong()))
        }
        assertEquals(2, logs.logs.value.size)
        assertEquals("l2", logs.logs.value.first().id)
        logs.clear()
        assertTrue(logs.logs.value.isEmpty())

        val events = InMemoryTraceEventRepository(maxEvents = 2)
        repeat(3) { i ->
            events.add(TraceEvent(id = "e$i", type = TraceEventType.EVENT, title = "ev$i", timestampMillis = i.toLong()))
        }
        assertEquals(2, events.events.value.size)
        assertEquals("e2", events.events.value.first().id)
        events.clear()
        assertTrue(events.events.value.isEmpty())

        val settings = InMemorySettingsRepository()
        assertEquals(false, settings.settings.value.autoCloseBubbleOnTaskRemoved)
        assertEquals(false, settings.settings.value.groupHttpItemsEnabled)
        assertEquals(false, settings.settings.value.groupEventItemsEnabled)
        assertEquals(false, settings.settings.value.groupCrashItemsEnabled)
        assertEquals(false, settings.settings.value.groupAnrItemsEnabled)
        assertEquals(true, settings.settings.value.groupMockItemsEnabled)
        assertEquals(false, settings.settings.value.groupLifecycleItemsEnabled)
        assertEquals(false, settings.settings.value.groupRecompositionItemsEnabled)
        assertEquals(false, settings.settings.value.groupLeaksItemsEnabled)
        assertEquals(false, settings.settings.value.groupLogcatItemsEnabled)
        assertEquals(AppTraceConstants.DEFAULT_INTERFACE_ID, settings.settings.value.interfaceId)
        settings.update {
            it.copy(
                confirmBeforeClear = false,
                floatingBubbleEnabled = false,
                autoCloseBubbleOnTaskRemoved = true,
                groupHttpItemsEnabled = true,
                groupEventItemsEnabled = true,
                groupCrashItemsEnabled = true,
                groupAnrItemsEnabled = true,
                groupMockItemsEnabled = false,
                groupLifecycleItemsEnabled = true,
                groupRecompositionItemsEnabled = true,
                groupLeaksItemsEnabled = true,
                groupLogcatItemsEnabled = true,
                interfaceId = "simple",
            )
        }
        assertEquals(false, settings.settings.value.confirmBeforeClear)
        assertEquals(false, settings.settings.value.floatingBubbleEnabled)
        assertEquals(true, settings.settings.value.autoCloseBubbleOnTaskRemoved)
        assertEquals(true, settings.settings.value.groupHttpItemsEnabled)
        assertEquals(true, settings.settings.value.groupEventItemsEnabled)
        assertEquals(true, settings.settings.value.groupCrashItemsEnabled)
        assertEquals(true, settings.settings.value.groupAnrItemsEnabled)
        assertEquals(false, settings.settings.value.groupMockItemsEnabled)
        assertEquals(true, settings.settings.value.groupLifecycleItemsEnabled)
        assertEquals(true, settings.settings.value.groupRecompositionItemsEnabled)
        assertEquals(true, settings.settings.value.groupLeaksItemsEnabled)
        assertEquals(true, settings.settings.value.groupLogcatItemsEnabled)
        assertEquals("simple", settings.settings.value.interfaceId)
    }

    @Test
    fun harFormatterExportsProtocolQueryStringAndQaSummary() {
        val log = NetworkLog(
            id = "h1",
            method = "GET",
            url = "https://api.example.com/v1/items?page=2&sort=asc",
            requestTimeMillis = 1_700_000_000_000L,
            durationMs = 321L,
            statusCode = 406,
            statusMessage = "Not Acceptable",
            protocol = "h2",
            contentType = "application/json",
            error = null,
        )
        val har = HarFormatter.toHar(listOf(log))
        assertTrue(har.contains(""""httpVersion": "HTTP/2.0""""))
        assertTrue(har.contains(""""name": "page""""))
        assertTrue(har.contains(""""value": "2""""))

        val summary = HarFormatter.toQaSummary(listOf(log), emptyList())
        assertTrue(summary.contains("406"))
        assertTrue(summary.contains("321ms"))
        assertTrue(summary.contains("Not Acceptable"))
    }

    @Test
    fun harFormatterRedactsSensitiveHeadersAndQueryParamsWhenExporting() {
        val log = NetworkLog(
            id = "h2",
            method = "POST",
            url = "https://api.example.com/login?token=secret123&user=admin",
            requestTimeMillis = 1_700_000_000_000L,
            requestHeaders = mapOf("Authorization" to "Bearer secretToken", "User-Agent" to "AppTraceTest"),
            statusCode = 200,
        )
        val har = HarFormatter.toHar(listOf(log), config = AppTraceConfig())
        assertTrue("Sensitive query param 'token' must be redacted in HAR export", har.contains("token=••••••"))
        assertTrue("Sensitive header 'Authorization' must be redacted in HAR export", har.contains("••••••"))
        assertFalse("Raw token value must not be present in HAR export", har.contains("secret123"))
        assertFalse("Raw header token value must not be present in HAR export", har.contains("secretToken"))
    }

    @Test
    fun networkLogPersistenceStoresBodiesSeparatelyAndHydratesLazily() = runBlocking {
        val dir = Files.createTempDirectory("apptrace-body-store-test").toFile()
        try {
            val indexFile = File(dir, "network_logs.json")
            val bodyDir = File(dir, "network_bodies")
            val log = NetworkLog(
                id = "log-1",
                method = "POST",
                url = "https://api.example.com/demo/large",
                requestTimeMillis = 1000L,
                statusCode = 200,
                requestBody = """{"request":"big-payload"}""",
                responseBody = """{"response":"huge-catalog"}""",
                requestSizeBytes = 25L,
                responseSizeBytes = 27L,
            )

            val writerRepo = InMemoryNetworkLogRepository(storageFile = indexFile)
            writerRepo.add(log)

            // Wait for debounced async index write + body writes.
            val deadline = System.currentTimeMillis() + 3_000L
            while ((!indexFile.exists() || !File(bodyDir, "log-1.res").exists()) &&
                System.currentTimeMillis() < deadline
            ) {
                Thread.sleep(25L)
            }

            assertTrue("index file should exist", indexFile.exists())
            assertTrue("request body file should exist", File(bodyDir, "log-1.req").exists())
            assertTrue("response body file should exist", File(bodyDir, "log-1.res").exists())
            val indexJson = indexFile.readText()
            assertFalse("index must not inline request body", indexJson.contains("big-payload"))
            assertFalse("index must not inline response body", indexJson.contains("huge-catalog"))

            // Reload into a fresh repository — metadata loads without inline bodies.
            val readerRepo = InMemoryNetworkLogRepository(storageFile = indexFile)
            val loadDeadline = System.currentTimeMillis() + 3_000L
            while (readerRepo.logs.value.isEmpty() && System.currentTimeMillis() < loadDeadline) {
                Thread.sleep(25L)
            }

            val loaded = readerRepo.logs.value.single()
            assertNull(loaded.requestBody)
            assertNull(loaded.responseBody)

            val hydrated = readerRepo.loadBodies(loaded)
            assertEquals("""{"request":"big-payload"}""", hydrated.requestBody)
            assertEquals("""{"response":"huge-catalog"}""", hydrated.responseBody)

            // Deleting removes the separate body files as well.
            readerRepo.removeByIds(setOf("log-1"))
            val delDeadline = System.currentTimeMillis() + 3_000L
            while (File(bodyDir, "log-1.res").exists() && System.currentTimeMillis() < delDeadline) {
                Thread.sleep(25L)
            }
            assertFalse(File(bodyDir, "log-1.req").exists())
            assertFalse(File(bodyDir, "log-1.res").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun appTraceCryptoRoundTripOverwriteAndLegacyPlaintextWork() {
        val dir = Files.createTempDirectory("apptrace-crypto-test").toFile()
        try {
            val file = File(dir, "payload.txt")
            val unicodePayload = "line1\nবাংলা টেক্সট\n{\"ok\":true}"
            AppTraceCrypto.writeTextEncryptedAtomically(file, unicodePayload)
            assertEquals(unicodePayload, AppTraceCrypto.readTextDecrypted(file))
            assertFalse("temp file must be cleaned up", File(dir, "payload.txt.tmp").exists())

            val updatedPayload = "overwritten-content"
            AppTraceCrypto.writeTextEncryptedAtomically(file, updatedPayload)
            assertEquals(updatedPayload, AppTraceCrypto.readTextDecrypted(file))

            // Legacy plaintext file without ATENC1 magic header reads transparently.
            val legacyFile = File(dir, "legacy.json")
            legacyFile.writeText("""[{"id":"legacy"}]""", Charsets.UTF_8)
            assertEquals("""[{"id":"legacy"}]""", AppTraceCrypto.readTextDecrypted(legacyFile))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun appTraceCryptoUsesProviderGeneratedIvForAesGcmRoundTrip() {
        val keyGenerator = KeyGenerator.getInstance("AES").apply { init(256) }
        val key = keyGenerator.generateKey()
        val payload = "secret-token-বাংলা-123"
        val plainBytes = payload.toByteArray(Charsets.UTF_8)

        val first = AppTraceCrypto.encryptWithKey(key = key, plainBytes = plainBytes)
        val second = AppTraceCrypto.encryptWithKey(key = key, plainBytes = plainBytes)

        assertEquals("ATENC1", String(first.copyOfRange(0, 6), Charsets.US_ASCII))
        assertFalse("Each encryption must generate a fresh random IV", first.contentEquals(second))
        assertEquals(payload, AppTraceCrypto.decryptWithKey(key = key, raw = first))
        assertEquals(payload, AppTraceCrypto.decryptWithKey(key = key, raw = second))
        assertEquals("", AppTraceCrypto.decryptWithKey(key = key, raw = first.copyOfRange(0, 12)))
    }

    @Test
    fun appTraceJsonStoreRoundTripAndCorruptResilience() {
        val dir = Files.createTempDirectory("apptrace-json-store-test").toFile()
        try {
            val file = File(dir, "mocks.json")
            val rules = listOf(
                MockRule(id = "r1", method = "GET", pathPattern = "/v1/ping", statusCode = 200, responseBody = "pong"),
            )
            AppTraceJsonStore.writeList(file, MockRule.serializer(), rules)
            assertEquals(rules, AppTraceJsonStore.readList(file, MockRule.serializer()))

            // Corrupt JSON returns emptyList instead of throwing.
            file.writeText("{not valid json", Charsets.UTF_8)
            assertTrue(AppTraceJsonStore.readList(file, MockRule.serializer()).isEmpty())

            // Missing file returns emptyList.
            assertTrue(AppTraceJsonStore.readList(File(dir, "missing.json"), MockRule.serializer()).isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun networkBodyStoreStripAndClearAllWork() {
        val dir = Files.createTempDirectory("apptrace-bodystore-ops-test").toFile()
        try {
            val bodyDir = File(dir, "network_bodies")
            val log = NetworkLog(
                id = "a/b:c",
                method = "POST",
                url = "https://api.example.com/upload",
                requestTimeMillis = 1_000L,
                requestBody = "req-body",
                responseBody = "res-body",
            )
            NetworkBodyStore.writeBodies(bodyDir, log)
            assertEquals("req-body", NetworkBodyStore.readBody(bodyDir, log.id, isRequest = true))
            assertEquals("res-body", NetworkBodyStore.readBody(bodyDir, log.id, isRequest = false))

            val stripped = NetworkBodyStore.stripBodies(log)
            assertNull(stripped.requestBody)
            assertNull(stripped.responseBody)

            NetworkBodyStore.clearAll(bodyDir)
            assertNull(NetworkBodyStore.readBody(bodyDir, log.id, isRequest = true))
            assertNull(NetworkBodyStore.readBody(bodyDir, log.id, isRequest = false))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun detachPersistenceDetachesRepositoryAndPreventsFileRecreation() = runBlocking {
        val dir = Files.createTempDirectory("apptrace-detach-test").toFile()
        try {
            val file = File(dir, "network_logs.json")
            val repo = InMemoryNetworkLogRepository(storageFile = file)
            repo.add(NetworkLog(id = "l1", method = "GET", url = "https://example.com", requestTimeMillis = 100L))
            
            val deadline = System.currentTimeMillis() + 3000L
            while (!file.exists() && System.currentTimeMillis() < deadline) {
                Thread.sleep(25L)
            }
            assertTrue(file.exists())

            // Detach persistence and delete file
            repo.detachPersistence()
            file.delete()
            assertFalse(file.exists())

            // Add new log — file should NOT be recreated
            repo.add(NetworkLog(id = "l2", method = "POST", url = "https://example.com/2", requestTimeMillis = 200L))
            Thread.sleep(300L)
            assertFalse("File must not be recreated after persistence is detached", file.exists())
            assertEquals(2, repo.logs.value.size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun concurrentEventWritesAreThreadSafe() = runBlocking {
        val dir = Files.createTempDirectory("apptrace-concurrent-test").toFile()
        try {
            val file = File(dir, "trace_events.json")
            val repo = InMemoryTraceEventRepository(storageFile = file)

            val threads = (1..10).map { threadId ->
                Thread {
                    repeat(20) { i ->
                        repo.add(
                            TraceEvent(
                                id = "e-$threadId-$i",
                                type = TraceEventType.EVENT,
                                title = "Event $threadId-$i",
                                timestampMillis = System.currentTimeMillis(),
                            ),
                        )
                    }
                }
            }
            threads.forEach { it.start() }
            threads.forEach { it.join() }

            assertEquals(200, repo.events.value.size)
            
            repo.detachPersistence()
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun highVolumeStressTestDoesNotOomOrStall() = runBlocking {
        val repo = InMemoryNetworkLogRepository(maxLogs = 100)
        val start = System.currentTimeMillis()
        repeat(5_000) { i ->
            repo.add(
                NetworkLog(
                    id = "stress-$i",
                    method = "GET",
                    url = "https://api.example.com/item/$i",
                    requestTimeMillis = System.currentTimeMillis(),
                ),
            )
        }
        val elapsed = System.currentTimeMillis() - start
        assertEquals(100, repo.logs.value.size)
        assertTrue("5000 event additions should complete fast (< 2 seconds)", elapsed < 2000L)
    }

    @Test
    fun networkLogAttachPersistencePrunesExpiredLogsAndBodiesOnDiskLoad() = runBlocking {
        val dir = Files.createTempDirectory("apptrace-log-retention-test").toFile()
        try {
            val file = File(dir, "network_logs.json")
            val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
            val now = System.currentTimeMillis()
            val oldLog = NetworkLog(
                id = "old-log",
                method = "GET",
                url = "https://api.example.com/old",
                requestTimeMillis = now - 600_000L,
                responseBody = "old-body",
            )
            val freshLog = NetworkLog(
                id = "fresh-log",
                method = "GET",
                url = "https://api.example.com/fresh",
                requestTimeMillis = now - 10_000L,
                responseBody = "fresh-body",
            )
            NetworkBodyStore.writeBodies(dir = bodyDir, log = oldLog)
            NetworkBodyStore.writeBodies(dir = bodyDir, log = freshLog)
            AppTraceJsonStore.writeList(
                file = file,
                serializer = NetworkLog.serializer(),
                items = listOf(NetworkBodyStore.stripBodies(oldLog), NetworkBodyStore.stripBodies(freshLog)),
            )

            val repo = InMemoryNetworkLogRepository()
            repo.retentionCutoffProvider = { now - 60_000L }
            repo.attachPersistence(file = file)
            var waited = 0L
            while (!repo.isLoaded.value && waited < 2_000L) {
                Thread.sleep(20L)
                waited += 20L
            }

            assertTrue(repo.isLoaded.value)
            assertEquals(listOf("fresh-log"), repo.logs.value.map { it.id })
            val persisted = AppTraceJsonStore.readList(file = file, serializer = NetworkLog.serializer())
            assertEquals(listOf("fresh-log"), persisted.map { it.id })
            assertEquals(null, NetworkBodyStore.readBody(dir = bodyDir, id = "old-log", isRequest = false))
            assertEquals("fresh-body", NetworkBodyStore.readBody(dir = bodyDir, id = "fresh-log", isRequest = false))
            repo.detachPersistence()
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun networkLogAddPrunesExpiredInMemoryLogs() {
        val now = System.currentTimeMillis()
        var cutoff = now - 600_000L
        val repo = InMemoryNetworkLogRepository()
        repo.retentionCutoffProvider = { cutoff }

        repo.add(NetworkLog(id = "old", method = "GET", url = "https://api.example.com/old", requestTimeMillis = now - 120_000L))
        assertEquals(1, repo.logs.value.size)

        // Tighten retention window to 1 minute; next add prunes expired entry immediately.
        cutoff = now - 60_000L
        repo.add(NetworkLog(id = "fresh", method = "GET", url = "https://api.example.com/fresh", requestTimeMillis = now))
        assertEquals(listOf("fresh"), repo.logs.value.map { it.id })
    }

    @Test
    fun traceEventAttachPersistencePrunesExpiredEventsOnDiskLoad() = runBlocking {
        val dir = Files.createTempDirectory("apptrace-event-retention-test").toFile()
        try {
            val file = File(dir, "trace_events.json")
            val now = System.currentTimeMillis()
            val oldEvent = TraceEvent(
                id = "old-evt",
                type = TraceEventType.EVENT,
                title = "Old event",
                timestampMillis = now - 600_000L,
            )
            val freshEvent = TraceEvent(
                id = "fresh-evt",
                type = TraceEventType.CRASH,
                title = "Fresh crash",
                timestampMillis = now - 10_000L,
            )
            AppTraceJsonStore.writeList(
                file = file,
                serializer = TraceEvent.serializer(),
                items = listOf(oldEvent, freshEvent),
            )

            val repo = InMemoryTraceEventRepository()
            repo.retentionCutoffProvider = { now - 60_000L }
            repo.attachPersistence(file = file)
            var waited = 0L
            while (!repo.isLoaded.value && waited < 2_000L) {
                Thread.sleep(20L)
                waited += 20L
            }

            assertTrue(repo.isLoaded.value)
            assertEquals(listOf("fresh-evt"), repo.events.value.map { it.id })
            val persisted = AppTraceJsonStore.readList(file = file, serializer = TraceEvent.serializer())
            assertEquals(listOf("fresh-evt"), persisted.map { it.id })
            repo.detachPersistence()
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun traceEventAddPrunesExpiredInMemoryEvents() {
        val now = System.currentTimeMillis()
        var cutoff = now - 600_000L
        val repo = InMemoryTraceEventRepository()
        repo.retentionCutoffProvider = { cutoff }

        repo.add(TraceEvent(id = "old", type = TraceEventType.EVENT, title = "Old", timestampMillis = now - 120_000L))
        assertEquals(1, repo.events.value.size)

        cutoff = now - 60_000L
        repo.add(TraceEvent(id = "fresh", type = TraceEventType.EVENT, title = "Fresh", timestampMillis = now))
        assertEquals(listOf("fresh"), repo.events.value.map { it.id })
    }

    @Test
    fun networkLogFlushSyncPersistsDebouncedLogsImmediately() {
        val dir = Files.createTempDirectory("apptrace-net-flush-test").toFile()
        try {
            val file = File(dir, "network_logs.json")
            val now = System.currentTimeMillis()
            val repo = InMemoryNetworkLogRepository(storageFile = file)
            var waited = 0L
            while (!repo.isLoaded.value && waited < 2_000L) {
                Thread.sleep(10L)
                waited += 10L
            }

            repo.add(
                NetworkLog(
                    id = "log-1",
                    method = "GET",
                    url = "https://api.example.com/1",
                    statusCode = 200,
                    requestTimeMillis = now - 200L,
                ),
            )
            // Rapid second write hits the 250ms debounce window.
            repo.add(
                NetworkLog(
                    id = "log-2",
                    method = "POST",
                    url = "https://api.example.com/2",
                    statusCode = 500,
                    requestTimeMillis = now,
                ),
            )
            repo.flushSync()

            val persisted = AppTraceJsonStore.readList(file = file, serializer = NetworkLog.serializer())
            assertEquals(listOf("log-2", "log-1"), persisted.map { it.id })
            repo.detachPersistence()
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun networkLogDoesNotOverwriteDiskHistoryWhenAddRunsBeforeInitialLoad() {
        val dir = Files.createTempDirectory("apptrace-net-race-test").toFile()
        try {
            val file = File(dir, "network_logs.json")
            val now = System.currentTimeMillis()
            AppTraceJsonStore.writeList(
                file = file,
                serializer = NetworkLog.serializer(),
                items = listOf(
                    NetworkLog(
                        id = "pre-crash-log",
                        method = "GET",
                        url = "https://api.example.com/before-crash",
                        statusCode = 200,
                        requestTimeMillis = now - 5_000L,
                    ),
                ),
            )

            val repo = InMemoryNetworkLogRepository()
            repo.attachPersistence(file = file)
            repo.add(
                NetworkLog(
                    id = "startup-log",
                    method = "GET",
                    url = "https://api.example.com/startup",
                    statusCode = 200,
                    requestTimeMillis = now,
                ),
            )
            repo.flushSync()

            var waited = 0L
            while (!repo.isLoaded.value && waited < 2_000L) {
                Thread.sleep(10L)
                waited += 10L
            }

            assertEquals(setOf("startup-log", "pre-crash-log"), repo.logs.value.map { it.id }.toSet())
            val persisted = AppTraceJsonStore.readList(file = file, serializer = NetworkLog.serializer())
            assertEquals(setOf("startup-log", "pre-crash-log"), persisted.map { it.id }.toSet())
            repo.detachPersistence()
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun traceEventEarlyCrashPreservesPreviousDiskEvents() {
        val dir = Files.createTempDirectory("apptrace-evt-race-test").toFile()
        try {
            val file = File(dir, "trace_events.json")
            val now = System.currentTimeMillis()
            AppTraceJsonStore.writeList(
                file = file,
                serializer = TraceEvent.serializer(),
                items = listOf(
                    TraceEvent(
                        id = "prior-event",
                        type = TraceEventType.EVENT,
                        title = "CheckoutOpened",
                        timestampMillis = now - 5_000L,
                    ),
                ),
            )

            val repo = InMemoryTraceEventRepository()
            repo.attachPersistence(file = file)
            repo.add(
                TraceEvent(
                    id = "startup-crash",
                    type = TraceEventType.CRASH,
                    title = "IllegalStateException",
                    timestampMillis = now,
                ),
            )

            val persisted = AppTraceJsonStore.readList(file = file, serializer = TraceEvent.serializer())
            assertEquals(setOf("startup-crash", "prior-event"), persisted.map { it.id }.toSet())
            repo.detachPersistence()
        } finally {
            dir.deleteRecursively()
        }
    }
}
