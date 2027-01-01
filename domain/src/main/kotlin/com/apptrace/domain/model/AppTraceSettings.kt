package com.apptrace.domain.model

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.language.AppTraceLanguage
import kotlinx.serialization.Serializable

@Serializable
enum class BubbleDockPosition {
    BOTTOM_RIGHT,
    BOTTOM_LEFT,
    RIGHT_EDGE,
}

@Serializable
enum class ItemPosition(val label: String) {
    OFF(label = "Off"),
    TOP(label = "Top"),
    CENTER(label = "Center"),
    BOTTOM(label = "Bottom"),
}

@Serializable
enum class AppTraceThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class FloatingMode {
    IN_APP_OVERLAY,
    SYSTEM_BUBBLE,
}

@Serializable
enum class BubbleSize(val heightDp: Int) {
    SMALL(heightDp = 480),
    MEDIUM(heightDp = 600),
    LARGE(heightDp = 760),
}

@Serializable
enum class BubbleViewMode {
    COMPACT,
    FULL,
}

/** Simulated network condition applied by `AppTraceOkHttpInterceptor`. */
@Serializable
enum class NetworkSimulationMode(
    val label: String,
    val latencyMs: Long = 0L,
    val failOffline: Boolean = false,
    val failStatusCode: Int? = null,
    val failFlaky: Boolean = false,
) {
    NONE(label = "Off"),
    ULTRA_5G(label = "5G", latencyMs = 15L),
    FAST_4G(label = "4G", latencyMs = 100L),
    FAST_3G(label = "Fast 3G", latencyMs = 500L),
    SLOW_3G(label = "Slow 3G", latencyMs = 1_500L),
    FAST_2G(label = "Fast 2G", latencyMs = 2_500L),
    SLOW_2G(label = "Slow 2G", latencyMs = 4_000L),
    HIGH_LATENCY(label = "Satellite (5s)", latencyMs = 5_000L),
    FLAKY_NETWORK(label = "Flaky (50%)", failFlaky = true),
    SERVER_400(label = "HTTP 400", failStatusCode = 400),
    SERVER_401(label = "HTTP 401", failStatusCode = 401),
    SERVER_403(label = "HTTP 403", failStatusCode = 403),
    SERVER_404(label = "HTTP 404", failStatusCode = 404),
    SERVER_429(label = "HTTP 429", failStatusCode = 429),
    SERVER_500(label = "HTTP 500", failStatusCode = 500),
    SERVER_502(label = "HTTP 502", failStatusCode = 502),
    SERVER_503(label = "HTTP 503", failStatusCode = 503),
    SERVER_504(label = "HTTP 504", failStatusCode = 504),
    OFFLINE(label = "Offline", failOffline = true),
}

/** Persistent UI settings for the AppTrace Inspector Hub. */
@Serializable
data class AppTraceSettings(
    val language: AppTraceLanguage = AppTraceLanguage.ENGLISH,
    val themeMode: AppTraceThemeMode = AppTraceThemeMode.SYSTEM,
    val compactFeedEnabled: Boolean = false,
    val floatingBubbleEnabled: Boolean = false,
    val autoCloseBubbleOnTaskRemoved: Boolean = false,
    val floatingMode: FloatingMode = FloatingMode.SYSTEM_BUBBLE,
    val bubbleSize: BubbleSize = BubbleSize.LARGE,
    val bubbleViewMode: BubbleViewMode = BubbleViewMode.COMPACT,
    val biometricLockEnabled: Boolean = false,
    val biometricGracePeriodSeconds: Int = 120,
    val anrThresholdMinutes: Int = 3,
    val logRetentionMinutes: Int = AppTraceConstants.DEFAULT_LOG_RETENTION_MINUTES,
    val persistentNotificationEnabled: Boolean = true,
    val vibrateOnAlert: Boolean = true,
    val confirmBeforeClear: Boolean = true,
    val redactSensitiveHeaders: Boolean = true,
    val groupHttpItemsEnabled: Boolean = false,
    val groupEventItemsEnabled: Boolean = false,
    val groupCrashItemsEnabled: Boolean = false,
    val groupAnrItemsEnabled: Boolean = false,
    val groupMockItemsEnabled: Boolean = true,
    val groupLifecycleItemsEnabled: Boolean = false,
    val groupRecompositionItemsEnabled: Boolean = false,
    val groupLeaksItemsEnabled: Boolean = false,
    val groupLogcatItemsEnabled: Boolean = false,
    val groupCurlItemsEnabled: Boolean = false,
    val bubbleDockPosition: BubbleDockPosition = BubbleDockPosition.BOTTOM_RIGHT,
    val actionItemPosition: ItemPosition = ItemPosition.CENTER,
    val lastActionItemPosition: ItemPosition = ItemPosition.CENTER,
    val networkSimulationMode: NetworkSimulationMode = NetworkSimulationMode.NONE,
    val interfaceId: String = AppTraceConstants.DEFAULT_INTERFACE_ID,
    val externalBackupEnabled: Boolean = false,
    val autoBackupOnEveryAction: Boolean = false,
    val externalBackupTreeUri: String = "",
    val lastBackupTimestampMillis: Long = 0L,
)

/** Updates [AppTraceSettings.actionItemPosition] while caching the last visible selection. */
fun AppTraceSettings.withScrollJumpEnabled(enabled: Boolean): AppTraceSettings =
    if (enabled) {
        val restored = when {
            actionItemPosition != ItemPosition.OFF -> actionItemPosition
            lastActionItemPosition != ItemPosition.OFF -> lastActionItemPosition
            else -> ItemPosition.CENTER
        }
        copy(
            actionItemPosition = restored,
            lastActionItemPosition = restored,
        )
    } else {
        copy(
            lastActionItemPosition = actionItemPosition.takeIf { it != ItemPosition.OFF }
                ?: lastActionItemPosition,
            actionItemPosition = ItemPosition.OFF,
        )
    }

/** Selects a scroll jump [position] and caches it when it is not [ItemPosition.OFF]. */
fun AppTraceSettings.withScrollJumpPosition(position: ItemPosition): AppTraceSettings =
    copy(
        actionItemPosition = position,
        lastActionItemPosition = position.takeIf { it != ItemPosition.OFF }
            ?: lastActionItemPosition,
    )
