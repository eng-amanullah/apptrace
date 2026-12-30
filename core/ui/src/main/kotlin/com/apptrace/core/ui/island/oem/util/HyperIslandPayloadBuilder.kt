package com.apptrace.core.ui.island.oem.util

import android.content.Context
import android.provider.Settings
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.util.IslandDisplayFormatter

/**
 * Builds Xiaomi HyperOS 3+ Focus Notification (`miui.focus.param`) payloads for
 * native HyperIsland / Super Island rendering when permitted by the device ROM.
 */
internal object HyperIslandPayloadBuilder {

    const val EXTRA_FOCUS_PARAM = "miui.focus.param"
    const val EXTRA_FOCUS_PICS = "miui.focus.pics"
    const val KEY_PIC_LOGO = "miui.focus.pic_logo"
    const val MIN_ISLAND_PROTOCOL = 3

    private const val SETTING_FOCUS_PROTOCOL = "notification_focus_protocol"

    /** Returns the device's HyperOS Focus Notification protocol version (3+ supports HyperIsland). */
    fun getProtocolVersion(context: Context): Int {
        return runCatching {
            Settings.System.getInt(context.contentResolver, SETTING_FOCUS_PROTOCOL, 0)
        }.getOrDefault(0)
    }

    /** Returns true if this device runs HyperOS 3+ with HyperIsland protocol support. */
    fun isHyperIslandSupported(context: Context): Boolean {
        return getProtocolVersion(context) >= MIN_ISLAND_PROTOCOL
    }

    /**
     * Serializes a concise HyperIsland `param_v2` JSON payload for [event].
     */
    fun buildJson(
        event: AppTraceIslandEvent,
        eventCount: Int,
        timeoutSeconds: Int = 60,
    ): String {
        val labels = IslandDisplayFormatter.formatCompactLabels(
            event = event,
            eventCount = eventCount,
        )
        val highlightColor = accentHexFor(event.category)
        val left = escapeJson(labels.leftLabel)
        val right = escapeJson(labels.rightLabel)
        val title = escapeJson(event.title.take(n = 64))
        val content = escapeJson(event.subtitle.ifBlank { event.category.name }.take(n = 120))
        val ticker = escapeJson("${labels.leftLabel} ${labels.rightLabel}".trim())

        return """{"param_v2":{"protocol":1,"business":"apptrace_debug","islandFirstFloat":false,"enableFloat":false,"updatable":true,"timeout":30,"filterWhenNoPermission":false,"ticker":"$ticker","tickerPic":"$KEY_PIC_LOGO","param_island":{"islandProperty":1,"islandOrder":false,"islandTimeout":$timeoutSeconds,"dismissIsland":false,"highlightColor":"$highlightColor","bigIslandArea":{"imageTextInfoLeft":{"type":1,"picInfo":{"type":1,"pic":"$KEY_PIC_LOGO"},"textInfo":{"frontTitle":"$left","title":"$right","useHighLight":true}}},"smallIslandArea":{"picInfo":{"type":1,"pic":"$KEY_PIC_LOGO"}}},"baseInfo":{"type":2,"title":"$title","content":"$content","colorTitle":"$highlightColor"}}}"""
    }

    private fun escapeJson(raw: String): String {
        val out = StringBuilder(raw.length + 8)
        raw.forEach { ch ->
            when (ch) {
                '\\' -> out.append("\\\\")
                '"' -> out.append("\\\"")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    private fun accentHexFor(category: AppTraceIslandCategory): String {
        return when (category) {
            AppTraceIslandCategory.CRASH,
            AppTraceIslandCategory.ANR,
            AppTraceIslandCategory.HTTP_ERROR,
            -> "#FF6B6B"

            AppTraceIslandCategory.HTTP_SUCCESS -> "#34D399"
            AppTraceIslandCategory.MOCK -> "#FBBF24"
            AppTraceIslandCategory.PERFORMANCE,
            AppTraceIslandCategory.DATABASE,
            -> "#38BDF8"

            AppTraceIslandCategory.ANALYTICS -> "#818CF8"
        }
    }
}
