package com.apptrace.interfaces.simple

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.NetworkSimulationMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.interfaces.simple.model.SimpleStorageCategory
import com.apptrace.interfaces.simple.model.SimpleStreamFilter
import com.apptrace.interfaces.simple.util.AgeUnit
import com.apptrace.interfaces.simple.util.SimpleConstants
import com.apptrace.interfaces.simple.util.SimpleFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [SimpleFormatters] powering the AppTrace Simple 4-screen UI.
 */
class SimpleFormattersTest {

    private fun log(
        id: String,
        method: String = "GET",
        url: String = "https://api.example.com/v1/items",
        statusCode: Int? = 200,
        statusMessage: String? = "OK",
        durationMs: Long? = 120L,
        error: String? = null,
    ) = NetworkLog(
        id = id,
        method = method,
        url = url,
        requestTimeMillis = 1_000L,
        statusCode = statusCode,
        statusMessage = statusMessage,
        durationMs = durationMs,
        error = error,
    )

    private fun event(
        id: String,
        type: TraceEventType = TraceEventType.EVENT,
        title: String = "Screen opened",
        subtitle: String = "HomeScreen",
        meta: String = "Analytics",
    ) = TraceEvent(
        id = id,
        type = type,
        title = title,
        subtitle = subtitle,
        meta = meta,
        timestampMillis = 2_000L,
    )

    @Test
    fun isIssueDetectsErrorsSlowCallsCrashesAndAnrs() {
        assertFalse(SimpleFormatters.isIssue(UnifiedFeedItem.Network(log("ok", statusCode = 200, durationMs = 150L))))
        assertTrue(SimpleFormatters.isIssue(UnifiedFeedItem.Network(log("404", statusCode = 404))))
        assertTrue(SimpleFormatters.isIssue(UnifiedFeedItem.Network(log("500", statusCode = 500))))
        assertTrue(SimpleFormatters.isIssue(UnifiedFeedItem.Network(log("netErr", statusCode = null, error = "Timeout"))))
        assertTrue(
            SimpleFormatters.isIssue(
                UnifiedFeedItem.Network(
                    log("slow", statusCode = 200, durationMs = AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS),
                ),
            ),
        )
        assertTrue(SimpleFormatters.isIssue(UnifiedFeedItem.Event(event("crash", type = TraceEventType.CRASH))))
        assertTrue(SimpleFormatters.isIssue(UnifiedFeedItem.Event(event("anr", type = TraceEventType.ANR))))
        assertFalse(SimpleFormatters.isIssue(UnifiedFeedItem.Event(event("ev", type = TraceEventType.EVENT))))
    }

    @Test
    fun filterStreamAppliesPrimaryFilterSubFilterAndQuery() {
        val items = listOf(
            UnifiedFeedItem.Network(log("1", method = "GET", url = "https://api.test/users", statusCode = 200)),
            UnifiedFeedItem.Network(log("2", method = "POST", url = "https://api.test/login", statusCode = 401, statusMessage = "Unauthorized")),
            UnifiedFeedItem.Network(log("3", method = "GET", url = "https://api.test/feed", durationMs = 2_500L)),
            UnifiedFeedItem.Event(event("4", type = TraceEventType.EVENT, title = "Tap checkout", meta = "Mixpanel")),
            UnifiedFeedItem.Event(event("5", type = TraceEventType.CRASH, title = "NullPointerException", meta = "Crash")),
            UnifiedFeedItem.Event(event("6", type = TraceEventType.ANR, title = "Main thread blocked", meta = "ANR")),
        )

        assertEquals(6, SimpleFormatters.filterStream(items, SimpleStreamFilter.ALL, SimpleFormatters.SUB_FILTER_ALL, "").size)
        assertEquals(3, SimpleFormatters.filterStream(items, SimpleStreamFilter.HTTP, SimpleFormatters.SUB_FILTER_ALL, "").size)
        assertEquals(
            listOf("log_2"),
            SimpleFormatters.filterStream(items, SimpleStreamFilter.HTTP, "post", "").map { it.id },
        )
        assertEquals(
            setOf("log_2", "log_3", "ev_5", "ev_6"),
            SimpleFormatters.filterStream(items, SimpleStreamFilter.ISSUES, SimpleFormatters.SUB_FILTER_ALL, "").map { it.id }.toSet(),
        )
        assertEquals(
            listOf("ev_4"),
            SimpleFormatters.filterStream(items, SimpleStreamFilter.EVENTS, "mixpanel", "").map { it.id },
        )
        assertEquals(
            listOf("log_2"),
            SimpleFormatters.filterStream(items, SimpleStreamFilter.ALL, SimpleFormatters.SUB_FILTER_ALL, "unauth").map { it.id },
        )
        assertEquals(
            listOf("ev_4"),
            SimpleFormatters.filterStream(items, SimpleStreamFilter.ALL, SimpleFormatters.SUB_FILTER_ALL, "checkout").map { it.id },
        )
    }

    @Test
    fun eventSourcesDeduplicatesCaseInsensitivelyAndCapsAtFive() {
        val events = listOf(
            event("1", meta = "Analytics"),
            event("2", meta = "analytics"),
            event("3", meta = "  Firebase "),
            event("4", meta = "Nav"),
            event("5", meta = "Auth"),
            event("6", meta = "Billing"),
            event("7", meta = "Push"),
            event("8", type = TraceEventType.CRASH, meta = "CrashSource"),
            event("9", meta = "   "),
        )
        assertEquals(listOf("Analytics", "Firebase", "Nav", "Auth", "Billing"), SimpleFormatters.eventSources(events))
    }

    @Test
    fun countIssuesSeparatesSlowFailedCrashesAndAnrs() {
        val logs = listOf(
            log("ok", statusCode = 200, durationMs = 100L),
            log("slowOk", statusCode = 200, durationMs = AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS),
            log("slowErr", statusCode = 500, durationMs = AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS + 500L),
            log("err", statusCode = 404, durationMs = 80L),
        )
        val events = listOf(
            event("c1", type = TraceEventType.CRASH),
            event("a1", type = TraceEventType.ANR),
            event("e1", type = TraceEventType.EVENT),
        )

        val counts = SimpleFormatters.countIssues(logs = logs, events = events)
        assertEquals(1, counts.slowApiCount)
        assertEquals(2, counts.failedApiCount)
        assertEquals(1, counts.crashCount)
        assertEquals(1, counts.anrCount)
        assertEquals(5, counts.totalIssues)
    }

    @Test
    fun formattingHelpersProduceExpectedCompactOutputs() {
        assertEquals("—", SimpleFormatters.formatDurationCompact(null))
        assertEquals("84 ms", SimpleFormatters.formatDurationCompact(84L))
        assertEquals("1.42 s", SimpleFormatters.formatDurationCompact(1_420L))

        assertEquals("0 B", SimpleFormatters.formatBytes(-5L))
        assertEquals("512 B", SimpleFormatters.formatBytes(512L))
        assertEquals("2.0 KB", SimpleFormatters.formatBytes(2_048L))
        assertEquals("1.5 MB", SimpleFormatters.formatBytes(1_572_864L))

        assertEquals("1,250 ms · 2.0 KB", SimpleFormatters.formatHeroMetrics(1_250L, 2_048L))
        assertEquals("— · 10 B", SimpleFormatters.formatHeroMetrics(null, 10L))
    }

    @Test
    fun storageCategoriesBucketPrefsAndSqliteStores() {
        val prefs = DbTable(name = "user_prefs", type = DbStoreType.SHARED_PREFS, updatedAtMillis = 1_000L)
        val dataStore = DbTable(name = "settings", type = DbStoreType.DATA_STORE, updatedAtMillis = 1_000L)
        val room = DbTable(name = "orders", type = DbStoreType.ROOM, updatedAtMillis = 1_000L)
        val sqlite = DbTable(name = "cache", type = DbStoreType.SQLITE, updatedAtMillis = 1_000L)
        val tables = listOf(prefs, dataStore, room, sqlite)

        assertEquals(SimpleStorageCategory.PREFS, SimpleFormatters.categoryFor(prefs))
        assertEquals(SimpleStorageCategory.SQLITE, SimpleFormatters.categoryFor(room))
        assertEquals(listOf(prefs, dataStore), SimpleFormatters.tablesForCategory(tables, SimpleStorageCategory.PREFS))
        assertEquals(listOf(room, sqlite), SimpleFormatters.tablesForCategory(tables, SimpleStorageCategory.SQLITE))
    }

    @Test
    fun speedOptionForMapsAllSimulationModesToThreeStates() {
        assertEquals(NetworkSimulationMode.OFFLINE, SimpleFormatters.speedOptionFor(NetworkSimulationMode.OFFLINE))
        assertEquals(NetworkSimulationMode.SLOW_3G, SimpleFormatters.speedOptionFor(NetworkSimulationMode.SLOW_3G))
        assertEquals(NetworkSimulationMode.SLOW_3G, SimpleFormatters.speedOptionFor(NetworkSimulationMode.HIGH_LATENCY))
        assertEquals(NetworkSimulationMode.SLOW_3G, SimpleFormatters.speedOptionFor(NetworkSimulationMode.FAST_4G))
        assertEquals(NetworkSimulationMode.NONE, SimpleFormatters.speedOptionFor(NetworkSimulationMode.NONE))
        assertEquals(NetworkSimulationMode.NONE, SimpleFormatters.speedOptionFor(NetworkSimulationMode.SERVER_500))
    }

    @Test
    fun createQuickMock200StripsQueryStringAndUsesDefaults() {
        val rule = SimpleFormatters.createQuickMock200(
            log("m1", method = "post", url = "https://api.example.com/v1/checkout?dryRun=true"),
        )
        assertEquals("POST", rule.method)
        assertEquals("/v1/checkout", rule.pathPattern)
        assertEquals(AppTraceConstants.DEFAULT_MOCK_STATUS_CODE, rule.statusCode)
        assertEquals(SimpleConstants.DEFAULT_MOCK_RESPONSE, rule.responseBody)
        assertTrue(rule.enabled)
    }

    @Test
    fun formatAgePartsHandlesSecondsMinutesHoursAndFutureTimestamps() {
        val future = SimpleFormatters.formatAgeParts(timestampMillis = 10_000L, nowMillis = 5_000L)
        assertEquals(0, future.first)
        assertEquals(AgeUnit.SECONDS, future.second)

        val seconds = SimpleFormatters.formatAgeParts(timestampMillis = 0L, nowMillis = 42_000L)
        assertEquals(42, seconds.first)
        assertEquals(AgeUnit.SECONDS, seconds.second)

        val minutes = SimpleFormatters.formatAgeParts(timestampMillis = 0L, nowMillis = 180_000L)
        assertEquals(3, minutes.first)
        assertEquals(AgeUnit.MINUTES, minutes.second)

        val hours = SimpleFormatters.formatAgeParts(timestampMillis = 0L, nowMillis = 7_200_000L)
        assertEquals(2, hours.first)
        assertEquals(AgeUnit.HOURS, hours.second)
    }

    @Test
    fun groupByEndpointAggregatesCallsAndEvents() {
        val items = listOf(
            UnifiedFeedItem.Network(log("1", method = "GET", url = "https://api.test/v1/users?page=1", statusCode = 200)),
            UnifiedFeedItem.Network(log("2", method = "GET", url = "https://api.test/v1/users?page=2", statusCode = 500)),
            UnifiedFeedItem.Network(log("3", method = "POST", url = "https://api.test/v1/orders", statusCode = 201)),
            UnifiedFeedItem.Event(event("4", type = TraceEventType.CRASH, title = "NPE")),
            UnifiedFeedItem.Event(event("5", type = TraceEventType.EVENT, title = "Checkout", meta = "Mixpanel")),
        )

        val groups = SimpleFormatters.groupByEndpoint(items = items)
        assertEquals(4, groups.size)

        val usersGroup = groups.first { it.title == "/v1/users" }
        assertEquals(2, usersGroup.items.size)
        assertTrue(usersGroup.hasError)
        assertFalse(usersGroup.isEventGroup)

        val ordersGroup = groups.first { it.title == "/v1/orders" }
        assertEquals(1, ordersGroup.items.size)
        assertFalse(ordersGroup.hasError)

        val crashGroup = groups.first { it.title == "Crashes" }
        assertTrue(crashGroup.hasError)
        assertTrue(crashGroup.isEventGroup)

        val eventGroup = groups.first { it.title == "Analytics events" }
        assertFalse(eventGroup.hasError)
        assertTrue(eventGroup.isEventGroup)
    }

    @Test
    fun isAppStackFrameDistinguishesHostCodeFromSystemFrames() {
        assertTrue(SimpleFormatters.isAppStackFrame("    at com.myapp.checkout.CartVm.pay(CartVm.kt:42)"))
        assertFalse(SimpleFormatters.isAppStackFrame("at android.view.View.performClick(View.java:7500)"))
        assertFalse(SimpleFormatters.isAppStackFrame("at androidx.compose.runtime.Composer.end(Composer.kt:1)"))
        assertFalse(SimpleFormatters.isAppStackFrame("at java.lang.Thread.run(Thread.java:1012)"))
        assertFalse(SimpleFormatters.isAppStackFrame("at kotlin.coroutines.jvm.internal.BaseContinuationImpl.resumeWith"))
        assertFalse(SimpleFormatters.isAppStackFrame("java.lang.NullPointerException: missing cart"))
    }

    @Test
    fun extractDeepLinkFindsCustomSchemeAndIgnoresHttp() {
        val withDeepLink = log("d1").copy(
            responseBody = """{"redirect":"https://example.com/ok","deeplink":"myapp://orders/42?source=push."}""",
        )
        assertEquals("myapp://orders/42?source=push", SimpleFormatters.extractDeepLink(withDeepLink))

        val httpOnly = log("d2").copy(
            responseBody = """{"url":"https://example.com/items","socket":"wss://example.com/ws"}""",
        )
        assertEquals(null, SimpleFormatters.extractDeepLink(httpOnly))

        val inHeader = log("d3").copy(
            responseHeaders = mapOf("X-App-Link" to "apptrace://debug/home"),
        )
        assertEquals("apptrace://debug/home", SimpleFormatters.extractDeepLink(inHeader))
    }
}
