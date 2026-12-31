package com.apptrace.feature.detail

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.detail.event.contract.EventDetailEvent
import com.apptrace.feature.detail.event.ui.EventDetailViewModel
import com.apptrace.feature.detail.event.ui.ThreadSnapshot
import com.apptrace.feature.detail.event.ui.resolveEventDetailCopyPayload
import com.apptrace.feature.inspector.mvi.InspectorIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventDetailViewModelTest {

    private val event = TraceEvent(
        id = "ev1",
        type = TraceEventType.CRASH,
        title = "NullPointerException",
        subtitle = "MainActivity",
        details = "at MainActivity.kt:42",
        stackTrace = "at com.example.MainActivity.onCreate(MainActivity.kt:42)\nat android.app.Activity.performCreate(Activity.java:10)",
        timestampMillis = 1_000L,
    )

    @Test
    fun loadEventPopulatesShareStateAndActionsDispatchExpectedIntents() {
        val vm = EventDetailViewModel()
        val intents = mutableListOf<InspectorIntent>()

        vm.onEvent(EventDetailEvent.LoadEvent(event))
        assertTrue(vm.state.value.canShare)
        assertTrue(vm.state.value.shareText.contains("NullPointerException"))

        vm.onEvent(EventDetailEvent.Share(event) { intents.add(it) })
        vm.onEvent(EventDetailEvent.CopyStackTrace("trace-text") { intents.add(it) })
        vm.onEvent(EventDetailEvent.CopyStackTrace("summary-text", label = "Summary") { intents.add(it) })
        vm.onEvent(EventDetailEvent.Close { intents.add(it) })

        assertTrue(intents[0] is InspectorIntent.ShareText)
        assertEquals(
            InspectorIntent.CopyText(label = "Stack Trace", text = "trace-text"),
            intents[1],
        )
        assertEquals(
            InspectorIntent.CopyText(label = "Summary", text = "summary-text"),
            intents[2],
        )
        assertEquals(InspectorIntent.PopRoute, intents[3])
    }

    @Test
    fun resolveEventDetailCopyPayload_scopesToSelectedTab() {
        val threads = listOf(
            ThreadSnapshot(
                name = "main",
                id = 1L,
                priority = 5,
                stateLabel = "BLOCKED",
                topFrame = "MainActivity.onCreate (MainActivity.kt:42)",
                frames = listOf("at com.example.MainActivity.onCreate(MainActivity.kt:42)"),
            ),
        )
        val appLines = listOf("at com.example.MainActivity.onCreate(MainActivity.kt:42)")

        val (summaryLabel, summaryText) = resolveEventDetailCopyPayload(
            pageKey = "summary",
            event = event,
            summaryLabel = "Summary",
            stackLabel = "Stack Trace",
            threadsLabel = "Threads",
            displayedStackLines = appLines,
            filteredThreads = threads,
        )
        assertEquals("Summary", summaryLabel)
        assertTrue(summaryText.contains("NullPointerException"))
        assertFalse(summaryText.contains("--- Stack Trace ---"))

        val (stackLabel, stackText) = resolveEventDetailCopyPayload(
            pageKey = "stack",
            event = event,
            summaryLabel = "Summary",
            stackLabel = "Stack Trace",
            threadsLabel = "Threads",
            displayedStackLines = appLines,
            filteredThreads = threads,
        )
        assertEquals("Stack Trace", stackLabel)
        assertEquals("at com.example.MainActivity.onCreate(MainActivity.kt:42)", stackText)

        val (threadsLabel, threadsText) = resolveEventDetailCopyPayload(
            pageKey = "threads",
            event = event,
            summaryLabel = "Summary",
            stackLabel = "Stack Trace",
            threadsLabel = "Threads",
            displayedStackLines = appLines,
            filteredThreads = threads,
        )
        assertEquals("Threads", threadsLabel)
        assertTrue(threadsText.contains("main (tid=1, prio=5) [BLOCKED]"))
        assertTrue(threadsText.contains("at com.example.MainActivity.onCreate(MainActivity.kt:42)"))
    }
}
