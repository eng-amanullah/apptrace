package com.apptrace.profiler.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
 * Two-column Native Heap & Active Threads summary card matching Stitch `25. Performance Profiler`.
 */
@Composable
internal fun ProfilerStatsRowCard(
    nativeHeapMb: Long,
    threadCount: Int,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_profiler_native_heap),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                Text(
                    text = "$nativeHeapMb MB",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_profiler_native_subtitle),
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_profiler_active_threads),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                Text(
                    text = threadCount.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_profiler_threads_subtitle),
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(name = "ProfilerStatsRowCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun ProfilerStatsRowCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ProfilerStatsRowCard(
            nativeHeapMb = 34L,
            threadCount = 26,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "ProfilerStatsRowCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun ProfilerStatsRowCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ProfilerStatsRowCard(
            nativeHeapMb = 68L,
            threadCount = 31,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
