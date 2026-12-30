package com.apptrace.core.ui.island.oem

import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.island.oem.util.HyperIslandPayloadBuilder
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [HyperIslandPayloadBuilder] JSON structure and field constraints.
 */
class HyperIslandPayloadBuilderTest {

    @Test
    fun buildJson_containsRequiredParamV2AndIslandSections() {
        val event = AppTraceIslandEvent(
            id = "e1",
            category = AppTraceIslandCategory.HTTP_ERROR,
            priority = AppTraceIslandEventPriority.HIGH,
            title = "POST /api/v1/auth",
            subtitle = "HTTP 500 · 142 ms",
            statusCode = 500,
        )
        val json = HyperIslandPayloadBuilder.buildJson(event = event, eventCount = 2)

        assertTrue(json.contains("\"param_v2\""))
        assertTrue(json.contains("\"param_island\""))
        assertTrue(json.contains("\"bigIslandArea\""))
        assertTrue(json.contains("\"smallIslandArea\""))
        assertTrue(json.contains("\"textInfo\""))
        assertTrue(json.contains("\"POST\""))
        assertTrue(json.contains("\"500\""))
        assertTrue(json.contains("#FF6B6B"))
        assertTrue(json.toByteArray(Charsets.UTF_8).size <= 3_072)
    }
}
