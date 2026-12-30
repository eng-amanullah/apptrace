package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Calm teal fingerprint lock gate matching Stitch AppTrace Simple "Biometric Lock".
 */
@Composable
fun SimpleBiometricLockScreen(
    hiddenCount: Int,
    errorMessage: String?,
    palette: AppTracePalette,
    onUnlock: () -> Unit,
    onUseDeviceCredential: () -> Unit,
    onReturnToApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        // Minimal Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_simple_brand_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
            )
            Surface(shape = CircleShape, color = palette.primaryTint) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.onPrimaryTint,
                        modifier = Modifier.size(size = 14.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_lock_protected),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onPrimaryTint,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(weight = 1f))

        // Centered Fingerprint Hero
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size = 80.dp)
                .clip(shape = CircleShape)
                .background(color = palette.primaryTint),
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = palette.onPrimaryTint,
                modifier = Modifier.size(size = 42.dp),
            )
        }

        Spacer(modifier = Modifier.height(height = 24.dp))

        Text(
            text = stringResource(id = R.string.apptrace_simple_lock_title),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(height = 8.dp))

        Text(
            text = stringResource(id = R.string.apptrace_simple_lock_subtitle, hiddenCount),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = palette.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(height = 28.dp))

        Surface(
            onClick = onUnlock,
            shape = CircleShape,
            color = palette.primary,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 15.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_lock_unlock),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(height = 10.dp))

        Surface(
            onClick = onReturnToApp,
            shape = CircleShape,
            color = palette.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 14.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_lock_return),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
            }
        }

        TextButton(
            onClick = onUseDeviceCredential,
            modifier = Modifier.padding(top = 6.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_simple_lock_credential),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.primary,
            )
        }

        Spacer(modifier = Modifier.weight(weight = 1f))

        Text(
            text = errorMessage ?: stringResource(id = R.string.apptrace_simple_lock_dismissed),
            fontSize = 12.sp,
            color = if (errorMessage != null) palette.error else palette.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

@Preview(name = "SimpleBiometricLockScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleBiometricLockScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleBiometricLockScreen(
            hiddenCount = 24,
            errorMessage = null,
            palette = LocalAppTracePalette.current,
            onUnlock = {},
            onUseDeviceCredential = {},
            onReturnToApp = {},
        )
    }
}

@Preview(name = "SimpleBiometricLockScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleBiometricLockScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleBiometricLockScreen(
            hiddenCount = 24,
            errorMessage = null,
            palette = LocalAppTracePalette.current,
            onUnlock = {},
            onUseDeviceCredential = {},
            onReturnToApp = {},
        )
    }
}
