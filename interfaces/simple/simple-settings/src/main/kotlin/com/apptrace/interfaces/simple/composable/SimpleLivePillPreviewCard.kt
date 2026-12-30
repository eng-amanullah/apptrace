package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Compact quick-peek Live Pill card matching Stitch AppTrace Simple "Live Pill".
 */
@Composable
fun SimpleLivePillPreviewCard(
    capturedCount: Int,
    palette: AppTracePalette,
    onInspect: () -> Unit,
    onOpenFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 24.dp),
        color = palette.inverseSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(size = 8.dp)
                        .clip(shape = CircleShape)
                        .background(color = palette.success),
                )
                Text(
                    text = stringResource(id = R.string.apptrace_simple_live_pill_status, capturedCount),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = palette.inverseOnSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                Surface(
                    onClick = onInspect,
                    shape = CircleShape,
                    color = palette.primary,
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_action_inspect),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
                Surface(
                    onClick = onOpenFeed,
                    shape = CircleShape,
                    color = palette.surfaceContainerHigh,
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_nav_live),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "SimpleLivePillPreviewCard — Light", showBackground = true)
@Composable
private fun SimpleLivePillPreviewCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLivePillPreviewCard(
            capturedCount = 12,
            palette = LocalAppTracePalette.current,
            onInspect = {},
            onOpenFeed = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleLivePillPreviewCard — Dark", showBackground = true)
@Composable
private fun SimpleLivePillPreviewCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLivePillPreviewCard(
            capturedCount = 12,
            palette = LocalAppTracePalette.current,
            onInspect = {},
            onOpenFeed = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
