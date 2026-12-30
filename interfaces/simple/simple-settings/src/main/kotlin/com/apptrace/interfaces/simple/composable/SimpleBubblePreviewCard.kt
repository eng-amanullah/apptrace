package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * Floating bubble toggle card with the centered teal bubble preview from Stitch AppTrace Simple.
 */
@Composable
fun SimpleBubblePreviewCard(
    bubbleEnabled: Boolean,
    alertCount: Int,
    palette: AppTracePalette,
    onToggleBubble: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bubbleContainerColor = if (palette.isDark) palette.primaryContainer else palette.primary
    val bubbleIconColor = if (palette.isDark) palette.onPrimaryContainer else palette.onPrimary

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(weight = 1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_settings_bubble_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_settings_bubble_subtitle),
                        fontSize = 14.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
                SimpleToggleSwitch(
                    checked = bubbleEnabled,
                    contentDescription = stringResource(id = R.string.apptrace_simple_settings_bubble_title),
                    palette = palette,
                    onCheckedChange = onToggleBubble,
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape = RoundedCornerShape(size = 14.dp))
                    .background(color = palette.surfaceContainerLow)
                    .padding(vertical = 20.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(size = 64.dp)
                            .clip(shape = CircleShape)
                            .background(color = bubbleContainerColor),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = bubbleIconColor,
                            modifier = Modifier.size(size = 28.dp),
                        )
                    }
                    if (alertCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 3.dp),
                            modifier = Modifier
                                .align(alignment = Alignment.TopEnd)
                                .offset(x = 10.dp, y = (-6).dp)
                                .clip(shape = CircleShape)
                                .background(color = palette.secondary)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = palette.onSecondary,
                                modifier = Modifier.size(size = 12.dp),
                            )
                            Text(
                                text = alertCount.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "SimpleBubblePreviewCard — Light", showBackground = true, backgroundColor = 0xFFF8FAF9, widthDp = 390)
@Composable
private fun SimpleBubblePreviewCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleBubblePreviewCard(
            bubbleEnabled = true,
            alertCount = 2,
            palette = LocalAppTracePalette.current,
            onToggleBubble = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleBubblePreviewCard — Dark", showBackground = true, backgroundColor = 0xFF111414, widthDp = 390)
@Composable
private fun SimpleBubblePreviewCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleBubblePreviewCard(
            bubbleEnabled = false,
            alertCount = 2,
            palette = LocalAppTracePalette.current,
            onToggleBubble = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
