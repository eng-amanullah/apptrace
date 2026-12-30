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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonAutoResizedText
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Hero Frame Rate card matching Stitch `25. Performance Profiler`: FPS badge pill
 * alongside a 2-column grid for Slow Frames (>16ms) and Total Frames.
 */
@Composable
internal fun ProfilerFrameRateCard(
    fps: Int,
    slowFrames: Int,
    totalFrames: Long,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val badgeBg = when {
        fps >= 50 -> palette.successSoft
        fps >= 30 -> palette.warningSoft
        else -> palette.errorSoft
    }
    val badgeFg = when {
        fps >= 50 -> palette.success
        fps >= 30 -> palette.warning
        else -> palette.error
    }

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier.padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                    Text(
                        text = stringResource(id = R.string.apptrace_profiler_frame_rate),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_profiler_choreographer),
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(size = 6.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_profiler_fps_badge, fps),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        CommonAutoResizedText(
                            modifier = Modifier
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            text = stringResource(id = R.string.apptrace_profiler_slow_frames),
                            color = palette.onSurfaceVariant
                        )

                        Text(
                            modifier = Modifier
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            text = slowFrames.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = if (slowFrames > 0) palette.warning else palette.onSurface,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        CommonAutoResizedText(
                            modifier = Modifier
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            text = stringResource(id = R.string.apptrace_profiler_total_frames),
                            color = palette.onSurfaceVariant
                        )
                        Text(
                            modifier = Modifier
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            text = totalFrames.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "ProfilerFrameRateCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun ProfilerFrameRateCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ProfilerFrameRateCard(
            fps = 59,
            slowFrames = 3,
            totalFrames = 1842L,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "ProfilerFrameRateCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun ProfilerFrameRateCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ProfilerFrameRateCard(
            fps = 42,
            slowFrames = 14,
            totalFrames = 1842L,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
