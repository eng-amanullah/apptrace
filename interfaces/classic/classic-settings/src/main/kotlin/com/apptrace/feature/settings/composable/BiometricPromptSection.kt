package com.apptrace.feature.settings.composable

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Biometric verification prompt hero matching Stitch `1. Biometric Lock & Permissions`.
 */
@Composable
internal fun BiometricPromptSection(
    palette: AppTracePalette,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_apptrace_logo),
            contentDescription = stringResource(id = R.string.apptrace_app_name),
            modifier = Modifier
                .size(size = 48.dp)
                .clip(shape = RoundedCornerShape(size = 12.dp)),
        )
        Text(
            text = stringResource(id = R.string.apptrace_sec_verify_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(id = R.string.apptrace_sec_verify_subtitle),
            fontSize = 14.sp,
            color = palette.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = palette.surfaceContainerLow,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_sec_relock_delay_hint),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(size = 32.dp),
            )
            Icon(
                imageVector = Icons.Rounded.Face,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(size = 32.dp),
            )
        }
        CommonButton(
            text = stringResource(id = R.string.apptrace_sec_unlock_biometric),
            palette = palette,
            onClick = onUnlock,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
        TextButton(onClick = onUnlock) {
            Text(
                text = stringResource(id = R.string.apptrace_sec_unlock_credential),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "BiometricPromptSection — Light", showBackground = true, widthDp = 390)
@Composable
private fun BiometricPromptSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Column(modifier = Modifier.background(color = palette.surface)) {
            BiometricPromptSection(palette = palette, onUnlock = {})
        }
    }
}

@Preview(name = "BiometricPromptSection — Dark", showBackground = true, widthDp = 390)
@Composable
private fun BiometricPromptSectionDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Column(modifier = Modifier.background(color = palette.surface)) {
            BiometricPromptSection(palette = palette, onUnlock = {})
        }
    }
}
