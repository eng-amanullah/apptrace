package com.apptrace.logcat.utils

import java.util.Locale

data class LogcatEntry(
    val id: Long,
    val timestamp: String,
    val level: String,
    val tag: String,
    val message: String,
    val raw: String,
    val pid: Int? = null,
    val visitId: String? = null,
    val tid: Int? = null,
)

object LogcatParser {
    const val MAX_LINES = 500
    val LEVELS = listOf("ALL", "D", "I", "W", "E")

    private val threadTimeRegex = Regex(
        pattern = """^(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3})\s+(\d+)\s+(\d+)\s+([VDIWEAF])\s+(.+?)\s*:\s*(.*)$""",
    )

    private val timeRegex = Regex(
        pattern = """^(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3})\s+([VDIWEAF])/(.+?)\s*\(\s*(\d+)\):\s*(.*)$""",
    )

    private val systemNoiseExactTags = setOf(
        "Activity",
        "ActivityThread",
        "AppScoutStateMachine",
        "AssetManager",
        "AutofillManager",
        "BLASTBufferQueue",
        "Binder",
        "BpBinder",
        "BufferQueueConsumer",
        "BufferQueueProducer",
        "Choreographer",
        "CompatChangeReporter",
        "ComputilityLevel",
        "Configuration",
        "ContentCatcher",
        "ContentCatcherManager",
        "DecorView",
        "DecorViewImmersiveImpl",
        "DesktopModeFlags",
        "DisplayEventReceiver",
        "DisplayManager",
        "EGL_emulation",
        "ForceDark",
        "GraphicsEnvironment",
        "HWUI",
        "HandWritingStubImpl",
        "ImeTracker",
        "InputEventReceiver",
        "InputMethodManager",
        "InsetsAnimationCtrlImpl",
        "InsetsController",
        "InsetsSource",
        "InteractionJankMonitor",
        "Interceptor_Catcher",
        "LB",
        "MIUIInput",
        "MiInputConsumer",
        "MiuiMultiWindowUtils",
        "NativeTurboSchedManagerJni",
        "OpenGLRenderer",
        "PowerHalMgrImpl",
        "ProfileInstaller",
        "ResourceType",
        "Resources",
        "ScrollIdentify",
        "SettingTrigger",
        "Surface",
        "ViewContentFactory",
        "ViewRootImpl",
        "ViewRootImplStubImpl",
        "WindowOnBackDispatcher",
        "WmSystemUiDebug",
        "ashmem",
        "libc",
        "libEGL",
        "nativeloader",
    )

    private val systemNoisePrefixes = listOf(
        "VRI[",
        "ViewRootImpl",
        "BLASTBufferQueue",
        "BufferQueue",
        "Gralloc",
        "Adreno",
        "mali",
        "MIUI",
        "Miui",
        "PowerHal",
        "NativeTurboSched",
        "Insets",
        "DecorView",
        "ContentCatcher",
        "HandWriting",
        "WindowOnBack",
        "studio.",
    )

    private val artNoiseMessagePrefixes = listOf(
        "hiddenapi:",
        "Redefining intrinsic method",
        "Suspending all threads",
        "Background concurrent",
        "Explicit concurrent",
        "AssetManager2(",
        "Compiler allocated",
        "Late-enabling -Xcheck:jni",
        "Using CollectorType",
    )

    /**
     * Returns true for noisy Android OS / OEM framework tags emitted inside the host
     * app's own PID (e.g. `ViewRootImplStubImpl`, `MIUIInput`, `InsetsController`, `HWUI`,
     * `AppScoutStateMachine`, `studio.deploy`).
     */
    fun isSystemNoiseTag(tag: String): Boolean {
        if (tag in systemNoiseExactTags) return true
        return systemNoisePrefixes.any { prefix -> tag.startsWith(prefix = prefix) }
    }

    /**
     * Returns true for ART / VM / framework noise entries (tag or message) emitted inside
     * the host app's own PID.
     */
    fun isSystemNoise(entry: LogcatEntry): Boolean {
        if (isSystemNoiseTag(tag = entry.tag)) return true
        val msg = entry.message
        if (artNoiseMessagePrefixes.any { prefix -> msg.startsWith(prefix = prefix) }) return true
        if (msg.contains(other = "failed lock verification")) return true
        return false
    }

    fun parseLine(
        id: Long,
        line: String,
        targetPid: Int? = null,
    ): LogcatEntry? {
        val trimmed = line.trimEnd()
        if (trimmed.isEmpty() || trimmed.startsWith(prefix = "---------")) return null
        val threadMatch = threadTimeRegex.matchEntire(input = trimmed)
        if (threadMatch != null) {
            val parsedPid = threadMatch.groupValues[2].toIntOrNull()
            if (targetPid != null && parsedPid != targetPid) return null
            return LogcatEntry(
                id = id,
                timestamp = threadMatch.groupValues[1].substringAfter(delimiter = ' '),
                level = threadMatch.groupValues[4],
                tag = threadMatch.groupValues[5].trim(),
                message = threadMatch.groupValues[6],
                raw = trimmed,
                pid = parsedPid,
                tid = threadMatch.groupValues[3].toIntOrNull(),
            )
        }
        val match = timeRegex.matchEntire(input = trimmed)
        return if (match != null) {
            val parsedPid = match.groupValues[4].toIntOrNull()
            if (targetPid != null && parsedPid != targetPid) return null
            LogcatEntry(
                id = id,
                timestamp = match.groupValues[1].substringAfter(delimiter = ' '),
                level = match.groupValues[2],
                tag = match.groupValues[3].trim(),
                message = match.groupValues[5],
                raw = trimmed,
                pid = parsedPid,
            )
        } else {
            if (targetPid != null) return null
            LogcatEntry(
                id = id,
                timestamp = "",
                level = "D",
                tag = "Logcat",
                message = trimmed,
                raw = trimmed,
            )
        }
    }

    /**
     * Counts non-noise entries matching [searchQuery] grouped by the tabs in [LEVELS].
     * Fatal/Assert entries (`A`, `F`) roll up into the `E` bucket.
     */
    fun countByLevel(
        entries: List<LogcatEntry>,
        searchQuery: String = "",
    ): Map<String, Int> {
        val q = searchQuery.trim()
        val counts = mutableMapOf(
            "ALL" to 0,
            "D" to 0,
            "I" to 0,
            "W" to 0,
            "E" to 0,
        )
        entries.forEach { entry ->
            if (isSystemNoise(entry = entry)) return@forEach
            val queryOk = q.isEmpty() ||
                entry.tag.contains(other = q, ignoreCase = true) ||
                entry.message.contains(other = q, ignoreCase = true)
            if (!queryOk) return@forEach
            counts["ALL"] = (counts["ALL"] ?: 0) + 1
            val bucket = when (entry.level.uppercase(Locale.US)) {
                "A", "F", "E" -> "E"
                "W" -> "W"
                "I" -> "I"
                "D" -> "D"
                else -> null
            }
            if (bucket != null) {
                counts[bucket] = (counts[bucket] ?: 0) + 1
            }
        }
        return counts
    }

    /**
     * Returns true when [entryLevel] belongs to the selected Logcat [tabLevel] tab.
     * Fatal/Assert entries (`A`, `F`) roll up into the `E` tab.
     */
    fun matchesLevel(entryLevel: String, tabLevel: String): Boolean =
        tabLevel.equals(other = "ALL", ignoreCase = true) ||
            entryLevel.equals(other = tabLevel, ignoreCase = true) ||
            (tabLevel.equals(other = "E", ignoreCase = true) &&
                (entryLevel.equals(other = "A", ignoreCase = true) ||
                    entryLevel.equals(other = "F", ignoreCase = true)))
}
