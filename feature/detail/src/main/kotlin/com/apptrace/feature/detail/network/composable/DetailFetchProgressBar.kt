package com.apptrace.feature.detail.network.composable

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonPulsingDot
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlin.math.roundToInt

/**
 * Sticky bottom progress bar displayed while large request/response payloads auto-paginate
 * into view, matching Stitch's `#json-chunk-bottombar` design.
 */
@Composable
internal fun DetailFetchProgressBar(
    progress: Float,
    countLabel: String,
    downloadedLabel: String,
    remainingLabel: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    isComplete: Boolean = false,
) {
    val clampedProgress = progress.coerceIn(minimumValue = 0f, maximumValue = 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 250),
        label = "apptrace_chunk_progress",
    )
    val percent = (clampedProgress * 100f).roundToInt()
    val accentColor = if (isComplete) palette.success else palette.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = palette.surfaceContainerHigh.copy(alpha = 0.95f))
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    CommonPulsingDot(
                        color = accentColor,
                        size = 8.dp,
                        pulsing = !isComplete,
                    )
                    Text(
                        text = stringResource(
                            id = if (isComplete) {
                                R.string.apptrace_payload_all_chunks_loaded
                            } else {
                                R.string.apptrace_payload_auto_loading
                            },
                        ),
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        color = palette.onSurface,
                    )
                    if (countLabel.isNotBlank()) {
                        Text(
                            text = "•",
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                        Text(
                            text = countLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "$percent%",
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = accentColor,
                )
            }

            if (!isComplete && (clampedProgress <= 0f)) {
                val infiniteTransition = rememberInfiniteTransition(label = "apptrace_indeterminate_bar")
                val slideFraction by infiniteTransition.animateFloat(
                    initialValue = -0.35f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1_100, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "apptrace_indeterminate_slide",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = 6.dp)
                        .clip(shape = RoundedCornerShape(percent = 50))
                        .background(color = palette.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = 0.35f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val trackWidth = size.width / 0.35f
                                translationX = trackWidth * slideFraction
                            }
                            .clip(shape = RoundedCornerShape(percent = 50))
                            .background(color = accentColor),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = 6.dp)
                        .clip(shape = RoundedCornerShape(percent = 50))
                        .background(color = palette.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress)
                            .fillMaxHeight()
                            .clip(shape = RoundedCornerShape(percent = 50))
                            .background(color = accentColor),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        id = R.string.apptrace_payload_downloaded_size,
                        downloadedLabel,
                    ),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = palette.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        id = R.string.apptrace_payload_remaining_size,
                        remainingLabel,
                    ),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(name = "DetailFetchProgressBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun DetailFetchProgressBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DetailFetchProgressBar(
            progress = 0.33f,
            countLabel = "14 / 42 items",
            downloadedLabel = "95 kB",
            remainingLabel = "189 kB",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "DetailFetchProgressBar — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DetailFetchProgressBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DetailFetchProgressBar(
            progress = 0.7f,
            countLabel = "140 / 200 items",
            downloadedLabel = "198 kB",
            remainingLabel = "86 kB",
            palette = LocalAppTracePalette.current,
        )
    }
}
