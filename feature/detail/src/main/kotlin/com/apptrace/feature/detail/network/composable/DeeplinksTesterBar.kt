package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.common.DEFAULT_INPUT_HEIGHT
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Sticky bottom custom deeplink tester bar with URI input field and Launch button matching Stitch.
 */
@Composable
internal fun DeeplinksTesterBar(
    customUriText: String,
    palette: AppTracePalette,
    onUriTextChange: (String) -> Unit,
    onLaunch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = palette.surface),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            CommonTextField(
                value = customUriText,
                onValueChange = onUriTextChange,
                placeholder = stringResource(id = R.string.apptrace_deeplink_custom_uri),
                palette = palette,
                modifier = Modifier.weight(weight = 1f),
            )
            Button(
                onClick = {
                    if (customUriText.isNotBlank()) {
                        onLaunch(customUriText.trim())
                    }
                },
                shape = RoundedCornerShape(size = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.height(height = DEFAULT_INPUT_HEIGHT),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(size = 16.dp),
                )
                Text(text = stringResource(id = R.string.apptrace_launch), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
