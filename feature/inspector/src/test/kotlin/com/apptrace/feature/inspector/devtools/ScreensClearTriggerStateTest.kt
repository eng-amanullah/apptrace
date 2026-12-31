package com.apptrace.feature.inspector.devtools

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreensClearTriggerStateTest {

    @Test
    fun onClearTrigger_routesOnlyToActiveTab() {
        var state = ScreensClearTriggerState(handledTrigger = 0)

        // Clearing on Lifecycle (page 0) increments only lifecycleTrigger.
        state = state.onClearTrigger(incoming = 1, currentPage = 0)
        assertEquals(1, state.handledTrigger)
        assertEquals(1, state.lifecycleTrigger)
        assertEquals(0, state.recompositionTrigger)

        // Recomposition with unchanged trigger is a no-op.
        state = state.onClearTrigger(incoming = 1, currentPage = 1)
        assertEquals(1, state.lifecycleTrigger)
        assertEquals(0, state.recompositionTrigger)

        // Clearing on Compose (page 1) increments only recompositionTrigger.
        state = state.onClearTrigger(incoming = 2, currentPage = 1)
        assertEquals(2, state.handledTrigger)
        assertEquals(1, state.lifecycleTrigger)
        assertEquals(1, state.recompositionTrigger)
    }

    @Test
    fun onClearTrigger_handlesLowerIncomingResetWithoutFiring() {
        val state = ScreensClearTriggerState(
            handledTrigger = 3,
            lifecycleTrigger = 2,
            recompositionTrigger = 1,
        )

        val reset = state.onClearTrigger(incoming = 0, currentPage = 0)
        assertEquals(0, reset.handledTrigger)
        assertEquals(2, reset.lifecycleTrigger)
        assertEquals(1, reset.recompositionTrigger)
    }
}
