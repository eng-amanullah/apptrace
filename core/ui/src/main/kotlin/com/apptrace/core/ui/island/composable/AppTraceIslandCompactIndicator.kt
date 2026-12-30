package com.apptrace.core.ui.island.composable

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.island.model.AppTraceCutoutPosition
import com.apptrace.core.ui.island.util.IslandColors
import com.apptrace.core.ui.island.util.IslandDisplayFormatter
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact Dynamic Island pill matching Stitch `3b`: AppTrace logo badge with live dot,
 * camera-cutout spacer dot, and monospace tabular counters for API, Crash, and Events.
 */
@Composable
internal fun AppTraceIslandCompactIndicator(
    apiCount: Int,
    crashCount: Int,
    eventCount: Int,
    isPaused: Boolean,
    cutoutWidthDp: Int,
    cutoutPosition: AppTraceCutoutPosition,
    modifier: Modifier = Modifier,
    isOverCutout: Boolean = true,
) {
    val dotColor = if (isPaused) IslandColors.EventAccent else IslandColors.LiveGreen
    val cutoutGapDp = IslandDisplayFormatter.computeCutoutClearanceDp(cutoutWidthDp = cutoutWidthDp)

    val pulseTransition = rememberInfiniteTransition(label = "island_dot_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPaused) 1f else 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "island_dot_alpha",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = modifier
            .height(height = IslandDisplayFormatter.DEFAULT_CAPSULE_HEIGHT_DP.dp)
            .padding(horizontal = 12.dp),
    ) {
        if (isOverCutout && cutoutPosition == AppTraceCutoutPosition.LEFT_PUNCH_HOLE) {
            Spacer(modifier = Modifier.width(width = cutoutGapDp.dp))
        }

        Box(modifier = Modifier.size(size = 18.dp)) {
            Image(
                painter = painterResource(id = R.drawable.ic_apptrace_logo),
                contentDescription = stringResource(id = R.string.apptrace_app_name),
                modifier = Modifier
                    .size(size = 16.dp)
                    .align(alignment = Alignment.Center)
                    .clip(shape = RoundedCornerShape(size = 4.dp))
                    .background(color = Color.White)
                    .padding(all = 1.dp),
            )
            Box(
                modifier = Modifier
                    .size(size = 6.dp)
                    .align(alignment = Alignment.TopEnd)
                    .offset(x = 1.dp, y = (-1).dp)
                    .alpha(alpha = dotAlpha)
                    .clip(shape = CircleShape)
                    .background(color = dotColor),
            )
        }

        if (
            isOverCutout && (
                cutoutPosition == AppTraceCutoutPosition.CENTER_PUNCH_HOLE ||
                    cutoutPosition == AppTraceCutoutPosition.NOTCH
                )
        ) {
            Spacer(modifier = Modifier.width(width = cutoutGapDp.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(size = 10.dp)
                    .clip(shape = CircleShape)
                    .background(color = IslandColors.CutoutDot)
                    .border(
                        width = 0.75.dp,
                        color = IslandColors.Border,
                        shape = CircleShape,
                    ),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
        ) {
            Text(
                text = IslandDisplayFormatter.formatCompactCount(apiCount),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslandColors.ApiAccent,
                maxLines = 1,
            )
            Text(
                text = IslandDisplayFormatter.formatCompactCount(crashCount),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslandColors.CrashAccent,
                maxLines = 1,
            )
            Text(
                text = IslandDisplayFormatter.formatCompactCount(eventCount),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslandColors.EventAccent,
                maxLines = 1,
            )
        }

        if (isOverCutout && cutoutPosition == AppTraceCutoutPosition.RIGHT_PUNCH_HOLE) {
            Spacer(modifier = Modifier.width(width = cutoutGapDp.dp))
        }
    }
}

@Preview(name = "AppTraceIslandCompactIndicator — Light", showBackground = true)
@Composable
private fun AppTraceIslandCompactIndicatorLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = IslandColors.Background,
            border = BorderStroke(width = 1.dp, color = IslandColors.Border),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            AppTraceIslandCompactIndicator(
                apiCount = 14,
                crashCount = 2,
                eventCount = 8,
                isPaused = false,
                cutoutWidthDp = 22,
                cutoutPosition = AppTraceCutoutPosition.CENTER_PUNCH_HOLE,
                isOverCutout = false,
            )
        }
    }
}

@Preview(name = "AppTraceIslandCompactIndicator — Dark", showBackground = true)
@Composable
private fun AppTraceIslandCompactIndicatorDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = IslandColors.Background,
            border = BorderStroke(width = 1.dp, color = IslandColors.Border),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            AppTraceIslandCompactIndicator(
                apiCount = 14,
                crashCount = 2,
                eventCount = 8,
                isPaused = true,
                cutoutWidthDp = 22,
                cutoutPosition = AppTraceCutoutPosition.CENTER_PUNCH_HOLE,
                isOverCutout = true,
            )
        }
    }
}
