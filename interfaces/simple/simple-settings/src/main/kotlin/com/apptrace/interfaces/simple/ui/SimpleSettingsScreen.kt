package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.version.AppTraceVersion
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.composable.SimpleBubblePreviewCard
import com.apptrace.interfaces.simple.composable.SimplePermissionsCard
import com.apptrace.interfaces.simple.composable.SimpleSegmentedControl
import com.apptrace.interfaces.simple.composable.SimpleToggleSwitch
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleConstants

/**
 * Screen 4 of AppTrace Simple — Settings featuring the dynamic Interface switcher,
 * Floating Bubble preview & toggle, Privacy & Navigation bar toggles, Permissions card,
 * and Clear all logs button.
 */
@Composable
fun SimpleSettingsScreen(
    settings: AppTraceSettings,
    alertCount: Int,
    navMode: Int,
    overlayGranted: Boolean,
    notificationsGranted: Boolean,
    availableInterfaces: List<AppTraceInterfaceSpec>,
    palette: AppTracePalette,
    onSelectInterface: (id: String) -> Unit,
    onSelectNavMode: (Int) -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleHideSecrets: (Boolean) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onClearAllLogs: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    topBarContent: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding(),
    ) {
        if (showHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_settings_title),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_simple_sdk_version, AppTraceVersion.NAME),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                )
            }
        }

        topBarContent?.invoke()

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .verticalScroll(state = rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = if (topBarContent != null) 12.dp else 0.dp,
                    bottom = if (topBarContent != null) 32.dp else 112.dp,
                ),
        ) {
            // Dynamic Interface Style Switcher Card (hidden when <= 1 interface registered)
            if (availableInterfaces.size > 1) {
                val activeId = availableInterfaces
                    .firstOrNull { it.id.equals(other = settings.interfaceId, ignoreCase = true) }
                    ?.id
                    ?: availableInterfaces.firstOrNull { it.isDefault }?.id
                    ?: availableInterfaces.first().id

                Surface(
                    shape = RoundedCornerShape(size = 20.dp),
                    color = palette.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 16.dp),
                    ) {
                        Column {
                            Text(
                                text = stringResource(id = R.string.apptrace_settings_interface_section),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_settings_interface_subtitle),
                                fontSize = 14.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        if (availableInterfaces.size <= 3) {
                            SimpleSegmentedControl(
                                options = availableInterfaces.map { spec ->
                                    spec.id to stringResource(id = spec.titleRes)
                                },
                                selected = activeId,
                                palette = palette,
                                onSelect = onSelectInterface,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                                availableInterfaces.forEach { spec ->
                                    val isSelected = activeId.equals(other = spec.id, ignoreCase = true)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape = RoundedCornerShape(size = 14.dp))
                                            .background(
                                                color = if (isSelected) palette.primaryTint else palette.surfaceContainerLow,
                                            )
                                            .clickable { onSelectInterface(spec.id) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = stringResource(id = spec.titleRes),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) palette.onPrimaryTint else palette.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Bubble Card
            SimpleBubblePreviewCard(
                bubbleEnabled = settings.floatingBubbleEnabled,
                alertCount = alertCount,
                palette = palette,
                onToggleBubble = onToggleBubble,
            )

            // Privacy, Security & Navigation Bar Card
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(weight = 1f)
                                .padding(end = 12.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_settings_biometric_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_settings_biometric_subtitle),
                                fontSize = 14.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        SimpleToggleSwitch(
                            checked = settings.biometricLockEnabled,
                            contentDescription = stringResource(id = R.string.apptrace_simple_settings_biometric_title),
                            palette = palette,
                            onCheckedChange = onToggleBiometric,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(weight = 1f)
                                .padding(end = 12.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_settings_hide_secrets_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_settings_hide_secrets_subtitle),
                                fontSize = 14.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        SimpleToggleSwitch(
                            checked = settings.redactSensitiveHeaders,
                            contentDescription = stringResource(id = R.string.apptrace_simple_settings_hide_secrets_title),
                            palette = palette,
                            onCheckedChange = onToggleHideSecrets,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(weight = 1f)) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_simple_settings_nav_bar_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = stringResource(id = R.string.apptrace_simple_settings_nav_bar_subtitle),
                                    fontSize = 14.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = stringResource(
                                    id = if (navMode == SimpleConstants.NAV_TOP) {
                                        R.string.apptrace_simple_settings_nav_top
                                    } else {
                                        R.string.apptrace_simple_settings_nav_bottom
                                    },
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                        SimpleSegmentedControl(
                            options = listOf(
                                SimpleConstants.NAV_BOTTOM to stringResource(id = R.string.apptrace_simple_settings_nav_bottom),
                                SimpleConstants.NAV_TOP to stringResource(id = R.string.apptrace_simple_settings_nav_top),
                            ),
                            selected = navMode,
                            palette = palette,
                            onSelect = onSelectNavMode,
                        )
                    }
                }
            }

            // Permissions Card
            SimplePermissionsCard(
                overlayGranted = overlayGranted,
                notificationsGranted = notificationsGranted,
                palette = palette,
                onOpenOverlaySettings = onOpenOverlaySettings,
                onOpenNotificationSettings = onOpenNotificationSettings,
            )

            // Destructive Reset Pill Button
            Surface(
                onClick = onClearAllLogs,
                shape = CircleShape,
                color = palette.errorSoft,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 14.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_settings_clear_all),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onErrorSoft,
                    )
                }
            }
        }
    }
}

private val simplePreviewInterfaces = listOf(
    AppTraceInterfaceSpec(
        id = "alt",
        titleRes = R.string.apptrace_settings_interface_title,
        descriptionRes = R.string.apptrace_settings_interface_subtitle,
        lightPalette = AppTracePalette.Light,
        darkPalette = AppTracePalette.Dark,
        isDefault = true,
    ),
    AppTraceInterfaceSpec(
        id = "simple",
        titleRes = R.string.apptrace_settings_interface_simple,
        descriptionRes = R.string.apptrace_settings_interface_simple_desc,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ),
)

@Preview(name = "SimpleSettingsScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleSettingsScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleSettingsScreen(
            settings = AppTraceSettings(
                interfaceId = "simple",
                floatingBubbleEnabled = true,
                biometricLockEnabled = true,
                redactSensitiveHeaders = true,
            ),
            alertCount = 2,
            navMode = SimpleConstants.NAV_BOTTOM,
            overlayGranted = true,
            notificationsGranted = true,
            availableInterfaces = simplePreviewInterfaces,
            palette = LocalAppTracePalette.current,
            onSelectInterface = {},
            onSelectNavMode = {},
            onToggleBubble = {},
            onToggleBiometric = {},
            onToggleHideSecrets = {},
            onOpenOverlaySettings = {},
            onOpenNotificationSettings = {},
            onClearAllLogs = {},
        )
    }
}

@Preview(name = "SimpleSettingsScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleSettingsScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleSettingsScreen(
            settings = AppTraceSettings(
                interfaceId = "simple",
                floatingBubbleEnabled = true,
                biometricLockEnabled = true,
                redactSensitiveHeaders = true,
            ),
            alertCount = 2,
            navMode = SimpleConstants.NAV_TOP,
            overlayGranted = true,
            notificationsGranted = false,
            availableInterfaces = simplePreviewInterfaces,
            palette = LocalAppTracePalette.current,
            onSelectInterface = {},
            onSelectNavMode = {},
            onToggleBubble = {},
            onToggleBiometric = {},
            onToggleHideSecrets = {},
            onOpenOverlaySettings = {},
            onOpenNotificationSettings = {},
            onClearAllLogs = {},
        )
    }
}
