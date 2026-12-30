package com.apptrace.core.ui.common.scrollbar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.apptrace.core.ui.theme.LocalAppTraceSettings
import com.apptrace.domain.model.ItemPosition

/**
 * Returns the trailing [Alignment] for scroll jump controls based on user settings
 * or an explicit [itemPosition] override. Callers hide controls when the effective
 * position is [ItemPosition.OFF].
 */
@Composable
fun rememberJumpAlignment(itemPosition: ItemPosition? = null): Alignment {
    val effective = itemPosition ?: LocalAppTraceSettings.current.actionItemPosition
    return when (effective) {
        ItemPosition.OFF -> Alignment.CenterEnd
        ItemPosition.TOP -> Alignment.TopEnd
        ItemPosition.CENTER -> Alignment.CenterEnd
        ItemPosition.BOTTOM -> Alignment.BottomEnd
    }
}

/**
 * Returns `true` when scroll jump controls should be rendered. Global [ItemPosition.OFF]
 * always hides controls everywhere, and an explicit [overridePosition] of [ItemPosition.OFF]
 * also suppresses them for that container.
 */
internal fun shouldShowScrollJumpControls(
    enabled: Boolean,
    globalPosition: ItemPosition,
    overridePosition: ItemPosition? = null,
): Boolean {
    if (!enabled || globalPosition == ItemPosition.OFF) return false
    val effective = overridePosition ?: globalPosition
    return effective != ItemPosition.OFF
}
