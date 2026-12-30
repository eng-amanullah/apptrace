package com.apptrace.core.ui.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Small circular status dot that pulses gently while active loading is in progress.
 */
@Composable
fun CommonPulsingDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    pulsing: Boolean = true,
) {
    val dotAlpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "apptrace_pulse_dot")
        val animated by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "apptrace_pulse_dot_alpha",
        )
        animated
    } else {
        1f
    }
    Box(
        modifier = modifier
            .size(size = size)
            .alpha(alpha = dotAlpha)
            .background(color = color, shape = CircleShape),
    )
}

@Preview(name = "CommonPulsingDot — Light", showBackground = true)
@Composable
private fun CommonPulsingDotLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Box(modifier = Modifier.padding(all = 8.dp)) {
            CommonPulsingDot(color = LocalAppTracePalette.current.primary)
        }
    }
}

@Preview(name = "CommonPulsingDot — Dark", showBackground = true)
@Composable
private fun CommonPulsingDotDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Box(modifier = Modifier.padding(all = 8.dp)) {
            CommonPulsingDot(
                color = LocalAppTracePalette.current.success,
                pulsing = false,
            )
        }
    }
}
