package com.apptrace.core.service.notification

import com.apptrace.core.ui.theme.AppTraceBubbleAppearance
import com.apptrace.core.ui.theme.AppTraceBubbleLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
}
