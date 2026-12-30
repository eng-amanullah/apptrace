package com.apptrace.interfaces.simple.util

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.common.utils.UrlUtils
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.NetworkSimulationMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.interfaces.simple.model.SimpleStorageCategory
import com.apptrace.interfaces.simple.model.SimpleStreamFilter
import java.util.Locale
import kotlin.math.max

private val PREF_STORE_TYPES = setOf(
    DbStoreType.SHARED_PREFS,
    DbStoreType.DATA_STORE,
    DbStoreType.SECURE_STORAGE,
    DbStoreType.USER_DEFAULTS,
    DbStoreType.KEYCHAIN,
    DbStoreType.LOCAL_STORAGE,
    DbStoreType.SESSION_STORAGE,
    DbStoreType.COOKIES,
)

private val SQLITE_STORE_TYPES = setOf(
    DbStoreType.SQLITE,
    DbStoreType.ROOM,
    DbStoreType.DRIFT,
    DbStoreType.HIVE,
    DbStoreType.ISAR,
    DbStoreType.OBJECT_BOX,
    DbStoreType.CORE_DATA,
    DbStoreType.INDEXED_DB,
    DbStoreType.CACHE_STORAGE,
    DbStoreType.CUSTOM,
)

private val SYSTEM_FRAME_PREFIXES = listOf(
    "at android.",
    "at androidx.",
    "at java.",
    "at javax.",
    "at dalvik.",
    "at kotlin.",
    "at kotlinx.",
    "at com.android.",
    "at sun.",
)

private val DEEP_LINK_REGEX = Regex(pattern = """\b([a-zA-Z][a-zA-Z0-9+.\-]{1,30}://[^\s"'<>)\]]+)""")

/**
 * Pure formatting, grouping, and filtering helpers shared by the AppTrace Simple screens.
 */
object SimpleFormatters {
    const val SUB_FILTER_ALL = "ALL"

    /** Returns true when a feed item represents an error, crash, ANR, or slow API call. */
    fun isIssue(item: UnifiedFeedItem): Boolean = when (item) {
        is UnifiedFeedItem.Network -> {
            val log = item.log
            (log.isClientError || log.isServerOrNetworkError) ||
                ((log.durationMs ?: 0L) >= AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS)
        }

        is UnifiedFeedItem.Event -> {
            item.event.type == TraceEventType.CRASH || item.event.type == TraceEventType.ANR
        }
    }

    /** Filters the unified feed for the Simple Live Stream pills, sub-filter, and search box. */
    fun filterStream(
        items: List<UnifiedFeedItem>,
        filter: SimpleStreamFilter,
        subFilter: String,
        query: String,
    ): List<UnifiedFeedItem> {
        val trimmed = query.trim()
        return items.filter { item ->
            val matchesPrimary = when (filter) {
                SimpleStreamFilter.ALL -> true
                SimpleStreamFilter.HTTP -> item is UnifiedFeedItem.Network
                SimpleStreamFilter.ISSUES -> isIssue(item = item)
                SimpleStreamFilter.EVENTS -> item is UnifiedFeedItem.Event && item.event.type == TraceEventType.EVENT
            }
            if (!matchesPrimary) return@filter false

            val matchesSub = when {
                subFilter == SUB_FILTER_ALL -> true
                filter == SimpleStreamFilter.HTTP && item is UnifiedFeedItem.Network -> {
                    item.log.method.equalsIgnoreCase(other = subFilter)
                }

                filter == SimpleStreamFilter.EVENTS && item is UnifiedFeedItem.Event -> {
                    item.event.meta.equalsIgnoreCase(other = subFilter)
                }

                else -> true
            }
            if (!matchesSub) return@filter false

            if (trimmed.isEmpty()) return@filter true
            when (item) {
                is UnifiedFeedItem.Network -> {
                    val log = item.log
                    log.path.containsIgnoreCase(other = trimmed) ||
                        log.method.containsIgnoreCase(other = trimmed) ||
                        (log.statusCode?.toString()?.contains(other = trimmed) == true) ||
                        (log.statusMessage?.containsIgnoreCase(other = trimmed) == true) ||
                        (log.error?.containsIgnoreCase(other = trimmed) == true)
                }

                is UnifiedFeedItem.Event -> {
                    val (event) = item
                    event.title.containsIgnoreCase(other = trimmed) ||
                        event.subtitle.containsIgnoreCase(other = trimmed) ||
                        event.meta.containsIgnoreCase(other = trimmed)
                }
            }
        }
    }

    /** Groups feed items by HTTP endpoint path or event source category. */
    fun groupByEndpoint(items: List<UnifiedFeedItem>): List<SimpleEndpointGroup> {
        val buckets = LinkedHashMap<String, MutableList<UnifiedFeedItem>>()
        val labels = LinkedHashMap<String, Triple<String, String, Boolean>>()
        items.forEach { item ->
            when (item) {
                is UnifiedFeedItem.Network -> {
                    val cleanPath = UrlUtils.stripQuery(path = item.log.path).ifBlank { "/" }
                    val key = "net:${item.log.method.uppercase(locale = Locale.US)}:$cleanPath"
                    buckets.getOrPut(key) { mutableListOf() }.add(item)
                    if (!labels.containsKey(key)) {
                        labels[key] = Triple(cleanPath, item.log.host, false)
                    }
                }

                is UnifiedFeedItem.Event -> {
                    val isCrashOrAnr = item.event.type == TraceEventType.CRASH ||
                        item.event.type == TraceEventType.ANR
                    val key = if (isCrashOrAnr) "ev:issues:${item.event.type.name}" else "ev:analytics"
                    val title = when (item.event.type) {
                        TraceEventType.CRASH -> "Crashes"
                        TraceEventType.ANR -> "ANR reports"
                        TraceEventType.EVENT -> "Analytics events"
                    }
                    val subtitle = when (item.event.type) {
                        TraceEventType.CRASH -> "Fatal exceptions"
                        TraceEventType.ANR -> "Main thread stalls"
                        TraceEventType.EVENT -> item.event.meta.ifBlank { "App events" }
                    }
                    buckets.getOrPut(key) { mutableListOf() }.add(item)
                    if (!labels.containsKey(key)) {
                        labels[key] = Triple(title, subtitle, true)
                    }
                }
            }
        }
        return buckets.entries.map { (key, groupItems) ->
            val (title, subtitle, isEventGroup) = labels.getValue(key)
            SimpleEndpointGroup(
                key = key,
                title = title,
                subtitle = subtitle,
                items = groupItems,
                hasError = groupItems.any { isIssue(item = it) },
                isEventGroup = isEventGroup,
            )
        }
    }

    /** Extracts distinct event sources for the Events contextual sub-filter row. */
    fun eventSources(events: List<TraceEvent>): List<String> = events
        .asSequence()
        .filter { it.type == TraceEventType.EVENT && it.meta.isNotBlank() }
        .map { it.meta.trim() }
        .distinctBy { it.lowercase(locale = Locale.US) }
        .take(n = 5)
        .toList()

    /** Computes issue counts for the Live Stream calm summary strip. */
    fun countIssues(logs: List<NetworkLog>, events: List<TraceEvent>): SimpleIssueCounts = SimpleIssueCounts(
        slowApiCount = logs.count {
            !it.isClientError && !it.isServerOrNetworkError &&
                (it.durationMs ?: 0L) >= AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS
        },
        failedApiCount = logs.count { it.isClientError || it.isServerOrNetworkError },
        crashCount = events.count { it.type == TraceEventType.CRASH },
        anrCount = events.count { it.type == TraceEventType.ANR },
    )

    /** Formats duration in milliseconds as `84 ms` or `1.42 s`. */
    fun formatDurationCompact(durationMs: Long?): String {
        if (durationMs == null) return "—"
        return if (durationMs >= 1_000L) {
            String.format(Locale.US, "%.2f s", durationMs / 1_000.0)
        } else {
            "$durationMs ms"
        }
    }

    /** Formats duration and size for the Request Detail hero badge. */
    fun formatHeroMetrics(durationMs: Long?, sizeBytes: Long): String {
        val latency = if (durationMs != null) {
            String.format(Locale.US, "%,d ms", durationMs)
        } else {
            "—"
        }
        return "$latency · ${formatBytes(bytes = sizeBytes)}"
    }

    /** Formats bytes into B / KB / MB for compact metadata labels. */
    fun formatBytes(bytes: Long): String {
        val safe = max(0L, bytes)
        return when {
            safe >= 1_048_576L -> String.format(Locale.US, "%.1f MB", safe / 1_048_576.0)
            safe >= 1_024L -> String.format(Locale.US, "%.1f KB", safe / 1_024.0)
            else -> "$safe B"
        }
    }

    /** Returns `true` when a stack trace line belongs to host app code rather than system libraries. */
    fun isAppStackFrame(line: String): Boolean {
        val trimmed = line.trim()
        return trimmed.startsWith(prefix = "at ") &&
            SYSTEM_FRAME_PREFIXES.none { prefix -> trimmed.startsWith(prefix = prefix) }
    }

    /** Finds the first custom-scheme deep link URL inside a captured [NetworkLog], if any. */
    fun extractDeepLink(log: NetworkLog): String? {
        val sources = sequenceOf(
            log.responseBody.orEmpty(),
            log.requestBody.orEmpty(),
            log.responseHeaders.values.joinToString(separator = " "),
        )
        return sources.mapNotNull { text ->
            DEEP_LINK_REGEX.findAll(input = text)
                .map { it.value.trimEnd('.', ',', ';') }
                .firstOrNull { uri ->
                    val scheme = uri.substringBefore(delimiter = "://").lowercase(locale = Locale.US)
                    scheme != "http" && scheme != "https" && scheme != "ws" && scheme != "wss"
                }
        }.firstOrNull()
    }

    /** Buckets a local DB table into SharedPrefs-like key-value stores vs SQLite tables. */
    fun categoryFor(table: DbTable): SimpleStorageCategory = when (table.type) {
        in PREF_STORE_TYPES -> SimpleStorageCategory.PREFS
        in SQLITE_STORE_TYPES -> SimpleStorageCategory.SQLITE
        else -> SimpleStorageCategory.SQLITE
    }

    /** Filters local tables matching the selected Simple storage category. */
    fun tablesForCategory(
        tables: List<DbTable>,
        category: SimpleStorageCategory,
    ): List<DbTable> = tables.filter { categoryFor(table = it) == category }

    /** Maps any full [NetworkSimulationMode] to the 3-state Simple speed control. */
    fun speedOptionFor(mode: NetworkSimulationMode): NetworkSimulationMode = when (mode) {
        NetworkSimulationMode.OFFLINE -> NetworkSimulationMode.OFFLINE
        NetworkSimulationMode.SLOW_3G,
        NetworkSimulationMode.HIGH_LATENCY,
        NetworkSimulationMode.FAST_4G,
        -> NetworkSimulationMode.SLOW_3G
        NetworkSimulationMode.NONE,
        NetworkSimulationMode.SERVER_500 -> NetworkSimulationMode.NONE
    }

    /** Creates a quick 200 OK mock rule for the given captured request. */
    fun createQuickMock200(log: NetworkLog): MockRule {
        val cleanPath = UrlUtils.stripQuery(path = log.path).ifBlank { "/" }
        return MockRule(
            id = "mock_simple_${log.method.lowercase(locale = Locale.US)}_${cleanPath.hashCode()}",
            method = log.method.uppercase(locale = Locale.US),
            pathPattern = cleanPath,
            statusCode = AppTraceConstants.DEFAULT_MOCK_STATUS_CODE,
            responseBody = SimpleConstants.DEFAULT_MOCK_RESPONSE,
            enabled = true,
        )
    }

    /** Formats a relative elapsed time token (`12s`, `3m`, `2h`) for non-HTTP events. */
    fun formatAgeParts(timestampMillis: Long, nowMillis: Long): Pair<Int, AgeUnit> {
        val diffSeconds = ((nowMillis - timestampMillis) / 1_000L).coerceAtLeast(minimumValue = 0L)
        return when {
            diffSeconds < 60L -> diffSeconds.toInt() to AgeUnit.SECONDS
            diffSeconds < 3_600L -> (diffSeconds / 60L).toInt() to AgeUnit.MINUTES
            else -> (diffSeconds / 3_600L).toInt() to AgeUnit.HOURS
        }
    }
}

/**
 * Aggregated endpoint group rendered by Simple Live Stream's Grouped Feed mode.
 */
data class SimpleEndpointGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val items: List<UnifiedFeedItem>,
    val hasError: Boolean,
    val isEventGroup: Boolean,
)

/**
 * Aggregated issue counts rendered in the Simple Live Stream calm summary strip.
 */
data class SimpleIssueCounts(
    val slowApiCount: Int,
    val failedApiCount: Int,
    val crashCount: Int,
    val anrCount: Int,
) {
    val totalIssues: Int
        get() = slowApiCount + failedApiCount + crashCount + anrCount
}

/**
 * Time unit returned by [SimpleFormatters.formatAgeParts] for localized rendering.
 */
enum class AgeUnit {
    SECONDS,
    MINUTES,
    HOURS,
}
