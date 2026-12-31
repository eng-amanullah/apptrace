package com.apptrace.core.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus

/**
 * Delegating [TextToolbar] that reports when text selection toolbar UI opens or closes.
 */
class TrackingTextToolbar(
    private val delegate: TextToolbar,
    private val onActiveChange: (isActive: Boolean) -> Unit,
) : TextToolbar {

    var isMenuShowing: Boolean = false
        private set

    override val status: TextToolbarStatus
        get() = delegate.status

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        if (!isMenuShowing) {
            isMenuShowing = true
            onActiveChange(true)
        }
        delegate.showMenu(
            rect = rect,
            onCopyRequested = onCopyRequested,
            onPasteRequested = onPasteRequested,
            onCutRequested = onCutRequested,
            onSelectAllRequested = onSelectAllRequested,
        )
    }

    override fun hide() {
        delegate.hide()
        if (isMenuShowing) {
            isMenuShowing = false
            onActiveChange(false)
        }
    }
}
