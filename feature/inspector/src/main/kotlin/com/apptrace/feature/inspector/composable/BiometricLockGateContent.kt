package com.apptrace.feature.inspector.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import java.util.Locale

/**
 * Full-screen Biometric Lock Gate shown when biometric verification is dismissed or fails,
 * matching Stitch `1b. Biometric Lock Gate (Dismissed)`.
 */
@Composable
internal fun BiometricLockGateContent(
    hostAppName: String,
    hiddenCount: Int,
    gracePeriodLabel: String,
    errorMessage: String?,
    palette: AppTracePalette,
    onRetryBiometric: () -> Unit,
    onUseDeviceCredential: () -> Unit,
    onReturnToHost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val headerIconTint = if (palette.isDark) palette.onSurfaceVariant else palette.onPrimary
    val subtitle = if (hostAppName.isNotBlank()) {
        stringResource(id = R.string.apptrace_lock_gate_subtitle_protected, hostAppName)
    } else {
        stringResource(id = R.string.apptrace_lock_subtitle)
    }

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_lock_gate_title),
        subtitle = subtitle,
        palette = palette,
        modifier = modifier,
        titleLeading = {
            Image(
                painter = painterResource(id = R.drawable.ic_apptrace_logo),
                contentDescription = stringResource(id = R.string.apptrace_app_name),
                modifier = Modifier
                    .size(size = 28.dp)
                    .clip(shape = RoundedCornerShape(size = 6.dp))
                    .background(color = Color.White)
                    .padding(all = 2.dp),
            )
        },
        actions = {
            IconButton(onClick = onReturnToHost) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(id = R.string.apptrace_lock_gate_return_host),
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(height = 12.dp))

            // Warning-soft lock badge tile
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.warningSoft,
                border = BorderStroke(width = 1.dp, color = palette.warning.copy(alpha = 0.3f)),
                modifier = Modifier.size(size = 64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(size = 30.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(height = 16.dp))

            // Dismissed status pill
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = palette.warningSoft,
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_lock_gate_badge_dismissed),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.warning,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }

            Spacer(modifier = Modifier.height(height = 14.dp))

            Text(
                text = stringResource(id = R.string.apptrace_lock_gate_headline),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(height = 8.dp))

            Text(
                text = errorMessage ?: stringResource(id = R.string.apptrace_lock_gate_description),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = if (errorMessage != null) palette.error else palette.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(height = 24.dp))

            // Enrolled Biometrics summary card
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.padding(all = 14.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_lock_gate_enrolled_title).uppercase(Locale.US),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = palette.onSurfaceVariant,
                        )
                        Text(
                            text = AppTraceConstants.LABEL_BIOMETRIC_PROMPT,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = palette.primary,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        EnrolledBiometricTile(
                            icon = Icons.Rounded.Fingerprint,
                            label = stringResource(id = R.string.apptrace_lock_gate_fingerprint),
                            statusLabel = stringResource(id = R.string.apptrace_lock_gate_ready),
                            palette = palette,
                            modifier = Modifier.weight(weight = 1f),
                        )
                        EnrolledBiometricTile(
                            icon = Icons.Rounded.Face,
                            label = stringResource(id = R.string.apptrace_lock_gate_face_unlock),
                            statusLabel = stringResource(id = R.string.apptrace_lock_gate_ready),
                            palette = palette,
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.7f),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(size = 16.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                            Text(
                                text = stringResource(
                                    id = R.string.apptrace_lock_gate_hidden_count,
                                    hiddenCount,
                                ),
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.apptrace_lock_gate_grace_hint,
                                    gracePeriodLabel,
                                ),
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(weight = 1f, fill = true))
            Spacer(modifier = Modifier.height(height = 24.dp))

            // Primary action: Retry Fingerprint / Face
            CommonButton(
                text = stringResource(id = R.string.apptrace_lock_gate_retry_biometric),
                icon = Icons.Rounded.Fingerprint,
                palette = palette,
                onClick = onRetryBiometric,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 46.dp),
            )

            Spacer(modifier = Modifier.height(height = 10.dp))

            // Secondary action: Device PIN / Pattern
            OutlinedButton(
                onClick = onUseDeviceCredential,
                shape = RoundedCornerShape(size = 10.dp),
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 44.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_lock_gate_use_pin),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(height = 6.dp))

            TextButton(onClick = onReturnToHost) {
                Text(
                    text = stringResource(id = R.string.apptrace_lock_gate_return_host),
                    fontSize = 13.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(
    name = "BiometricLockGateContent — Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 780,
)
@Composable
private fun BiometricLockGateContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        BiometricLockGateContent(
            hostAppName = "Cockpit Stage",
            hiddenCount = 14,
            gracePeriodLabel = "1 min",
            errorMessage = null,
            palette = LocalAppTracePalette.current,
            onRetryBiometric = {},
            onUseDeviceCredential = {},
            onReturnToHost = {},
        )
    }
}

@Preview(
    name = "BiometricLockGateContent — Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 780,
)
@Composable
private fun BiometricLockGateContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        BiometricLockGateContent(
            hostAppName = "Cockpit Stage",
            hiddenCount = 14,
            gracePeriodLabel = "1 min",
            errorMessage = null,
            palette = LocalAppTracePalette.current,
            onRetryBiometric = {},
            onUseDeviceCredential = {},
            onReturnToHost = {},
        )
    }
}
