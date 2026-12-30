package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Runtime permissions summary card rendered in Simple Settings showing Overlay and Notification status.
 */
@Composable
fun SimplePermissionsCard(
    overlayGranted: Boolean,
    notificationsGranted: Boolean,
    palette: AppTracePalette,
    onOpenOverlaySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_simple_settings_permissions),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            PermissionStatusRow(
                title = stringResource(id = R.string.apptrace_simple_settings_perm_overlay),
                granted = overlayGranted,
                palette = palette,
                onClick = onOpenOverlaySettings,
            )
            HorizontalDivider(
                color = palette.outlineVariant,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            PermissionStatusRow(
                title = stringResource(id = R.string.apptrace_simple_settings_perm_notifications),
                granted = notificationsGranted,
                palette = palette,
                onClick = onOpenNotificationSettings,
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    granted: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
) {
    val badgeBg = if (granted) palette.successSoft else palette.warningSoft
    val badgeFg = if (granted) palette.success else palette.warning
    val badgeLabel = stringResource(
        id = if (granted) {
            R.string.apptrace_simple_settings_perm_allowed
        } else {
            R.string.apptrace_simple_settings_perm_needed
        },
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onSurface,
        )
        Surface(
            shape = CircleShape,
            color = badgeBg,
        ) {
            Text(
                text = badgeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Preview(name = "SimplePermissionsCard — Light", showBackground = true)
@Composable
private fun SimplePermissionsCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimplePermissionsCard(
            overlayGranted = true,
            notificationsGranted = false,
            palette = LocalAppTracePalette.current,
            onOpenOverlaySettings = {},
            onOpenNotificationSettings = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimplePermissionsCard — Dark", showBackground = true)
@Composable
private fun SimplePermissionsCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimplePermissionsCard(
            overlayGranted = true,
            notificationsGranted = true,
            palette = LocalAppTracePalette.current,
            onOpenOverlaySettings = {},
            onOpenNotificationSettings = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
