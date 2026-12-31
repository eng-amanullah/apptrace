package com.apptrace.feature.settings.contract

import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * UI state for [com.apptrace.feature.settings.ui.SettingsTab].
 */
data class SettingsState(
    val notifGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val notifDeniedOnce: Boolean = false,
    val showNotificationPermissionSheet: Boolean = false,
    val showOverlayPermissionSheet: Boolean = false,
    val pendingEnableNotification: Boolean = false,
    val pendingEnableBubble: Boolean = false,
    val backupFolderPermissionValid: Boolean = false,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val isClearingBackup: Boolean = false,
    val showClearBackupSheet: Boolean = false,
)

/**
 * User events for [com.apptrace.feature.settings.ui.SettingsTab].
 */
sealed interface SettingsEvent {
    data class SyncPermissions(
        val notifGranted: Boolean,
        val overlayGranted: Boolean,
        val onIntent: ((intent: InspectorIntent) -> Unit)? = null,
    ) : SettingsEvent

    data class SyncBackupPermission(val valid: Boolean) : SettingsEvent
    data class SetBackupBusy(
        val backingUp: Boolean = false,
        val restoring: Boolean = false,
        val clearing: Boolean = false,
    ) : SettingsEvent

    data object OpenClearBackupSheet : SettingsEvent
    data object DismissClearBackupSheet : SettingsEvent

    data class NotificationPermissionResult(
        val granted: Boolean,
        val systemEnabled: Boolean,
    ) : SettingsEvent

    data object MarkPendingEnableBubble : SettingsEvent
    data object OpenNotificationPermissionSheet : SettingsEvent
    data object DismissNotificationPermissionSheet : SettingsEvent
    data object OpenOverlayPermissionSheet : SettingsEvent
    data object DismissOverlayPermissionSheet : SettingsEvent

    data class ToggleBubble(
        val enable: Boolean,
        val hasNotifPermission: Boolean,
        val hasOverlayPermission: Boolean,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : SettingsEvent
}
