package com.apptrace.core.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import com.apptrace.core.ui.components.TrackingTextToolbar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [TrackingTextToolbar] verifying selection-active state transitions and delegation.
 */
class TrackingTextToolbarTest {

    @Test
    fun `showMenu marks active and delegates to wrapped toolbar`() {
        val fake = FakeTextToolbar()
        val events = mutableListOf<Boolean>()
        val toolbar = TrackingTextToolbar(delegate = fake, onActiveChange = events::add)

        toolbar.showMenu(
            rect = Rect(left = 0f, top = 0f, right = 10f, bottom = 10f),
            onCopyRequested = {},
            onPasteRequested = null,
            onCutRequested = null,
            onSelectAllRequested = null,
        )

        assertTrue(toolbar.isMenuShowing)
        assertEquals(TextToolbarStatus.Shown, toolbar.status)
        assertEquals(1, fake.showCalls)
        assertEquals(listOf(true), events)
    }

    @Test
    fun `repeated showMenu calls emit active only once until hidden`() {
        val fake = FakeTextToolbar()
        val events = mutableListOf<Boolean>()
        val toolbar = TrackingTextToolbar(delegate = fake, onActiveChange = events::add)
        val rect = Rect(left = 0f, top = 0f, right = 10f, bottom = 10f)

        toolbar.showMenu(rect, onCopyRequested = null, onPasteRequested = null, onCutRequested = null, onSelectAllRequested = null)
        toolbar.showMenu(rect, onCopyRequested = null, onPasteRequested = null, onCutRequested = null, onSelectAllRequested = null)

        assertEquals(2, fake.showCalls)
        assertEquals(listOf(true), events)
    }

    @Test
    fun `hide clears active state and delegates once without duplicate false callbacks`() {
        val fake = FakeTextToolbar()
        val events = mutableListOf<Boolean>()
        val toolbar = TrackingTextToolbar(delegate = fake, onActiveChange = events::add)
        val rect = Rect(left = 0f, top = 0f, right = 10f, bottom = 10f)

        toolbar.hide()
        assertFalse(toolbar.isMenuShowing)
        assertEquals(1, fake.hideCalls)
        assertTrue(events.isEmpty())

        toolbar.showMenu(rect, onCopyRequested = null, onPasteRequested = null, onCutRequested = null, onSelectAllRequested = null)
        toolbar.hide()
        toolbar.hide()

        assertFalse(toolbar.isMenuShowing)
        assertEquals(TextToolbarStatus.Hidden, toolbar.status)
        assertEquals(3, fake.hideCalls)
        assertEquals(listOf(true, false), events)
    }

    private class FakeTextToolbar : TextToolbar {
        var showCalls = 0
        var hideCalls = 0
        override var status: TextToolbarStatus = TextToolbarStatus.Hidden
            private set

        override fun showMenu(
            rect: Rect,
            onCopyRequested: (() -> Unit)?,
            onPasteRequested: (() -> Unit)?,
            onCutRequested: (() -> Unit)?,
            onSelectAllRequested: (() -> Unit)?,
        ) {
            showCalls++
            status = TextToolbarStatus.Shown
        }

        override fun hide() {
            hideCalls++
            status = TextToolbarStatus.Hidden
        }
    }
}
