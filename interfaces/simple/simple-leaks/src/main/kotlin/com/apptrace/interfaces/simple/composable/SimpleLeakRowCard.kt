package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.leaks.utils.LeakReport

/**
 * Expandable retained object card matching Stitch AppTrace Simple "Memory leaks".
 */
@Composable
fun SimpleLeakRowCard(
    report: LeakReport,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shortName = report.className.substringAfterLast(delimiter = '.')
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 10.dp),
                ) {
                    Text(
                        text = shortName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${SimpleFormatters.formatDurationCompact(durationMs = report.retainedMillis)} · ${report.heapUsedMb} MB heap",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.onSurfaceVariant,
                    )
                }
                Surface(shape = CircleShape, color = palette.secondarySoft) {
                    Text(
                        text = "${report.heapUsedMb} MB",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(size = 20.dp),
                )
            }

            if (expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape = RoundedCornerShape(size = 14.dp))
                        .background(color = palette.surfaceContainerLow)
                        .padding(all = 12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_leaks_why),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = report.className,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurface,
                    )
                    Text(
                        text = report.reason,
                        fontSize = 13.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "SimpleLeakRowCard — Light", showBackground = true)
@Composable
private fun SimpleLeakRowCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLeakRowCard(
            report = LeakReport(
                id = 1L,
                className = "com.shop.ui.CheckoutActivity",
                reason = "Activity destroyed and still strongly referenced after GC.",
                retainedMillis = 4_200L,
                detectedAtMillis = System.currentTimeMillis(),
                heapUsedMb = 68L,
            ),
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleLeakRowCard — Dark", showBackground = true)
@Composable
private fun SimpleLeakRowCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLeakRowCard(
            report = LeakReport(
                id = 2L,
                className = "com.shop.ui.CartActivity",
                reason = "Activity destroyed and still strongly referenced after GC.",
                retainedMillis = 2_800L,
                detectedAtMillis = System.currentTimeMillis(),
                heapUsedMb = 54L,
            ),
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
