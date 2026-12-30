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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Empty search state card matching Stitch AppTrace Simple "Live Stream (Empty)" with
 * Reset filters and Run cURL action pills.
 */
@Composable
fun SimpleEmptySearchCard(
    palette: AppTracePalette,
    onResetFilters: () -> Unit,
    onRunCurl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 64.dp)
                    .clip(shape = CircleShape)
                    .background(color = palette.surfaceContainerLow),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SensorsOff,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 28.dp),
                )
            }
            Text(
                text = stringResource(id = R.string.apptrace_simple_empty_search_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(id = R.string.apptrace_simple_empty_search_subtitle),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = palette.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Surface(
                    onClick = onResetFilters,
                    shape = CircleShape,
                    color = palette.primary,
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_action_reset_filters),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
                Surface(
                    onClick = onRunCurl,
                    shape = CircleShape,
                    color = palette.surfaceContainer,
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_action_run_curl),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "SimpleEmptySearchCard — Light", showBackground = true)
@Composable
private fun SimpleEmptySearchCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleEmptySearchCard(
            palette = LocalAppTracePalette.current,
            onResetFilters = {},
            onRunCurl = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleEmptySearchCard — Dark", showBackground = true)
@Composable
private fun SimpleEmptySearchCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleEmptySearchCard(
            palette = LocalAppTracePalette.current,
            onResetFilters = {},
            onRunCurl = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
