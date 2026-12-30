package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/** Standard fixed width for all left method/status/event/level row badges across AppTrace SDK. */
val DEFAULT_ROW_BADGE_WIDTH: Dp = 80.dp

/**
 * Standardized fixed-width left badge for all row items and group cards across all features.
 * Allows multiline wrapping with large readable text and pins any unseen dot to a fixed
 * top-left position inside the box so all rows share identical alignment.
 */
@Composable
fun CommonRowBadge(
    label: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    badgeWidth: Dp = DEFAULT_ROW_BADGE_WIDTH,
    borderColor: Color = Color.Transparent,
    showIndicatorDot: Boolean = false,
    indicatorDotColor: Color = textColor,
) {
    val badgeShape = RoundedCornerShape(size = 6.dp)
    Box(
        modifier = modifier
            .width(width = badgeWidth)
            .background(
                color = backgroundColor,
                shape = badgeShape,
            )
            .then(
                other = if (borderColor != Color.Transparent) {
                    Modifier.border(
                        border = BorderStroke(width = 1.dp, color = borderColor),
                        shape = badgeShape,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        if (showIndicatorDot) {
            Box(
                modifier = Modifier
                    .align(alignment = Alignment.TopStart)
                    .padding(start = 4.dp, top = 9.dp)
                    .size(size = 6.dp)
                    .clip(shape = CircleShape)
                    .background(color = indicatorDotColor),
            )
        }
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center,
            softWrap = true,
            modifier = Modifier
                .fillMaxWidth()
                .align(alignment = Alignment.Center)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Preview(name = "CommonRowBadge — Light", showBackground = true)
@Composable
private fun CommonRowBadgeLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            CommonRowBadge(
                label = "200",
                textColor = palette.success,
                backgroundColor = palette.successSoft,
                showIndicatorDot = true,
                indicatorDotColor = palette.primary,
            )
            CommonRowBadge(
                label = "DESTROYED",
                textColor = palette.error,
                backgroundColor = palette.errorSoft,
                showIndicatorDot = true,
                indicatorDotColor = palette.primary,
            )
            CommonRowBadge(
                label = "GET",
                textColor = palette.info,
                backgroundColor = palette.infoSoft,
                borderColor = palette.info.copy(alpha = 0.25f),
            )
        }
    }
}

@Preview(name = "CommonRowBadge — Dark", showBackground = true)
@Composable
private fun CommonRowBadgeDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            CommonRowBadge(
                label = "406",
                textColor = palette.warning,
                backgroundColor = palette.warningSoft,
                showIndicatorDot = true,
                indicatorDotColor = palette.primary,
            )
            CommonRowBadge(
                label = "Firebase",
                textColor = palette.info,
                backgroundColor = palette.infoSoft,
                borderColor = palette.info.copy(alpha = 0.25f),
                showIndicatorDot = true,
                indicatorDotColor = palette.primary,
            )
            CommonRowBadge(
                label = "Crashlytics",
                textColor = palette.warning,
                backgroundColor = palette.warningSoft,
                borderColor = palette.warning.copy(alpha = 0.25f),
                showIndicatorDot = true,
                indicatorDotColor = palette.primary,
            )
            CommonRowBadge(
                label = "E",
                textColor = palette.error,
                backgroundColor = palette.errorSoft,
            )
        }
    }
}
