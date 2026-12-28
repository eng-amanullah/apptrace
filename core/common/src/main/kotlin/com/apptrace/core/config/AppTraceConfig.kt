package com.apptrace.core.config

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.redactJsonFields
import com.apptrace.core.common.extensions.redactKeysCaseInsensitive
import com.apptrace.core.common.extensions.redactQueryParams
import com.apptrace.core.common.extensions.truncateWithNotice

/**
 * Runtime configuration for AppTrace inspection, redaction, and alert behavior.
 */
data class AppTraceConfig(
    val enabled: Boolean = true,
    val maxLogs: Int = AppTraceConstants.DEFAULT_MAX_LOGS,
    val maxBodyLength: Int = AppTraceConstants.DEFAULT_MAX_BODY_LENGTH,
    val anrThresholdMs: Long = AppTraceConstants.DEFAULT_ANR_THRESHOLD_MS,
    val vibrateOnCrashOrAnr: Boolean = true,
    val redactedHeaders: Set<String> = AppTraceConstants.DEFAULT_REDACTED_HEADERS,
    val redactedQueryParams: Set<String> = AppTraceConstants.DEFAULT_REDACTED_QUERY_PARAMS,
    val redactedJsonFields: Set<String> = AppTraceConstants.DEFAULT_REDACTED_JSON_FIELDS,
    /** Optional explicit domain list; leave empty to auto-detect from captured traffic. */
    val appDomains: Set<String> = emptySet(),
    /** Persist only mock rules across restarts. */
    val persistMockRules: Boolean = true,
    /** Persist logs/events/db snapshots to internal storage so crashes & restarts keep history. */
    val persistCapturedData: Boolean = true,
    /** Auto-request POST_NOTIFICATIONS on first resumed host activity (Android 13+). */
    val autoRequestNotificationPermission: Boolean = true,
    @Deprecated(
        message = "Use appDomains for optional manual overrides, or leave empty for auto-detection.",
        replaceWith = ReplaceWith(expression = "appDomains"),
    )
    val appDomain: String = "",
) {
    /** Returns a copy of [headers] with sensitive keys masked case-insensitively. */
    fun sanitizeHeaders(headers: Map<String, String>): Map<String, String> =
        headers.redactKeysCaseInsensitive(keysToRedact = redactedHeaders)

    /** Returns a copy of [url] with sensitive query parameters masked. */
    fun sanitizeUrl(url: String): String =
        url.redactQueryParams(keysToRedact = redactedQueryParams)

    /** Truncates [body] cleanly if it exceeds [maxBodyLength] and redacts sensitive JSON fields. */
    fun sanitizeBody(body: String?): String? =
        body?.redactJsonFields(fieldsToRedact = redactedJsonFields)
            ?.truncateWithNotice(maxLength = maxBodyLength)
}
