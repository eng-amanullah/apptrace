package com.apptrace.core.ui.island

import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandConfig
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.island.util.AppTraceIslandAggregator
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [AppTraceIslandAggregator] event prioritization, filtering, and configuration.
 */
class AppTraceIslandAggregatorTest {

    @Before
    fun setUp() {
        AppTraceIslandAggregator.clear()
        AppTraceIslandAggregator.updateConfig(AppTraceIslandConfig(enabled = true))
    }

    @Test
    fun processNetworkLog_whenDisabled_doesNotEmitEvent() {
        AppTraceIslandAggregator.updateConfig(AppTraceIslandConfig(enabled = false))

        AppTraceIslandAggregator.processNetworkLog(
            NetworkLog(
                id = "1",
                method = "GET",
                url = "https://api.example.com/items",
                requestTimeMillis = 1000L,
                statusCode = 200,
            ),
        )

        assertNull(AppTraceIslandAggregator.activeEvent.value)
        assertEquals(0, AppTraceIslandAggregator.activeEventCount.value)
    }

    @Test
    fun processNetworkLog_httpError_emitsHighPriorityErrorEvent() {
        AppTraceIslandAggregator.processNetworkLog(
            NetworkLog(
                id = "1",
                method = "POST",
                url = "https://api.example.com/login",
                requestTimeMillis = 1000L,
                statusCode = 500,
            ),
        )

        val active = AppTraceIslandAggregator.activeEvent.value
        assertNotNull(active)
        assertEquals(AppTraceIslandCategory.HTTP_ERROR, active?.category)
        assertEquals(AppTraceIslandEventPriority.HIGH, active?.priority)
        assertEquals("POST /login", active?.title)
    }

    @Test
    fun processTraceEvent_crash_emitsCriticalPriorityEvent() {
        AppTraceIslandAggregator.processTraceEvent(
            TraceEvent(
                id = "c1",
                type = TraceEventType.CRASH,
                title = "NullPointerException",
                subtitle = "CheckoutActivity",
                timestampMillis = 1000L,
            ),
        )

        val active = AppTraceIslandAggregator.activeEvent.value
        assertNotNull(active)
        assertEquals(AppTraceIslandCategory.CRASH, active?.category)
        assertEquals(AppTraceIslandEventPriority.CRITICAL, active?.priority)
        assertEquals("NullPointerException", active?.title)
    }
}
