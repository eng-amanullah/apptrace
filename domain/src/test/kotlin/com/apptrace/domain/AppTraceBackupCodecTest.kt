package com.apptrace.domain

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.model.AppTraceBackupCodec
import com.apptrace.domain.model.AppTraceBackupSnapshot
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTraceBackupCodecTest {

    @Test
    fun externalBackupDefaultsToDisabled() {
        val settings = AppTraceSettings()
        assertFalse(settings.externalBackupEnabled)
        assertEquals("", settings.externalBackupTreeUri)
        assertEquals(0L, settings.lastBackupTimestampMillis)
    }

    @Test
    fun backupFileNameSanitizesPackageName() {
        assertEquals(
            "AppTrace_com.example.app_backup.json",
            AppTraceBackupCodec.backupFileName(packageName = "com.example.app"),
        )
        assertEquals(
            "AppTrace_com_example_debug_backup.json",
            AppTraceBackupCodec.backupFileName(packageName = "com/example:debug"),
        )
        assertEquals(
            "AppTrace_app_backup.json",
            AppTraceBackupCodec.backupFileName(packageName = "   "),
        )
    }

    @Test
    fun encodeAndDecodeRoundTripPreservesSnapshot() {
        val snapshot = AppTraceBackupSnapshot(
            packageName = "com.apptrace.sample",
            createdAtMillis = 1_700_000_000_000L,
            networkLogs = listOf(
                NetworkLog(
                    id = "log-1",
                    method = "GET",
                    url = "https://api.example.com/users",
                    statusCode = 200,
                    durationMs = 120L,
                    requestTimeMillis = 1_700_000_000_000L,
                    requestHeaders = mapOf("Accept" to "application/json"),
                    responseHeaders = mapOf("Content-Type" to "application/json"),
                    requestBody = null,
                    responseBody = """{"ok":true}""",
                ),
            ),
            traceEvents = listOf(
                TraceEvent(
                    id = "ev-1",
                    type = TraceEventType.EVENT,
                    title = "opened",
                    subtitle = "home",
                    meta = "Analytics",
                    timestampMillis = 1_700_000_000_001L,
                ),
            ),
            dbTables = listOf(
                DbTable(
                    name = "users",
                    type = DbStoreType.SQLITE,
                    columns = listOf("id"),
                    rows = listOf(mapOf("id" to "1")),
                    updatedAtMillis = 1_700_000_000_002L,
                ),
            ),
            mockRules = listOf(
                MockRule(
                    id = "mock-1",
                    method = "GET",
                    pathPattern = "/users",
                    statusCode = 200,
                    responseBody = "[]",
                ),
            ),
            seenItemIds = setOf("log_log-1", "ev_ev-1"),
            settings = AppTraceSettings(externalBackupEnabled = true, compactFeedEnabled = true),
        )

        val encoded = AppTraceBackupCodec.encode(snapshot = snapshot, redactSensitiveHeaders = false)
        val decoded = AppTraceBackupCodec.decode(rawJson = encoded)

        assertNotNull(decoded)
        assertEquals(snapshot, decoded)
        assertEquals(4, AppTraceBackupCodec.totalItemCount(snapshot = decoded!!))
    }

    @Test
    fun encodeRedactsSensitiveHeadersWhenEnabled() {
        val snapshot = AppTraceBackupSnapshot(
            networkLogs = listOf(
                NetworkLog(
                    id = "log-1",
                    method = "POST",
                    url = "https://api.example.com/login",
                    statusCode = 200,
                    durationMs = 80L,
                    requestTimeMillis = 1_700_000_000_000L,
                    requestHeaders = mapOf(
                        "Authorization" to "Bearer secret-token",
                        "X-Custom-Secret" to "top-secret",
                        "Content-Type" to "application/json",
                    ),
                    responseHeaders = mapOf(
                        "Set-Cookie" to "sid=abc123",
                        "X-Trace-Id" to "trace-99",
                    ),
                ),
            ),
        )

        val redactedJson = AppTraceBackupCodec.encode(
            snapshot = snapshot,
            redactSensitiveHeaders = true,
            extraRedactedHeaders = setOf("x-custom-secret"),
        )
        val redacted = AppTraceBackupCodec.decode(rawJson = redactedJson)!!
        val log = redacted.networkLogs.single()

        assertEquals(AppTraceConstants.REDACTED_PLACEHOLDER, log.requestHeaders["Authorization"])
        assertEquals(AppTraceConstants.REDACTED_PLACEHOLDER, log.requestHeaders["X-Custom-Secret"])
        assertEquals("application/json", log.requestHeaders["Content-Type"])
        assertEquals(AppTraceConstants.REDACTED_PLACEHOLDER, log.responseHeaders["Set-Cookie"])
        assertEquals("trace-99", log.responseHeaders["X-Trace-Id"])

        val rawJson = AppTraceBackupCodec.encode(
            snapshot = snapshot,
            redactSensitiveHeaders = false,
            extraRedactedHeaders = setOf("x-custom-secret"),
        )
        val raw = AppTraceBackupCodec.decode(rawJson = rawJson)!!.networkLogs.single()
        assertEquals("Bearer secret-token", raw.requestHeaders["Authorization"])
        assertEquals("sid=abc123", raw.responseHeaders["Set-Cookie"])
    }

    @Test
    fun decodeRejectsBlankCorruptAndUnsupportedVersions() {
        assertNull(AppTraceBackupCodec.decode(rawJson = ""))
        assertNull(AppTraceBackupCodec.decode(rawJson = "   "))
        assertNull(AppTraceBackupCodec.decode(rawJson = "{not-valid-json"))
        assertNull(AppTraceBackupCodec.decode(rawJson = """{"version":0}"""))
        assertNull(
            AppTraceBackupCodec.decode(
                rawJson = """{"version":${AppTraceConstants.EXTERNAL_BACKUP_VERSION + 1}}""",
            ),
        )
        assertTrue(AppTraceBackupCodec.decode(rawJson = """{"version":1}""") != null)
    }
}
