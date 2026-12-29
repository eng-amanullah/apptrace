package com.apptrace.core.ui.island.state

import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Immutable state representation for the WindowManager floating Dynamic Island overlay.
 */
data class IslandState(
    val isVisible: Boolean = false,
    val activeEvent: AppTraceIslandEvent? = null,
    val activeEventCount: Int = 0,
    val cutoutWidthDp: Int = 28,
    val isLeftCutout: Boolean = false,
)

/**
 * Shared reactive state holder pushing live data updates to the [Compose Island Service] overlay.
 */
object IslandStateHolder {

    private val _state = MutableStateFlow(IslandState())
    val state: StateFlow<IslandState> = _state.asStateFlow()

    fun update(block: (IslandState) -> IslandState) {
        _state.update(block)
    }

    fun clear() {
        _state.value = IslandState(isVisible = false)
    }
}
