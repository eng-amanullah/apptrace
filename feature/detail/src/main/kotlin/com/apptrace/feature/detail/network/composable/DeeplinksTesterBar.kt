package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Sticky bottom custom deeplink tester bar with URI input field and Launch button.
 */
@Composable
internal fun DeeplinksTesterBar(
    customUriText: String,
    palette: AppTracePalette,
    onUriTextChange: (String) -> Unit,
    onLaunch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    Surface(
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = dividerColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = customUriText,
                    onValueChange = onUriTextChange,
                    placeholder = { Text("Custom URI / Deeplink", fontSize = 12.sp) },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    singleLine = true,
                    modifier = Modifier.weight(weight = 1f),
                )
                Button(
                    onClick = {
                        if (customUriText.isNotBlank()) {
                            onLaunch(customUriText.trim())
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Text(text = "Launch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Preview(name = "DeeplinksTesterBar — Light", showBackground = true, widthDp = 360)
@Composable
private fun DeeplinksTesterBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeeplinksTesterBar(
            customUriText = "cockpit://offers/detail?packId=POQ-88412",
            palette = LocalAppTracePalette.current,
            onUriTextChange = {},
            onLaunch = {},
        )
    }
}
