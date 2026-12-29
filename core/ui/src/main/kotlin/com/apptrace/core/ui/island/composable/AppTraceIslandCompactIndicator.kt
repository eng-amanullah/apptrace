package com.apptrace.core.ui.island.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact floating island indicator matching the Dynamic Island pill design.
 * Displays category indicator badge, short status, active count, and pulsing status dot.
 */
@Composable
internal fun AppTraceIslandCompactIndicator(
    activeEvent: AppTraceIslandEvent?,
    eventCount: Int,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = activeEvent?.category ?: AppTraceIslandCategory.HTTP_SUCCESS
    val badgeColor = when (category) {
        AppTraceIslandCategory.CRASH, AppTraceIslandCategory.ANR, AppTraceIslandCategory.HTTP_ERROR -> palette.error
        AppTraceIslandCategory.MOCK -> palette.warning
        AppTraceIslandCategory.PERFORMANCE -> palette.info
        else -> palette.primary
    }

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surface,
        shadowElevation = 6.dp,
        modifier = modifier.clip(shape = RoundedCornerShape(size = 20.dp)).clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(size = 8.dp)
                    .clip(shape = CircleShape)
                    .background(color = badgeColor),
            )

            Text(
                text = activeEvent?.title?.take(n = 22) ?: "AppTrace Live",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
            )

            if (eventCount > 1) {
                Surface(
                    shape = RoundedCornerShape(size = 10.dp),
                    color = palette.primary.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = "×$eventCount",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "AppTraceIslandCompactIndicator — Light", showBackground = true)
@Composable
private fun AppTraceIslandCompactIndicatorLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        AppTraceIslandCompactIndicator(
            activeEvent = AppTraceIslandEvent(
                id = "1",
                category = AppTraceIslandCategory.HTTP_ERROR,
                priority = AppTraceIslandEventPriority.HIGH,
                title = "POST /api/v1/auth",
                subtitle = "HTTP 500 · 142 ms",
            ),
            eventCount = 3,
            palette = LocalAppTracePalette.current,
            onClick = {},
        )
    }
}

@Preview(name = "AppTraceIslandCompactIndicator — Dark", showBackground = true)
@Composable
private fun AppTraceIslandCompactIndicatorDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        AppTraceIslandCompactIndicator(
            activeEvent = AppTraceIslandEvent(
                id = "2",
                category = AppTraceIslandCategory.CRASH,
                priority = AppTraceIslandEventPriority.CRITICAL,
                title = "NullPointerException",
                subtitle = "CheckoutActivity",
            ),
            eventCount = 1,
            palette = LocalAppTracePalette.current,
            onClick = {},
        )
    }
}
