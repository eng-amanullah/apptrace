package com.apptrace.data.repository

import android.content.Context
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.BubbleDockPosition
import com.apptrace.domain.model.BubbleSize
import com.apptrace.domain.model.BubbleViewMode
import com.apptrace.domain.model.FloatingMode
import com.apptrace.domain.model.ItemPosition
import com.apptrace.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import androidx.core.content.edit
import java.util.Locale

/**
 * SharedPreferences-backed [SettingsRepository] that persists all AppTrace
 * preferences (floating bubble visibility, confirm before clear, notification,
 * vibration, compact density, theme, language) across app restarts.
 */
class SharedPrefsSettingsRepository(context: Context) : SettingsRepository {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(value = readSettings())
    override val settings: StateFlow<AppTraceSettings> = _settings.asStateFlow()

    override fun update(transform: (AppTraceSettings) -> AppTraceSettings) {
        _settings.update { current ->
            val next = transform(current)
            saveSettings(next)
            next
        }
    }

    private fun readSettings(): AppTraceSettings {
        val langCode = prefs.getString(KEY_LANGUAGE, AppTraceLanguage.ENGLISH.code)
        val themeName = prefs.getString(KEY_THEME, AppTraceThemeMode.SYSTEM.name)
        val dockName = prefs.getString(KEY_DOCK, BubbleDockPosition.BOTTOM_RIGHT.name)
        val modeName = prefs.getString(KEY_FLOATING_MODE, FloatingMode.SYSTEM_BUBBLE.name)
        val sizeName = prefs.getString(KEY_BUBBLE_SIZE, BubbleSize.LARGE.name)
        val posName = prefs.getString(KEY_ACTION_ITEM_POSITION, ItemPosition.CENTER.name)
        val lastPosName = prefs.getString(KEY_LAST_ACTION_ITEM_POSITION, null)
        val parsedPos = ItemPosition.entries.firstOrNull { it.name == posName } ?: ItemPosition.CENTER
        val parsedLastPos = ItemPosition.entries
            .firstOrNull { (it.name == lastPosName) && (it != ItemPosition.OFF) }
            ?: parsedPos.takeIf { it != ItemPosition.OFF }
            ?: ItemPosition.CENTER
        val interfaceId = prefs.getString(KEY_INTERFACE_STYLE, AppTraceConstants.DEFAULT_INTERFACE_ID)
            ?.trim()
            ?.lowercase(Locale.US)
            ?.ifEmpty { null }
            ?: AppTraceConstants.DEFAULT_INTERFACE_ID

        return AppTraceSettings(
            language = AppTraceLanguage.entries.firstOrNull { it.code == langCode } ?: AppTraceLanguage.ENGLISH,
            themeMode = AppTraceThemeMode.entries.firstOrNull { it.name == themeName } ?: AppTraceThemeMode.SYSTEM,
            compactFeedEnabled = prefs.getBoolean(KEY_COMPACT_FEED_ENABLED, false),
            floatingBubbleEnabled = prefs.getBoolean(KEY_BUBBLE_ENABLED, false),
            autoCloseBubbleOnTaskRemoved = prefs.getBoolean(KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED, false),
            floatingMode = FloatingMode.entries.firstOrNull { it.name == modeName } ?: FloatingMode.SYSTEM_BUBBLE,
            bubbleSize = BubbleSize.entries.firstOrNull { it.name == sizeName } ?: BubbleSize.LARGE,
            bubbleViewMode = BubbleViewMode.FULL,
            biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false),
            biometricGracePeriodSeconds = prefs.getInt(KEY_BIOMETRIC_GRACE_SECONDS, 120).coerceAtLeast(minimumValue = 0),
            anrThresholdMinutes = prefs.getInt(KEY_ANR_THRESHOLD_MINUTES, 3).coerceAtLeast(minimumValue = 1),
            logRetentionMinutes = prefs.getInt(KEY_LOG_RETENTION_MINUTES, 1_440).coerceAtLeast(minimumValue = 1),
            persistentNotificationEnabled = prefs.getBoolean(KEY_NOTIFICATION_ENABLED, true),
            vibrateOnAlert = prefs.getBoolean(KEY_VIBRATE_ON_ALERT, true),
            confirmBeforeClear = prefs.getBoolean(KEY_CONFIRM_BEFORE_CLEAR, true),
            redactSensitiveHeaders = prefs.getBoolean(KEY_REDACT_SENSITIVE_HEADERS, true),
            groupHttpItemsEnabled = prefs.getBoolean(KEY_GROUP_HTTP_ITEMS, false),
            groupEventItemsEnabled = prefs.getBoolean(KEY_GROUP_EVENT_ITEMS, false),
            groupCrashItemsEnabled = prefs.getBoolean(KEY_GROUP_CRASH_ITEMS, false),
            groupAnrItemsEnabled = prefs.getBoolean(KEY_GROUP_ANR_ITEMS, false),
            groupMockItemsEnabled = prefs.getBoolean(KEY_GROUP_MOCK_ITEMS, true),
            groupLifecycleItemsEnabled = prefs.getBoolean(KEY_GROUP_LIFECYCLE_ITEMS, false),
            groupRecompositionItemsEnabled = prefs.getBoolean(KEY_GROUP_RECOMPOSITION_ITEMS, false),
            groupLeaksItemsEnabled = prefs.getBoolean(KEY_GROUP_LEAKS_ITEMS, false),
            groupLogcatItemsEnabled = prefs.getBoolean(KEY_GROUP_LOGCAT_ITEMS, false),
            groupCurlItemsEnabled = prefs.getBoolean(KEY_GROUP_CURL_ITEMS, false),
            bubbleDockPosition = BubbleDockPosition.entries.firstOrNull { it.name == dockName }
                ?: BubbleDockPosition.BOTTOM_RIGHT,
            actionItemPosition = parsedPos,
            lastActionItemPosition = parsedLastPos,
            interfaceId = interfaceId,
            externalBackupEnabled = prefs.getBoolean(KEY_EXTERNAL_BACKUP_ENABLED, false),
            autoBackupOnEveryAction = prefs.getBoolean(KEY_AUTO_BACKUP_ON_EVERY_ACTION, false),
            externalBackupTreeUri = prefs.getString(KEY_EXTERNAL_BACKUP_TREE_URI, "").orEmpty(),
            lastBackupTimestampMillis = prefs.getLong(KEY_LAST_BACKUP_TIMESTAMP_MILLIS, 0L)
                .coerceAtLeast(minimumValue = 0L),
        )
    }

    private fun saveSettings(s: AppTraceSettings) {
        prefs.edit {
            putString(KEY_LANGUAGE, s.language.code)
                .putString(KEY_THEME, s.themeMode.name)
                .putBoolean(KEY_COMPACT_FEED_ENABLED, s.compactFeedEnabled)
                .putBoolean(KEY_BUBBLE_ENABLED, s.floatingBubbleEnabled)
                .putBoolean(KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED, s.autoCloseBubbleOnTaskRemoved)
                .putString(KEY_FLOATING_MODE, s.floatingMode.name)
                .putString(KEY_BUBBLE_SIZE, s.bubbleSize.name)
                .putString(KEY_BUBBLE_VIEW_MODE, s.bubbleViewMode.name)
                .putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, s.biometricLockEnabled)
                .putInt(KEY_BIOMETRIC_GRACE_SECONDS, s.biometricGracePeriodSeconds)
                .putInt(KEY_ANR_THRESHOLD_MINUTES, s.anrThresholdMinutes)
                .putInt(KEY_LOG_RETENTION_MINUTES, s.logRetentionMinutes)
                .putBoolean(KEY_NOTIFICATION_ENABLED, s.persistentNotificationEnabled)
                .putBoolean(KEY_VIBRATE_ON_ALERT, s.vibrateOnAlert)
                .putBoolean(KEY_CONFIRM_BEFORE_CLEAR, s.confirmBeforeClear)
                .putBoolean(KEY_REDACT_SENSITIVE_HEADERS, s.redactSensitiveHeaders)
                .putBoolean(KEY_GROUP_HTTP_ITEMS, s.groupHttpItemsEnabled)
                .putBoolean(KEY_GROUP_EVENT_ITEMS, s.groupEventItemsEnabled)
                .putBoolean(KEY_GROUP_CRASH_ITEMS, s.groupCrashItemsEnabled)
                .putBoolean(KEY_GROUP_ANR_ITEMS, s.groupAnrItemsEnabled)
                .putBoolean(KEY_GROUP_MOCK_ITEMS, s.groupMockItemsEnabled)
                .putBoolean(KEY_GROUP_LIFECYCLE_ITEMS, s.groupLifecycleItemsEnabled)
                .putBoolean(KEY_GROUP_RECOMPOSITION_ITEMS, s.groupRecompositionItemsEnabled)
                .putBoolean(KEY_GROUP_LEAKS_ITEMS, s.groupLeaksItemsEnabled)
                .putBoolean(KEY_GROUP_LOGCAT_ITEMS, s.groupLogcatItemsEnabled)
                .putBoolean(KEY_GROUP_CURL_ITEMS, s.groupCurlItemsEnabled)
                .putString(KEY_DOCK, s.bubbleDockPosition.name)
                .putString(KEY_ACTION_ITEM_POSITION, s.actionItemPosition.name)
                .putString(
                    KEY_LAST_ACTION_ITEM_POSITION,
                    (s.lastActionItemPosition.takeIf { it != ItemPosition.OFF }
                        ?: s.actionItemPosition.takeIf { it != ItemPosition.OFF }
                        ?: ItemPosition.CENTER).name,
                )
                .putString(KEY_INTERFACE_STYLE, s.interfaceId.trim().lowercase(Locale.US))
                .putBoolean(KEY_EXTERNAL_BACKUP_ENABLED, s.externalBackupEnabled)
                .putBoolean(KEY_AUTO_BACKUP_ON_EVERY_ACTION, s.autoBackupOnEveryAction)
                .putString(KEY_EXTERNAL_BACKUP_TREE_URI, s.externalBackupTreeUri)
                .putLong(KEY_LAST_BACKUP_TIMESTAMP_MILLIS, s.lastBackupTimestampMillis)
        }
    }

    companion object {
        private const val PREFS_NAME = "apptrace_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_COMPACT_FEED_ENABLED = "compact_feed_enabled"
        private const val KEY_BUBBLE_ENABLED = "floating_bubble_enabled"
        private const val KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED = "auto_close_bubble_on_task_removed"
        private const val KEY_FLOATING_MODE = "floating_mode"
        private const val KEY_BUBBLE_SIZE = "bubble_size"
        private const val KEY_BUBBLE_VIEW_MODE = "bubble_view_mode"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
        private const val KEY_BIOMETRIC_GRACE_SECONDS = "biometric_grace_seconds"
        private const val KEY_ANR_THRESHOLD_MINUTES = "anr_threshold_minutes"
        private const val KEY_LOG_RETENTION_MINUTES = "log_retention_minutes"
        private const val KEY_NOTIFICATION_ENABLED = "persistent_notification_enabled"
        private const val KEY_VIBRATE_ON_ALERT = "vibrate_on_alert"
        private const val KEY_CONFIRM_BEFORE_CLEAR = "confirm_before_clear"
        private const val KEY_REDACT_SENSITIVE_HEADERS = "redact_sensitive_headers"
        private const val KEY_GROUP_HTTP_ITEMS = "group_http_items_enabled"
        private const val KEY_GROUP_EVENT_ITEMS = "group_event_items_enabled"
        private const val KEY_GROUP_CRASH_ITEMS = "group_crash_items_enabled"
        private const val KEY_GROUP_ANR_ITEMS = "group_anr_items_enabled"
        private const val KEY_GROUP_MOCK_ITEMS = "group_mock_items_enabled"
        private const val KEY_GROUP_LIFECYCLE_ITEMS = "group_lifecycle_items_enabled"
        private const val KEY_GROUP_RECOMPOSITION_ITEMS = "group_recomposition_items_enabled"
        private const val KEY_GROUP_LEAKS_ITEMS = "group_leaks_items_enabled"
        private const val KEY_GROUP_LOGCAT_ITEMS = "group_logcat_items_enabled"
        private const val KEY_GROUP_CURL_ITEMS = "group_curl_items_enabled"
        private const val KEY_DOCK = "bubble_dock_position"
        private const val KEY_ACTION_ITEM_POSITION = "action_item_position"
        private const val KEY_LAST_ACTION_ITEM_POSITION = "last_action_item_position"
        private const val KEY_INTERFACE_STYLE = "interface_style"
        private const val KEY_EXTERNAL_BACKUP_ENABLED = "external_backup_enabled"
        private const val KEY_AUTO_BACKUP_ON_EVERY_ACTION = "auto_backup_on_every_action"
        private const val KEY_EXTERNAL_BACKUP_TREE_URI = "external_backup_tree_uri"
        private const val KEY_LAST_BACKUP_TIMESTAMP_MILLIS = "last_backup_timestamp_millis"
    }
}
