package com.apptrace.core.service.notification

import com.apptrace.core.ui.theme.AppTraceBubbleAppearance
import com.apptrace.core.ui.theme.AppTraceBubbleLayout
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTraceNotificationServiceTest {

    @Test
    fun summaryNotification_remainsInTrayAfterTap() {
        assertFalse(AppTraceNotificationService.SUMMARY_NOTIFICATION_AUTO_CANCEL)
    }

    @Test
    fun bubblePeekSubtitle_alignsWithLine1BulletPrefix() {
        assertEquals(
            "● 142 ms • Tap to inspect",
            AppTraceNotificationService.formatBubblePeekSubtitle(durationMs = 142L),
        )
        assertEquals(
            "● Tap to inspect",
            AppTraceNotificationService.formatBubblePeekSubtitle(durationMs = null),
        )
    }

    @Test
    fun bubblePeekColors_usesHighContrastPaletteInDarkMode() {
        val light = AppTraceNotificationService.bubblePeekColors(isDarkMode = false)
        val dark = AppTraceNotificationService.bubblePeekColors(isDarkMode = true)
        assertEquals("#004CCD", light.primaryHex)
        assertEquals("#424656", light.subtitleHex)
        assertEquals("#93C5FD", dark.primaryHex)
        assertEquals("#FCA5A5", dark.issueHex)
        assertEquals("#7DD3FC", dark.infoHex)
        assertEquals("#CBD5E1", dark.subtitleHex)
    }

    @Test
    fun bubblePeekColors_usesSimpleTealPaletteForSimpleAppearance() {
        val light = AppTraceNotificationService.bubblePeekColors(
            isDarkMode = false,
            appearance = AppTraceBubbleAppearance.Simple,
        )
        val dark = AppTraceNotificationService.bubblePeekColors(
            isDarkMode = true,
            appearance = AppTraceBubbleAppearance.Simple,
        )
        assertEquals("#005C55", light.primaryHex)
        assertEquals("#005C55", light.infoHex)
        assertEquals("#80D5CB", dark.primaryHex)
        assertEquals("#80D5CB", dark.infoHex)
    }

    @Test
    fun bubbleAppearancePresets_matchClassicAndSimpleTokens() {
        val classic = AppTraceBubbleAppearance.Classic
        assertEquals(AppTraceBubbleLayout.CLASSIC, classic.layout)
        assertEquals("#004CCD", classic.circleHex(isDarkMode = false))
        assertNull(classic.iconTint(isDarkMode = false))

        val simple = AppTraceBubbleAppearance.Simple
        assertEquals(AppTraceBubbleLayout.SIMPLE, simple.layout)
        assertEquals("#005C55", simple.circleHex(isDarkMode = false))
        assertEquals("#0F766E", simple.circleHex(isDarkMode = true))
        assertEquals("#FFFFFF", simple.iconTint(isDarkMode = false))
        assertEquals("#A3FAEF", simple.iconTint(isDarkMode = true))
        assertEquals("#A73A00", simple.badgeHex(isDarkMode = false))
        assertEquals("#FFB599", simple.badgeHex(isDarkMode = true))
        assertEquals("#FFFFFF", simple.badgeContent(isDarkMode = false))
        assertEquals("#5A1C00", simple.badgeContent(isDarkMode = true))
    }

    @Test
    fun latestBubbleActionKey_tracksNewestLogOrEvent() {
        assertNull(
            AppTraceNotificationService.latestBubbleActionKey(
                logs = emptyList(),
                events = emptyList(),
            ),
        )

        val log = NetworkLog(
            id = "req-1",
            url = "https://example.com/api/v2/users",
            method = "GET",
            statusCode = 200,
            requestTimeMillis = 1000L,
        )
        assertEquals(
            "log:req-1:200:1000",
            AppTraceNotificationService.latestBubbleActionKey(
                logs = listOf(log),
                events = emptyList(),
            ),
        )

        val event = TraceEvent(
            id = "evt-1",
            type = TraceEventType.CRASH,
            title = "NullPointerException",
            timestampMillis = 2000L,
        )
        assertEquals(
            "event:evt-1:2000",
            AppTraceNotificationService.latestBubbleActionKey(
                logs = listOf(log),
                events = listOf(event),
            ),
        )
    }

    @Test
    fun shouldShowBubblePeek_onlyTrueWhenAllowedAndNewActionArrives() {
        assertFalse(
            AppTraceNotificationService.shouldShowBubblePeek(
                allowPeek = false,
                latestActionKey = "log:req-1:200:1000",
                previousActionKey = null,
            ),
        )
        assertFalse(
            AppTraceNotificationService.shouldShowBubblePeek(
                allowPeek = true,
                latestActionKey = null,
                previousActionKey = null,
            ),
        )
        assertFalse(
            AppTraceNotificationService.shouldShowBubblePeek(
                allowPeek = true,
                latestActionKey = "log:req-1:200:1000",
                previousActionKey = "log:req-1:200:1000",
            ),
        )
        assertTrue(
            AppTraceNotificationService.shouldShowBubblePeek(
                allowPeek = true,
                latestActionKey = "log:req-2:201:1500",
                previousActionKey = "log:req-1:200:1000",
            ),
        )
    }

    @Test
    fun resolveBubbleSenderName_neverReturnsEmptyForMessagingStyle() {
        assertEquals(
            "App Trace",
            AppTraceNotificationService.resolveBubbleSenderName(
                peekTitle = "",
                fallbackName = "App Trace",
            ),
        )
        assertEquals(
            "App Trace",
            AppTraceNotificationService.resolveBubbleSenderName(
                peekTitle = "   ",
                fallbackName = "",
            ),
        )
        assertEquals(
            "GET 200 /users",
            AppTraceNotificationService.resolveBubbleSenderName(
                peekTitle = "GET 200 /users",
                fallbackName = "App Trace",
            ),
        )
    }
}
