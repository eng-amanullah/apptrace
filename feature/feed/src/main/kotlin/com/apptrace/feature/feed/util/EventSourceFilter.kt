package com.apptrace.feature.feed.util

import com.apptrace.domain.model.TraceEvent

internal val DEFAULT_EVENT_PROVIDERS = listOf("Mixpanel", "Firebase", "Crashlytics")

/**
 * Returns the event source label (`event.meta` trimmed, or `"Other"` if blank).
 */
internal fun eventSourceLabel(event: TraceEvent): String =
    event.meta.trim().ifBlank { "Other" }

/**
 * Returns `true` if [event] matches the given provider [source].
 */
internal fun eventMatchesSource(event: TraceEvent, source: String): Boolean {
    if (source == "ALL") return true
    val label = eventSourceLabel(event = event)
    return label.contains(other = source, ignoreCase = true) ||
        source.contains(other = label, ignoreCase = true)
}

/**
 * Counts events grouped by their source/holder
 * (e.g. `"Firebase Analytics"`, `"Mixpanel"`, `"Amplitude"`), preserving insertion order.
 */
internal fun eventSourceCounts(events: List<TraceEvent>): Map<String, Int> {
    val counts = linkedMapOf<String, Int>()
    events.forEach { event ->
        val source = eventSourceLabel(event = event)
        counts[source] = (counts[source] ?: 0) + 1
    }
    return counts
}

/**
 * Returns `true` only when events originate from 2 or more distinct sources/holders.
 */
internal fun hasMultipleEventSources(counts: Map<String, Int>): Boolean = counts.isNotEmpty()
