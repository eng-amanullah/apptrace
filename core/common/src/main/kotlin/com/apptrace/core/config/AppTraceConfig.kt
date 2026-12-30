package com.apptrace.core.config

import com.apptrace.core.common.constants.AppTraceConstants
import java.util.Locale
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
    /** Auto-request POST_NOTIFICATIONS on first resumed host activity (Android 13+). Defaults to false for privacy. */
    val autoRequestNotificationPermission: Boolean = false,
    /** Auto-capture analytics SDK events (Firebase, Mixpanel, etc.) in debug builds. Set false to opt out. */
    val analyticsAutoCaptureEnabled: Boolean = true,
    /**
     * Optional set of analytics integration labels or IDs to capture (e.g. "Firebase Analytics", "mixpanel").
     * Leave empty to capture all supported integrations when [analyticsAutoCaptureEnabled] is true.
     */
    val enabledAnalyticsIntegrations: Set<String> = emptySet(),
    /** Maximum string length for captured analytics event payloads. */
    val maxEventPayloadLength: Int = 2000,
    /** Maximum row count returned per table by local database inspector scanning. */
    val dbMaxRowsPerTable: Int = 100,
    /** Set of database table names to exclude from local database scanning. */
    val dbExcludedTables: Set<String> = emptySet(),
    /** Set of SharedPreferences names to exclude from local preference scanning. */
    val dbExcludedPrefs: Set<String> = emptySet(),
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

    /** Sanitizes and bounds analytics parameter strings. */
    fun sanitizeAnalyticsPayload(payload: String?): String? =
        payload?.redactJsonFields(fieldsToRedact = redactedJsonFields)
            ?.truncateWithNotice(maxLength = maxEventPayloadLength)
}

/** Standard analytics integrations supported by AppTrace auto-injection. */
object AnalyticsIntegrations {
    const val FIREBASE = "Firebase Analytics"
    const val MIXPANEL = "Mixpanel"
    const val AMPLITUDE = "Amplitude"
    const val SEGMENT = "Segment"
    const val APPSFLYER = "AppsFlyer"
    const val CLEVERTAP = "CleverTap"
    const val BRAZE = "Braze"
    const val MOENGAGE = "MoEngage"

    val ALL_META_LABELS: Set<String> = setOf(
        FIREBASE, MIXPANEL, AMPLITUDE, SEGMENT, APPSFLYER, CLEVERTAP, BRAZE, MOENGAGE,
    )

    fun toId(metaLabel: String): String = when (metaLabel) {
        FIREBASE -> "firebase"
        MIXPANEL -> "mixpanel"
        AMPLITUDE -> "amplitude"
        SEGMENT -> "segment"
        APPSFLYER -> "appsflyer"
        CLEVERTAP -> "clevertap"
        BRAZE -> "braze"
        MOENGAGE -> "moengage"
        else -> metaLabel.lowercase(Locale.US).replace(" ", "_")
    }
}
