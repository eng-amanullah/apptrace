package com.apptrace.feature.settings.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatBackupTimestamp(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.US)
    return formatter.format(Date(timestampMillis))
}

/**
 * Settings section for opt-in Storage Access Framework backup & restore.
 * Disabled by default; lets users keep App Trace data outside the host app sandbox
 * so it can be restored after `App Info → Clear Data`.
 */
@Composable
internal fun ExternalBackupSection(
    enabled: Boolean,
    folderPermissionValid: Boolean,
    lastBackupTimestampMillis: Long,
    isBackingUp: Boolean,
    isRestoring: Boolean,
    isClearing: Boolean,
    palette: AppTracePalette,
    onToggleBackup: (enabled: Boolean) -> Unit,
    onChangeFolder: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearBackup: () -> Unit,
) {
    val needsReconnect = enabled && !folderPermissionValid
    val subtitle = when {
        !enabled -> stringResource(id = R.string.apptrace_settings_external_backup_off_subtitle)
        needsReconnect -> stringResource(id = R.string.apptrace_settings_external_backup_reconnect_subtitle)
        else -> stringResource(id = R.string.apptrace_settings_external_backup_on_subtitle)
    }
    val statusLabel = when {
        !enabled -> stringResource(id = R.string.apptrace_settings_external_backup_status_off)
        needsReconnect -> stringResource(id = R.string.apptrace_settings_external_backup_status_reconnect)
        else -> stringResource(id = R.string.apptrace_settings_external_backup_status_on)
    }
    val isBusy = isBackingUp || isRestoring || isClearing

    SettingsSection(
        title = stringResource(id = R.string.apptrace_settings_backup_section),
        palette = palette,
    ) {
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_external_backup_title),
            subtitle = subtitle,
            statusLabel = statusLabel,
            statusIsPositive = enabled && folderPermissionValid,
            checked = enabled,
            palette = palette,
            onCheckedChange = onToggleBackup,
            actionLinkLabel = if (enabled) {
                stringResource(id = R.string.apptrace_settings_external_backup_change_folder)
            } else {
                null
            },
            onActionLinkClick = if (enabled) onChangeFolder else null,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        ) {
            if (lastBackupTimestampMillis > 0L) {
                Text(
                    text = stringResource(
                        id = R.string.apptrace_settings_external_backup_last_saved,
                        formatBackupTimestamp(timestampMillis = lastBackupTimestampMillis),
                    ),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ChoiceChipButton(
                    label = if (isBackingUp) {
                        stringResource(id = R.string.apptrace_settings_external_backup_saving)
                    } else {
                        stringResource(id = R.string.apptrace_settings_external_backup_now)
                    },
                    active = isBackingUp,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                    onClick = {
                        if (!isBusy) onBackupNow()
                    },
                )
                ChoiceChipButton(
                    label = if (isRestoring) {
                        stringResource(id = R.string.apptrace_settings_external_backup_restoring)
                    } else {
                        stringResource(id = R.string.apptrace_settings_external_backup_restore)
                    },
                    active = isRestoring,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                    onClick = {
                        if (!isBusy) onRestoreBackup()
                    },
                )
            }
            OutlinedButton(
                onClick = { if (!isBusy) onClearBackup() },
                enabled = !isBusy,
                shape = RoundedCornerShape(size = 8.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = palette.error.copy(alpha = if (isBusy) 0.35f else 0.7f),
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isClearing) {
                        stringResource(id = R.string.apptrace_settings_external_backup_clearing)
                    } else {
                        stringResource(id = R.string.apptrace_settings_external_backup_clear)
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.error.copy(alpha = if (isBusy) 0.5f else 1f),
                )
            }
        }
    }
}

@Preview(name = "ExternalBackupSection — Light", showBackground = true, widthDp = 390)
@Composable
private fun ExternalBackupSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Surface(color = palette.surface) {
            ExternalBackupSection(
                enabled = false,
                folderPermissionValid = false,
                lastBackupTimestampMillis = 0L,
                isBackingUp = false,
                isRestoring = false,
                isClearing = false,
                palette = palette,
                onToggleBackup = {},
                onChangeFolder = {},
                onBackupNow = {},
                onRestoreBackup = {},
                onClearBackup = {},
            )
        }
    }
}

@Preview(name = "ExternalBackupSection — Dark", showBackground = true, widthDp = 390)
@Composable
private fun ExternalBackupSectionDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Surface(color = palette.surface) {
            ExternalBackupSection(
                enabled = true,
                folderPermissionValid = true,
                lastBackupTimestampMillis = 1_735_689_600_000L,
                isBackingUp = false,
                isRestoring = false,
                isClearing = false,
                palette = palette,
                onToggleBackup = {},
                onChangeFolder = {},
                onBackupNow = {},
                onRestoreBackup = {},
                onClearBackup = {},
            )
        }
    }
}
