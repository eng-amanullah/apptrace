package com.apptrace.feature.inspector

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.contract.InspectorHubEvent
import com.apptrace.feature.inspector.mvi.FeedFilter
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.InspectorHubViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InspectorHubViewModelTest {
    @Test
    fun requestClearFeedRespectsConfirmSetting() {
        val viewModel = InspectorHubViewModel()
        val intents = mutableListOf<InspectorIntent>()

        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = true,
                onIntent = { intents.add(it) },
            ),
        )
        assertTrue(viewModel.state.value.showClearConfirmSheet)
        assertTrue(intents.isEmpty())

        viewModel.onEvent(event = InspectorHubEvent.DismissClearConfirmSheet)
        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = false,
                onIntent = { intents.add(it) },
            ),
        )
        assertFalse(viewModel.state.value.showClearConfirmSheet)
        assertTrue(intents.contains(InspectorIntent.ClearFeed))
    }

    @Test
    fun confirmClearFeedEmitsExpectedIntents() {
        val viewModel = InspectorHubViewModel()
        val intents = mutableListOf<InspectorIntent>()

        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = true,
                onIntent = { intents.add(it) },
            ),
        )
        viewModel.onEvent(
            event = InspectorHubEvent.ConfirmClearFeed(
                doNotAskAgain = true,
                onIntent = { intents.add(it) },
            ),
        )

        assertFalse(viewModel.state.value.showClearConfirmSheet)
        assertTrue(intents.any { it is InspectorIntent.UpdateSettings })
        assertTrue(intents.any { it is InspectorIntent.ClearFeed })
    }

    @Test
    fun shareEventsEmitShareIntents() {
        val viewModel = InspectorHubViewModel()
        val intents = mutableListOf<InspectorIntent>()
        val logs = listOf(
            NetworkLog(
                id = "l1",
                method = "GET",
                url = "https://api.example.com/ping",
                requestTimeMillis = 1L,
                statusCode = 200,
            ),
        )
        val events = listOf(
            TraceEvent(
                id = "e1",
                type = TraceEventType.EVENT,
                title = "clicked",
                timestampMillis = 2L,
            ),
        )

        viewModel.onEvent(
            event = InspectorHubEvent.ShareQaSummary(
                logs = logs,
                events = events,
                onIntent = { intents.add(it) },
            ),
        )
        viewModel.onEvent(
            event = InspectorHubEvent.ShareSessionTextFile(
                logs = logs,
                events = events,
                onIntent = { intents.add(it) },
            ),
        )
        viewModel.onEvent(
            event = InspectorHubEvent.ShareHarArchive(
                logs = logs,
                onIntent = { intents.add(it) },
            ),
        )

        assertTrue(
            intents.any {
                it is InspectorIntent.ShareText &&
                    it.subject == "App Trace Summary" &&
                    it.text.contains("API Calls:")
            },
        )
        assertTrue(
            intents.any {
                it is InspectorIntent.ShareFile &&
                    it.fileName.startsWith(prefix = "apptrace_session_") &&
                    it.fileName.endsWith(suffix = ".txt")
            },
        )
        assertTrue(
            intents.any {
                it is InspectorIntent.ShareFile &&
                    it.fileName.startsWith(prefix = "apptrace_session_") &&
                    it.fileName.endsWith(suffix = ".har")
            },
        )
    }

    @Test
    fun requestAndConfirmClearFeedRespectActiveTabFilter() {
        val viewModel = InspectorHubViewModel()
        val intents = mutableListOf<InspectorIntent>()

        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = false,
                filter = FeedFilter.HTTP,
                logIds = setOf("l1", "l2"),
                eventIds = setOf("e1"),
                onIntent = { intents.add(it) },
            ),
        )
        assertEquals(
            listOf(
                InspectorIntent.DeleteFeedItems(
                    logIds = setOf("l1", "l2"),
                    eventIds = emptySet(),
                ),
            ),
            intents,
        )

        intents.clear()
        viewModel.onEvent(
            event = InspectorHubEvent.ConfirmClearFeed(
                doNotAskAgain = false,
                filter = FeedFilter.CRASH,
                logIds = setOf("l1"),
                eventIds = setOf("crash_1"),
                onIntent = { intents.add(it) },
            ),
        )
        assertEquals(
            listOf(
                InspectorIntent.DeleteFeedItems(
                    logIds = emptySet(),
                    eventIds = setOf("crash_1"),
                ),
            ),
            intents,
        )

        intents.clear()
        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = false,
                filter = FeedFilter.ANR,
                logIds = emptySet(),
                eventIds = emptySet(),
                onIntent = { intents.add(it) },
            ),
        )
        assertTrue(intents.isEmpty())

        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = false,
                filter = FeedFilter.EVENT,
                logIds = emptySet(),
                eventIds = setOf("ev_1"),
                onIntent = { intents.add(it) },
            ),
        )
        assertEquals(
            listOf(
                InspectorIntent.DeleteFeedItems(
                    logIds = emptySet(),
                    eventIds = setOf("ev_1"),
                ),
            ),
            intents,
        )
    }
}
