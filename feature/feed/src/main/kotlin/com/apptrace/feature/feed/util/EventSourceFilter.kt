package com.apptrace.feature.feed.util

import com.apptrace.core.config.AnalyticsIntegrations
import com.apptrace.domain.model.TraceEvent
import java.util.Locale

internal const val EVENT_SOURCE_ALL = "ALL"
internal const val EVENT_SOURCE_CRASHLYTICS = "Crashlytics"
internal const val EVENT_SOURCE_OTHER = "Other"

internal val DEFAULT_EVENT_PROVIDERS = listOf(
    AnalyticsIntegrations.MIXPANEL,
    AnalyticsIntegrations.FIREBASE,
    AnalyticsIntegrations.AMPLITUDE,
    AnalyticsIntegrations.SEGMENT,
    AnalyticsIntegrations.APPSFLYER,
    AnalyticsIntegrations.CLEVERTAP,
    AnalyticsIntegrations.BRAZE,
    AnalyticsIntegrations.MOENGAGE,
    EVENT_SOURCE_CRASHLYTICS,
)

/**
 * Normalizes a raw event tracker/meta label to a canonical analytics provider name
 * (e.g. `"firebase"` -> `"Firebase Analytics"`, `"Firebase Crashlytics"` -> `"Crashlytics"`),
 * preserving unknown custom tracker names and returning `"Other"` when blank.
 */
internal fun normalizeEventSource(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return EVENT_SOURCE_OTHER
    val lower = trimmed.lowercase(Locale.US)
    return when {
        "crashlytics" in lower -> EVENT_SOURCE_CRASHLYTICS
        "mixpanel" in lower -> AnalyticsIntegrations.MIXPANEL
        "firebase" in lower -> AnalyticsIntegrations.FIREBASE
        "amplitude" in lower -> AnalyticsIntegrations.AMPLITUDE
        "segment" in lower -> AnalyticsIntegrations.SEGMENT
        "appsflyer" in lower -> AnalyticsIntegrations.APPSFLYER
        "clevertap" in lower -> AnalyticsIntegrations.CLEVERTAP
        "braze" in lower || "appboy" in lower -> AnalyticsIntegrations.BRAZE
        "moengage" in lower -> AnalyticsIntegrations.MOENGAGE
        else -> trimmed
    }
}

/**
 * Returns the canonical event source label detected from `event.meta`
 * (or `"Other"` if blank).
 */
internal fun eventSourceLabel(event: TraceEvent): String =
    normalizeEventSource(raw = event.meta)

/**
 * Returns `true` if [event] matches the given provider [source].
 */
internal fun eventMatchesSource(event: TraceEvent, source: String): Boolean {
    if (source == EVENT_SOURCE_ALL) return true
    val label = eventSourceLabel(event = event)
    val canonicalSource = normalizeEventSource(raw = source)
    return label.equals(other = canonicalSource, ignoreCase = true) ||
        label.contains(other = source, ignoreCase = true) ||
        source.contains(other = label, ignoreCase = true)
}

/**
 * Counts events grouped by their canonical detected source/holder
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
 * Builds the ordered list of event tracker filter chips:
 * `"ALL"`, every supported analytics provider in [DEFAULT_EVENT_PROVIDERS],
 * and any additional custom tracker names detected from [counts].
 */
internal fun buildEventSources(counts: Map<String, Int>): List<String> =
    (listOf(EVENT_SOURCE_ALL) + DEFAULT_EVENT_PROVIDERS + counts.keys).distinct()

/**
 * Returns `true` when at least one event source is present.
 */
internal fun hasMultipleEventSources(counts: Map<String, Int>): Boolean = counts.isNotEmpty()
