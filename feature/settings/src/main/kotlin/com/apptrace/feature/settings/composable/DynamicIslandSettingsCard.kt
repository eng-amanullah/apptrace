package com.apptrace.feature.settings.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DynamicIslandMode

private const val MODE_CHIPS_PER_ROW = 3

private fun DynamicIslandMode.labelResId(): Int = when (this) {
    DynamicIslandMode.AUTO -> R.string.apptrace_settings_island_mode_auto
    DynamicIslandMode.ACCESSIBILITY_OVERLAY_ONLY -> R.string.apptrace_settings_island_mode_accessibility
    DynamicIslandMode.LIVE_UPDATE_ONLY -> R.string.apptrace_settings_island_mode_live_update
    DynamicIslandMode.OVERLAY_ONLY -> R.string.apptrace_settings_island_mode_overlay
    DynamicIslandMode.NOTIFICATION_ONLY -> R.string.apptrace_settings_island_mode_notification
}

/**
 * Settings section for enabling/disabling the Dynamic Island, choosing its delivery mode,
 * and jumping straight to Accessibility (camera-hole mode) or Android 16 Live Update settings.
 */
@Composable
internal fun DynamicIslandSettingsCard(
    settings: AppTraceSettings,
    accessibilityEnabled: Boolean,
    promotedNotificationsEnabled: Boolean,
    supportsLiveUpdates: Boolean,
    palette: AppTracePalette,
    onToggleEnabled: (enabled: Boolean) -> Unit,
    onSelectMode: (mode: DynamicIslandMode) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenLiveUpdateSettings: () -> Unit,
) {
    SettingsSection(
        title = stringResource(id = R.string.apptrace_settings_island_section),
        palette = palette,
    ) {
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_island_enabled),
            subtitle = stringResource(id = R.string.apptrace_settings_island_enabled_subtitle),
            checked = settings.dynamicIslandEnabled,
            palette = palette,
            onCheckedChange = onToggleEnabled,
        )

        if (settings.dynamicIslandEnabled) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_settings_island_mode_label),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DynamicIslandMode.entries.chunked(size = MODE_CHIPS_PER_ROW).forEach { rowModes ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowModes.forEach { mode ->
                                ChoiceChipButton(
                                    label = stringResource(id = mode.labelResId()),
                                    active = settings.dynamicIslandMode == mode,
                                    palette = palette,
                                    modifier = Modifier.weight(weight = 1f),
                                    onClick = { onSelectMode(mode) },
                                )
                            }
                            repeat(times = MODE_CHIPS_PER_ROW - rowModes.size) {
                                Spacer(modifier = Modifier.weight(weight = 1f))
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(id = R.string.apptrace_settings_island_mode_hint),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                PermissionRow(
                    title = stringResource(id = R.string.apptrace_settings_island_accessibility_title),
                    subtitle = stringResource(id = R.string.apptrace_settings_island_accessibility_subtitle),
                    granted = accessibilityEnabled,
                    actionLabel = stringResource(
                        id = if (accessibilityEnabled) {
                            R.string.apptrace_settings_island_accessibility_manage
                        } else {
                            R.string.apptrace_settings_island_accessibility_action
                        },
                    ),
                    palette = palette,
                    onActionClick = onOpenAccessibilitySettings,
                )

                if (supportsLiveUpdates) {
                    PermissionRow(
                        title = stringResource(id = R.string.apptrace_settings_island_live_update_title),
                        subtitle = stringResource(id = R.string.apptrace_settings_island_live_update_subtitle),
                        granted = promotedNotificationsEnabled,
                        actionLabel = stringResource(
                            id = if (promotedNotificationsEnabled) {
                                R.string.apptrace_settings_island_live_update_manage
                            } else {
                                R.string.apptrace_settings_island_live_update_action
                            },
                        ),
                        palette = palette,
                        onActionClick = onOpenLiveUpdateSettings,
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.apptrace_settings_island_live_update_unsupported),
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "DynamicIslandSettingsCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun DynamicIslandSettingsCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DynamicIslandSettingsCard(
            settings = AppTraceSettings(
                dynamicIslandEnabled = true,
                dynamicIslandMode = DynamicIslandMode.AUTO,
            ),
            accessibilityEnabled = false,
            promotedNotificationsEnabled = true,
            supportsLiveUpdates = true,
            palette = LocalAppTracePalette.current,
            onToggleEnabled = {},
            onSelectMode = {},
            onOpenAccessibilitySettings = {},
            onOpenLiveUpdateSettings = {},
        )
    }
}

@Preview(name = "DynamicIslandSettingsCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DynamicIslandSettingsCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DynamicIslandSettingsCard(
            settings = AppTraceSettings(
                dynamicIslandEnabled = true,
                dynamicIslandMode = DynamicIslandMode.ACCESSIBILITY_OVERLAY_ONLY,
            ),
            accessibilityEnabled = true,
            promotedNotificationsEnabled = false,
            supportsLiveUpdates = true,
            palette = LocalAppTracePalette.current,
            onToggleEnabled = {},
            onSelectMode = {},
            onOpenAccessibilitySettings = {},
            onOpenLiveUpdateSettings = {},
        )
    }
}
