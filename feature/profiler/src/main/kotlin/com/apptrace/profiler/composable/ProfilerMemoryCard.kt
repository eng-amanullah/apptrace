package com.apptrace.profiler.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * JVM Heap Memory card matching Stitch `25. Performance Profiler`: usage ratio text,
 * rounded progress bar, and percentage footer.
 */
@Composable
internal fun ProfilerMemoryCard(
    jvmUsedMb: Long,
    jvmMaxMb: Long,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val ratio = if (jvmMaxMb > 0L) (jvmUsedMb.toFloat() / jvmMaxMb.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = (ratio * 100f).toInt()
    val barColor = when {
        ratio >= 0.85f -> palette.error
        ratio >= 0.65f -> palette.warning
        else -> palette.primary
    }

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier.padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_profiler_jvm_heap),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_profiler_heap_usage, jvmUsedMb, jvmMaxMb),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = barColor,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 8.dp)
                    .clip(shape = RoundedCornerShape(percent = 50))
                    .background(color = palette.surfaceContainer),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction = ratio.coerceAtLeast(minimumValue = 0.02f))
                        .clip(shape = RoundedCornerShape(percent = 50))
                        .background(color = barColor),
                )
            }

            Text(
                text = "${stringResource(id = R.string.apptrace_profiler_heap_percent, percent)} · ${stringResource(id = R.string.apptrace_profiler_jvm_heap_subtitle)}",
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "ProfilerMemoryCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun ProfilerMemoryCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ProfilerMemoryCard(
            jvmUsedMb = 48L,
            jvmMaxMb = 256L,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "ProfilerMemoryCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun ProfilerMemoryCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ProfilerMemoryCard(
            jvmUsedMb = 198L,
            jvmMaxMb = 256L,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
