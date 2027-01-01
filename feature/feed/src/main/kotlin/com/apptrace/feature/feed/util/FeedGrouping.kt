package com.apptrace.feature.feed.util

import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import java.util.Locale

/**
 * Grouped representation of matching [UnifiedFeedItem]s (same HTTP endpoint, event name,
 * crash title, or ANR title) rendered inside a single expandable card when that category's
 * grouping toggle is enabled in Settings.
 */
data class FeedGroup(
    val key: String,
    val badge: String,
    val title: String,
    val subtitle: String?,
    val items: List<UnifiedFeedItem>,
    val isError: Boolean,
    val isGrouped: Boolean = true,
    val secondaryLabel: String? = null,
    val statsLabel: String? = null,
    val isWarning: Boolean = false,
    val isInfo: Boolean = false,
    val host: String? = null,
    val isHttps: Boolean = false,
)

/**
 * Groups [items] according to per-category flags while preserving newest-first order.
 * Items whose category flag is `false` are returned as ungrouped singletons (`isGrouped = false`)
 * so they render as regular flat rows alongside grouped categories.
 */
fun groupFeedItems(
    items: List<UnifiedFeedItem>,
    groupHttp: Boolean = true,
    groupEvents: Boolean = true,
    groupCrashes: Boolean = true,
    groupAnrs: Boolean = true,
): List<FeedGroup> {
    if (items.isEmpty()) return emptyList()
    val grouped = linkedMapOf<String, Pair<Boolean, MutableList<UnifiedFeedItem>>>()
    items.forEach { item ->
        val shouldGroup = isGroupingEnabledFor(
            item = item,
            groupHttp = groupHttp,
            groupEvents = groupEvents,
            groupCrashes = groupCrashes,
            groupAnrs = groupAnrs,
        )
        val key = if (shouldGroup) feedGroupKey(item = item) else "SINGLE:${item.id}"
        grouped.getOrPut(key) { shouldGroup to mutableListOf() }.second.add(item)
    }
    return grouped.entries.mapNotNull { (key, pair) ->
        val (shouldGroup, list) = pair
        val latest = list.firstOrNull() ?: return@mapNotNull null
        when (latest) {
            is UnifiedFeedItem.Network -> {
                val path = normalizedEndpointPath(url = latest.log.url)
                val statusCodes = list
                    .filterIsInstance<UnifiedFeedItem.Network>()
                    .mapNotNull { it.log.statusCode?.toString() ?: if (it.log.error != null) "ERROR" else null }
                    .distinct()
                    .take(2)
                val secondaryLabel = when {
                    statusCodes.size == 1 && latest.log.statusCode == 200 -> "200 OK"
                    statusCodes.isNotEmpty() -> statusCodes.joinToString(separator = " / ")
                    else -> null
                }
                val durations = list.filterIsInstance<UnifiedFeedItem.Network>().mapNotNull { it.log.durationMs }
                val avgMs = if (durations.isNotEmpty()) durations.average().toLong() else null
                val statusText = latest.log.statusCode?.toString() ?: "ERROR"
                val durText = latest.log.durationMs?.let { " • $it ms" }.orEmpty()
                val hasError = list.any { entry ->
                    entry is UnifiedFeedItem.Network &&
                        (entry.log.error != null || (entry.log.statusCode ?: 0) >= 400)
                }
                FeedGroup(
                    key = key,
                    badge = latest.log.method.uppercase(Locale.US),
                    title = "${latest.log.method.uppercase(Locale.US)} $path",
                    subtitle = "Latest: $statusText$durText",
                    items = list,
                    isError = hasError,
                    isGrouped = shouldGroup && list.size > 1,
                    secondaryLabel = secondaryLabel,
                    statsLabel = avgMs?.let { "Average: $it ms" },
                    host = latest.log.host.ifBlank { null },
                    isHttps = latest.log.isHttps,
                )
            }

            is UnifiedFeedItem.Event -> {
                val event = latest.event
                val badge = when (event.type) {
                    TraceEventType.CRASH -> "CRASH"
                    TraceEventType.ANR -> "ANR"
                    TraceEventType.EVENT -> "EVENT"
                }
                val blockedValues = list.filterIsInstance<UnifiedFeedItem.Event>().mapNotNull { it.event.blockedMs }
                val maxBlocked = blockedValues.maxOrNull()
                val isCrashlyticsWarning = event.type == TraceEventType.EVENT &&
                    (event.meta.contains(other = "crashlytics", ignoreCase = true) ||
                        event.title.contains(other = "non_fatal", ignoreCase = true))
                val secondaryLabel = when (event.type) {
                    TraceEventType.CRASH -> event.secondaryLabel
                    TraceEventType.ANR -> "ANR"
                    TraceEventType.EVENT -> event.meta.ifBlank { null }
                }
                FeedGroup(
                    key = key,
                    badge = badge,
                    title = event.title.ifBlank { badge },
                    subtitle = event.subtitle.ifBlank { event.meta.ifBlank { null } },
                    items = list,
                    isError = event.type == TraceEventType.CRASH || event.type == TraceEventType.ANR,
                    isGrouped = shouldGroup && list.size > 1,
                    secondaryLabel = secondaryLabel,
                    statsLabel = maxBlocked?.let { "max $it ms" },
                    isWarning = isCrashlyticsWarning,
                    isInfo = event.type == TraceEventType.EVENT && !isCrashlyticsWarning,
                )
            }
        }
    }
}

private fun isGroupingEnabledFor(
    item: UnifiedFeedItem,
    groupHttp: Boolean,
    groupEvents: Boolean,
    groupCrashes: Boolean,
    groupAnrs: Boolean,
): Boolean = when (item) {
    is UnifiedFeedItem.Network -> groupHttp
    is UnifiedFeedItem.Event -> when (item.event.type) {
        TraceEventType.EVENT -> groupEvents
        TraceEventType.CRASH -> groupCrashes
        TraceEventType.ANR -> groupAnrs
    }
}

internal fun feedGroupKey(item: UnifiedFeedItem): String = when (item) {
    is UnifiedFeedItem.Network -> {
        val path = normalizedEndpointPath(url = item.log.url).lowercase(Locale.US)
        "NET:${item.log.method.uppercase(Locale.US)}:$path"
    }

    is UnifiedFeedItem.Event -> {
        val event = item.event
        val title = event.title.trim().lowercase(Locale.US)
        when (event.type) {
            TraceEventType.CRASH -> "CRASH:$title"
            TraceEventType.ANR -> "ANR:$title"
            TraceEventType.EVENT -> "EVT:$title:${event.meta.trim().lowercase(Locale.US)}"
        }
    }
}

internal fun normalizedEndpointPath(url: String): String {
    val noFragment = url.substringBefore('#')
    val noQuery = noFragment.substringBefore('?')
    val schemeIdx = noQuery.indexOf("://")
    if (schemeIdx >= 0) {
        val afterScheme = noQuery.substring(schemeIdx + 3)
        val slashIdx = afterScheme.indexOf('/')
        return if (slashIdx >= 0) afterScheme.substring(slashIdx).ifBlank { "/" } else "/"
    }
    return noQuery.ifBlank { url }
}
