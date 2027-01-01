package com.apptrace.feature.settings.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.settings.contract.SettingsEvent
import kotlinx.coroutines.launch

private const val SETTINGS_NOTIFICATION_REQUEST_CODE = 7102

private fun findActivity(context: android.content.Context): Activity? =
    generateSequence(context) { (it as? ContextWrapper)?.baseContext }
        .filterIsInstance<Activity>()
        .firstOrNull()

/**
 * Stateful Route for the Settings tab.
 * Owns [SettingsViewModel] and lifecycle/permission hooks; delegates pure UI to [SettingsContent].
 */
@SuppressLint("InlinedApi")
@Composable
fun SettingsTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.state.collectAsState()
    val currentBackupTreeUri by rememberUpdatedState(newValue = state.settings.externalBackupTreeUri)
    val backupFileName = remember {
        InspectorActivityHolder.backupFileNameProvider?.invoke()
            ?: "${AppTraceConstants.EXTERNAL_BACKUP_FILE_PREFIX}app${AppTraceConstants.EXTERNAL_BACKUP_FILE_SUFFIX}"
    }

    val runTreeBackup: (String) -> Unit = { treeUri ->
        val saver = InspectorActivityHolder.onSaveBackupToTree
        if (saver != null) {
            viewModel.onEvent(event = SettingsEvent.SetBackupBusy(backingUp = true))
            scope.launch {
                val result = saver(treeUri)
                viewModel.onEvent(event = SettingsEvent.SetBackupBusy(backingUp = false))
                result.onSuccess {
                    AppTraceMessageBus.show(
                        text = context.getString(
                            R.string.apptrace_settings_external_backup_saved_toast,
                            backupFileName,
                        ),
                        isLong = false,
                    )
                }.onFailure { err ->
                    AppTraceMessageBus.show(
                        text = context.getString(
                            R.string.apptrace_settings_external_backup_failed_toast,
                            err.message ?: "Unknown error",
                        ),
                        isLong = true,
                    )
                }
            }
        }
    }



    LaunchedEffect(key1 = context, key2 = state.settings.externalBackupTreeUri) {
        viewModel.onEvent(
            event = SettingsEvent.SyncPermissions(
                notifGranted = AppTracePermissionUtils.hasNotificationPermission(context = context),
                overlayGranted = AppTracePermissionUtils.canDrawOverlays(context = context),
            ),
        )
        val hasBackupPerm = InspectorActivityHolder.hasBackupTreePermissionProvider
            ?.invoke(state.settings.externalBackupTreeUri) == true
        viewModel.onEvent(event = SettingsEvent.SyncBackupPermission(valid = hasBackupPerm))
    }

    var lastNotifRequestAtMs by remember {
        mutableLongStateOf(value = 0L)
    }

    val requestNotifPermission: () -> Unit = {
        val activity = findActivity(context = context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
            lastNotifRequestAtMs = System.currentTimeMillis()
            runCatching {
                activity.requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    SETTINGS_NOTIFICATION_REQUEST_CODE,
                )
            }.onFailure {
                lastNotifRequestAtMs = 0L
                AppTracePermissionUtils.openNotificationSettings(context = context)
            }
        } else {
            AppTracePermissionUtils.openNotificationSettings(context = context)
        }
    }

    DisposableEffect(key1 = lifecycleOwner, key2 = context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val notifGranted = AppTracePermissionUtils.hasNotificationPermission(context = context)
                val overlayGranted = AppTracePermissionUtils.canDrawOverlays(context = context)
                if (lastNotifRequestAtMs > 0L) {
                    val elapsedMs = System.currentTimeMillis() - lastNotifRequestAtMs
                    lastNotifRequestAtMs = 0L
                    viewModel.onEvent(
                        event = SettingsEvent.NotificationPermissionResult(
                            granted = notifGranted,
                            systemEnabled = notifGranted,
                        ),
                    )
                    // If Android returned immediately without displaying a dialog, permission is
                    // permanently denied — take the user directly to system notification settings.
                    if (!notifGranted && elapsedMs < 500L) {
                        AppTracePermissionUtils.openNotificationSettings(context = context)
                    }
                }
                viewModel.onEvent(
                    event = SettingsEvent.SyncPermissions(
                        notifGranted = notifGranted,
                        overlayGranted = overlayGranted,
                        onIntent = onIntent,
                    ),
                )
                val hasBackupPerm = InspectorActivityHolder.hasBackupTreePermissionProvider
                    ?.invoke(currentBackupTreeUri) == true
                viewModel.onEvent(event = SettingsEvent.SyncBackupPermission(valid = hasBackupPerm))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer = observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer = observer) }
    }

    LaunchedEffect(key1 = Unit) {
        InspectorActivityHolder.onBackupTreeSelected = { uriString ->
            onIntent(
                InspectorIntent.UpdateSettings { cur ->
                    cur.copy(
                        externalBackupEnabled = true,
                        externalBackupTreeUri = uriString,
                    )
                },
            )
            val valid = InspectorActivityHolder.hasBackupTreePermissionProvider?.invoke(uriString) ?: true
            viewModel.onEvent(event = SettingsEvent.SyncBackupPermission(valid = valid))
            runTreeBackup(uriString)
        }
        InspectorActivityHolder.onBackupDocumentCreated = { uriString ->
            val saver = InspectorActivityHolder.onSaveBackupToDocument
            if (saver != null) {
                viewModel.onEvent(event = SettingsEvent.SetBackupBusy(backingUp = true))
                scope.launch {
                    val result = saver(uriString)
                    viewModel.onEvent(event = SettingsEvent.SetBackupBusy(backingUp = false))
                    result.onSuccess {
                        AppTraceMessageBus.show(
                            text = context.getString(
                                R.string.apptrace_settings_external_backup_saved_toast,
                                backupFileName,
                            ),
                            isLong = false,
                        )
                    }.onFailure { err ->
                        AppTraceMessageBus.show(
                            text = context.getString(
                                R.string.apptrace_settings_external_backup_failed_toast,
                                err.message ?: "Unknown error",
                            ),
                            isLong = true,
                        )
                    }
                }
            }
        }
        InspectorActivityHolder.onBackupDocumentOpened = { uriString ->
            val restorer = InspectorActivityHolder.onRestoreBackupFromDocument
            if (restorer != null) {
                viewModel.onEvent(event = SettingsEvent.SetBackupBusy(restoring = true))
                scope.launch {
                    val result = restorer(uriString)
                    viewModel.onEvent(event = SettingsEvent.SetBackupBusy(restoring = false))
                    result.onSuccess { count ->
                        AppTraceMessageBus.show(
                            text = context.getString(
                                R.string.apptrace_settings_external_backup_restored_toast,
                                count,
                            ),
                            isLong = true,
                        )
                    }.onFailure { err ->
                        AppTraceMessageBus.show(
                            text = context.getString(
                                R.string.apptrace_settings_external_backup_restore_failed_toast,
                                err.message ?: "Invalid file",
                            ),
                            isLong = true,
                        )
                    }
                }
            }
        }
    }

    SettingsContent(
        settings = state.settings,
        uiState = uiState,
        palette = palette,
        initialScrollIndex = viewModel.scrollIndex,
        initialScrollOffset = viewModel.scrollOffset,
        onScrollChanged = { index, offset ->
            viewModel.scrollIndex = index
            viewModel.scrollOffset = offset
        },
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
        onToggleBubble = { enable ->
            viewModel.onEvent(
                event = SettingsEvent.ToggleBubble(
                    enable = enable,
                    hasNotifPermission = AppTracePermissionUtils.hasNotificationPermission(context = context),
                    hasOverlayPermission = AppTracePermissionUtils.canDrawOverlays(context = context),
                    onIntent = onIntent,
                ),
            )
        },
        onToggleBiometricLock = { enable ->
            if (enable) {
                if (!AppTracePermissionUtils.canAuthenticateBiometric(context = context)) {
                    AppTraceMessageBus.show(
                        text = context.getString(R.string.apptrace_lock_not_available),
                        isLong = false,
                    )
                } else {
                    AppTracePermissionUtils.authenticateBiometric(
                        context = context,
                        title = context.getString(R.string.apptrace_lock_title),
                        subtitle = context.getString(R.string.apptrace_settings_biometric_enable_prompt),
                        fallbackError = context.getString(R.string.apptrace_lock_error),
                        onSuccess = {
                            onIntent(
                                InspectorIntent.UpdateSettings(
                                    transform = { cur -> cur.copy(biometricLockEnabled = true) },
                                ),
                            )
                        },
                        onError = { message ->
                            AppTraceMessageBus.show(text = message, isLong = false)
                        },
                    )
                }
            } else {
                AppTracePermissionUtils.authenticateBiometric(
                    context = context,
                    title = context.getString(R.string.apptrace_lock_title),
                    subtitle = context.getString(R.string.apptrace_settings_biometric_disable_prompt),
                    fallbackError = context.getString(R.string.apptrace_lock_error),
                    onSuccess = {
                        onIntent(
                            InspectorIntent.UpdateSettings(
                                transform = { cur -> cur.copy(biometricLockEnabled = false) },
                            ),
                        )
                    },
                    onError = { message ->
                        AppTraceMessageBus.show(text = message, isLong = false)
                    },
                )
            }
        },
        onNotificationAction = {
            viewModel.onEvent(event = SettingsEvent.DismissNotificationPermissionSheet)
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.notifDeniedOnce ->
                    requestNotifPermission()
                else -> AppTracePermissionUtils.openNotificationSettings(context = context)
            }
        },
        onOpenOverlaySettings = {
            viewModel.onEvent(event = SettingsEvent.MarkPendingEnableBubble)
            viewModel.onEvent(event = SettingsEvent.DismissOverlayPermissionSheet)
            val hasOverlay = AppTracePermissionUtils.canDrawOverlays(context = context)
            val hasNotif = AppTracePermissionUtils.hasNotificationPermission(context = context)
            when {
                !hasOverlay -> AppTracePermissionUtils.openOverlaySettings(context = context)
                !hasNotif -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.notifDeniedOnce) {
                        requestNotifPermission()
                    } else {
                        AppTracePermissionUtils.openNotificationSettings(context = context)
                    }
                }
            }
        },
        onToggleBackup = { enabled ->
            if (enabled) {
                val activity = findActivity(context = context)
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                    putExtra(Intent.EXTRA_TITLE, AppTraceConstants.EXTERNAL_BACKUP_DEFAULT_FOLDER)
                }
                if (activity != null) {
                    runCatching {
                        activity.startActivityForResult(intent, 4001)
                    }.onFailure {
                        runCatching {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    }
                } else {
                    runCatching {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }
            } else {
                InspectorActivityHolder.onDisableExternalBackup?.invoke()
                viewModel.onEvent(event = SettingsEvent.SyncBackupPermission(valid = false))
            }
        },
        onChangeBackupFolder = {
            val activity = findActivity(context = context)
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                putExtra(Intent.EXTRA_TITLE, AppTraceConstants.EXTERNAL_BACKUP_DEFAULT_FOLDER)
            }
            if (activity != null) {
                runCatching {
                    activity.startActivityForResult(intent, 4001)
                }.onFailure {
                    runCatching {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }
            } else {
                runCatching {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            }
        },
        onBackupNow = {
            val treeUri = state.settings.externalBackupTreeUri
            if (treeUri.isNotBlank() && uiState.backupFolderPermissionValid) {
                runTreeBackup(treeUri)
            } else {
                val activity = findActivity(context = context)
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = AppTraceConstants.MIME_JSON
                    putExtra(Intent.EXTRA_TITLE, backupFileName)
                }
                if (activity != null) {
                    runCatching {
                        activity.startActivityForResult(intent, 4002)
                    }.onFailure {
                        runCatching {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    }
                } else {
                    runCatching {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }
            }
        },
        onRestoreBackup = {
            val activity = findActivity(context = context)
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = AppTraceConstants.MIME_ANY
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(AppTraceConstants.MIME_JSON, AppTraceConstants.MIME_ANY))
            }
            if (activity != null) {
                runCatching {
                    activity.startActivityForResult(intent, 4003)
                }.onFailure {
                    runCatching {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }
            } else {
                runCatching {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            }
        },
        onClearBackup = {
            viewModel.onEvent(event = SettingsEvent.OpenClearBackupSheet)
        },
        onConfirmClearBackup = {
            viewModel.onEvent(event = SettingsEvent.DismissClearBackupSheet)
            val treeUri = state.settings.externalBackupTreeUri
            if (treeUri.isNotBlank() && uiState.backupFolderPermissionValid) {
                val deleter = InspectorActivityHolder.onDeleteBackupFromTree
                if (deleter != null) {
                    viewModel.onEvent(event = SettingsEvent.SetBackupBusy(clearing = true))
                    scope.launch {
                        val result = deleter(treeUri)
                        viewModel.onEvent(event = SettingsEvent.SetBackupBusy(clearing = false))
                        result.onSuccess { deleted ->
                            AppTraceMessageBus.show(
                                text = context.getString(
                                    if (deleted) {
                                        R.string.apptrace_settings_external_backup_cleared_toast
                                    } else {
                                        R.string.apptrace_settings_external_backup_not_found_toast
                                    },
                                ),
                                isLong = false,
                            )
                        }.onFailure { err ->
                            AppTraceMessageBus.show(
                                text = context.getString(
                                    R.string.apptrace_settings_external_backup_clear_failed_toast,
                                    err.message ?: "Unknown error",
                                ),
                                isLong = true,
                            )
                        }
                    }
                }
            }
        },
    )
}
