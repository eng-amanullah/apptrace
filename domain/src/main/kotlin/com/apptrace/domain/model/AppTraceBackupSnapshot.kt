package com.apptrace.domain.model

import com.apptrace.core.common.constants.AppTraceConstants
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

/**
 * Versioned JSON snapshot stored in a user-selected folder via Storage Access Framework
 * so App Trace data can be restored after `App Info → Clear Data`.
 *
 * Stored as plain UTF-8 JSON (not Android Keystore encrypted) because Android wipes
 * Keystore keys along with app data. Sensitive headers are masked when
 * [AppTraceSettings.redactSensitiveHeaders] is enabled.
 */
@Serializable
data class AppTraceBackupSnapshot(
    val version: Int = AppTraceConstants.EXTERNAL_BACKUP_VERSION,
    val packageName: String = "",
    val createdAtMillis: Long = 0L,
    val networkLogs: List<NetworkLog> = emptyList(),
    val traceEvents: List<TraceEvent> = emptyList(),
    val dbTables: List<DbTable> = emptyList(),
    val mockRules: List<MockRule> = emptyList(),
    val seenItemIds: Set<String> = emptySet(),
    val settings: AppTraceSettings? = null,
)

/**
 * Encodes and decodes [AppTraceBackupSnapshot] JSON payloads with optional header redaction.
 */
object AppTraceBackupCodec {
    private val safeNameRegex = Regex(pattern = "[^a-zA-Z0-9._-]")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Returns a deterministic backup filename scoped to the host [packageName]. */
    fun backupFileName(packageName: String): String {
        val cleaned = packageName.trim()
            .replace(regex = safeNameRegex, replacement = "_")
            .trim('_')
            .ifEmpty { "app" }
        return "${AppTraceConstants.EXTERNAL_BACKUP_FILE_PREFIX}${cleaned}${AppTraceConstants.EXTERNAL_BACKUP_FILE_SUFFIX}"
    }

    private const val MAX_BACKUP_BODY_CHARS = 50_000

    /** Serializes [snapshot] to JSON, redacting sensitive HTTP headers and truncating large bodies. */
    fun encode(
        snapshot: AppTraceBackupSnapshot,
        redactSensitiveHeaders: Boolean,
        extraRedactedHeaders: Set<String> = emptySet(),
    ): String {
        val keysToRedact = if (redactSensitiveHeaders) {
            (AppTraceConstants.DEFAULT_REDACTED_HEADERS + extraRedactedHeaders)
                .map { it.trim().lowercase(locale = Locale.US) }
                .filter { it.isNotEmpty() }
                .toSet()
        } else null

        val sanitizedLogs = snapshot.networkLogs.map { log ->
            val reqH = if (keysToRedact != null) redactHeaders(headers = log.requestHeaders, keysToRedact = keysToRedact) else log.requestHeaders
            val resH = if (keysToRedact != null) redactHeaders(headers = log.responseHeaders, keysToRedact = keysToRedact) else log.responseHeaders
            val reqB = log.requestBody?.let { truncateBodyForBackup(body = it) }
            val resB = log.responseBody?.let { truncateBodyForBackup(body = it) }
            log.copy(
                requestHeaders = reqH,
                responseHeaders = resH,
                requestBody = reqB,
                responseBody = resB,
            )
        }
        return json.encodeToString(
            serializer = AppTraceBackupSnapshot.serializer(),
            value = snapshot.copy(networkLogs = sanitizedLogs),
        )
    }

    private fun truncateBodyForBackup(body: String): String {
        if (body.length <= MAX_BACKUP_BODY_CHARS) return body
        return body.take(n = MAX_BACKUP_BODY_CHARS) + "\n... [Truncated for Backup]"
    }

    /** Parses [rawJson] into a supported [AppTraceBackupSnapshot], or returns `null` if invalid. */
    fun decode(rawJson: String): AppTraceBackupSnapshot? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val parsed = json.decodeFromString(
                deserializer = AppTraceBackupSnapshot.serializer(),
                string = rawJson,
            )
            if (parsed.version !in 1..AppTraceConstants.EXTERNAL_BACKUP_VERSION) {
                null
            } else {
                parsed
            }
        }.getOrNull()
    }

    /** Counts total restorable items represented by [snapshot]. */
    fun totalItemCount(snapshot: AppTraceBackupSnapshot): Int =
        snapshot.networkLogs.size +
            snapshot.traceEvents.size +
            snapshot.dbTables.size +
            snapshot.mockRules.size

    private fun redactHeaders(
        headers: Map<String, String>,
        keysToRedact: Set<String>,
    ): Map<String, String> = headers.mapValues { (key, value) ->
        if (key.trim().lowercase(locale = Locale.US) in keysToRedact) {
            AppTraceConstants.REDACTED_PLACEHOLDER
        } else {
            value
        }
    }
}
