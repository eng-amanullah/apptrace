package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.logcat.utils.LogcatEntry

/**
 * Expandable 2-line log entry card matching Stitch AppTrace Simple "Logs".
 */
@Composable
fun SimpleLogRowCard(
    entry: LogcatEntry,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (levelLabelRes, badgeBg, badgeFg) = when (entry.level.uppercase(java.util.Locale.US)) {
        "E", "A", "F" -> Triple(R.string.apptrace_simple_log_level_error, palette.errorSoft, palette.onErrorSoft)
        "W" -> Triple(R.string.apptrace_simple_log_level_warn, palette.warningSoft, palette.warning)
        "I" -> Triple(R.string.apptrace_simple_log_level_info, palette.primaryTint, palette.onPrimaryTint)
        else -> Triple(R.string.apptrace_simple_log_level_debug, palette.surfaceContainer, palette.onSurfaceVariant)
    }

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    Surface(shape = CircleShape, color = badgeBg) {
                        Text(
                            text = stringResource(id = levelLabelRes),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = entry.tag,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = entry.timestamp.takeLast(n = 12),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = palette.onSurfaceVariant,
                )
            }

            Text(
                text = entry.message,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = palette.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (expanded) {
                Text(
                    text = entry.raw,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Preview(name = "SimpleLogRowCard — Light", showBackground = true)
@Composable
private fun SimpleLogRowCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLogRowCard(
            entry = LogcatEntry(
                id = 1L,
                timestamp = "12-30 07:12:41.204",
                level = "E",
                tag = "PaymentRepo",
                message = "Gateway timeout after 1420ms while confirming order ord_44291",
                raw = "12-30 07:12:41.204 E/PaymentRepo: Gateway timeout after 1420ms",
            ),
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleLogRowCard — Dark", showBackground = true)
@Composable
private fun SimpleLogRowCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLogRowCard(
            entry = LogcatEntry(
                id = 2L,
                timestamp = "12-30 07:12:40.012",
                level = "W",
                tag = "ImageCache",
                message = "Disk cache reached 88% capacity; evicting oldest entries.",
                raw = "12-30 07:12:40.012 W/ImageCache: Disk cache reached 88% capacity",
            ),
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
