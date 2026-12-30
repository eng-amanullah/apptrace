package com.apptrace.feature.inspector.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact surface tile displaying an enrolled biometric method and its ready status.
 */
@Composable
internal fun EnrolledBiometricTile(
    icon: ImageVector,
    label: String,
    statusLabel: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(size = 20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = statusLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.success,
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview(name = "EnrolledBiometricTile — Light", showBackground = true)
@Composable
private fun EnrolledBiometricTileLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        EnrolledBiometricTile(
            icon = Icons.Rounded.Fingerprint,
            label = stringResource(id = R.string.apptrace_lock_gate_fingerprint),
            statusLabel = stringResource(id = R.string.apptrace_lock_gate_ready),
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "EnrolledBiometricTile — Dark", showBackground = true)
@Composable
private fun EnrolledBiometricTileDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        EnrolledBiometricTile(
            icon = Icons.Rounded.Fingerprint,
            label = stringResource(id = R.string.apptrace_lock_gate_fingerprint),
            statusLabel = stringResource(id = R.string.apptrace_lock_gate_ready),
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
