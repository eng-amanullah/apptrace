package com.apptrace.core.ui.island.state

import com.apptrace.core.ui.island.model.AppTraceCutoutPosition
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.IslandDeliveryTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Immutable state representation for the floating Dynamic Island overlay.
 */
data class IslandState(
    val isVisible: Boolean = false,
    val activeEvent: AppTraceIslandEvent? = null,
    val activeEventCount: Int = 0,
    val apiCount: Int = 0,
    val crashCount: Int = 0,
    val eventCount: Int = 0,
    val isPaused: Boolean = false,
    val hostAppName: String = "",
    val peekSequence: Int = 0,
    val cutoutWidthDp: Int = 24,
    val cutoutHeightDp: Int = 36,
    val statusBarHeightDp: Int = 36,
    val cutoutPosition: AppTraceCutoutPosition = AppTraceCutoutPosition.CENTER_PUNCH_HOLE,
    val isLeftCutout: Boolean = false,
    val isOverCutout: Boolean = true,
    val deliveryTier: IslandDeliveryTier = IslandDeliveryTier.NOTIFICATION,
    val autoCollapseDelayMs: Long = 4_000L,
)

/**
 * Shared reactive state holder pushing live data updates to the Dynamic Island overlay service.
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
