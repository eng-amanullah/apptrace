package com.apptrace.core.ui.island.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.island.util.IslandColors
import com.apptrace.core.ui.island.util.IslandDisplayFormatter
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Transient Live Action Peek pill matching Stitch `3c` that briefly surfaces the newest
 * HTTP call, mock, crash, or analytics event before morphing back to compact counters.
 */
@Composable
internal fun AppTraceIslandLivePeekPill(
    event: AppTraceIslandEvent,
    modifier: Modifier = Modifier,
) {
    val accent = IslandColors.accentFor(event.category)
    val badgeBg = IslandColors.badgeBackgroundFor(event.category)
    val badgeFg = IslandColors.badgeTextFor(event.category)
    val badgeText = IslandDisplayFormatter.formatPeekBadge(event = event)
    val metaText = IslandDisplayFormatter.formatPeekMeta(event = event)
        ?: stringResource(id = R.string.apptrace_island_just_now)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 7.dp),
        modifier = modifier
            .widthIn(max = 280.dp)
            .height(height = IslandDisplayFormatter.DEFAULT_CAPSULE_HEIGHT_DP.dp)
            .padding(horizontal = 12.dp),
    ) {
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
                    .size(size = 7.dp)
                    .align(alignment = Alignment.TopEnd)
                    .offset(x = 1.dp, y = (-1).dp)
                    .clip(shape = CircleShape)
                    .background(color = accent),
            )
        }

        Surface(
            shape = RoundedCornerShape(size = 5.dp),
            color = badgeBg,
        ) {
            Text(
                text = badgeText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = badgeFg,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        Text(
            text = event.title,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = IslandColors.PrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(weight = 1f, fill = false),
        )

        Text(
            text = metaText,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = IslandColors.SecondaryText,
            maxLines = 1,
        )
    }
}

@Preview(name = "AppTraceIslandLivePeekPill — Success Light", showBackground = true)
@Composable
private fun AppTraceIslandLivePeekPillLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = IslandColors.Background,
            border = BorderStroke(width = 1.dp, color = IslandColors.ApiAccent.copy(alpha = 0.6f)),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            AppTraceIslandLivePeekPill(
                event = AppTraceIslandEvent(
                    id = "1",
                    category = AppTraceIslandCategory.HTTP_SUCCESS,
                    priority = AppTraceIslandEventPriority.NORMAL,
                    title = "POST /v1/eligibility",
                    subtitle = "HTTP 200 · 114 ms",
                    statusCode = 200,
                    durationMs = 114L,
                ),
            )
        }
    }
}

@Preview(name = "AppTraceIslandLivePeekPill — Error Dark", showBackground = true)
@Composable
private fun AppTraceIslandLivePeekPillDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = IslandColors.Background,
            border = BorderStroke(width = 1.dp, color = IslandColors.CrashAccent.copy(alpha = 0.6f)),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            AppTraceIslandLivePeekPill(
                event = AppTraceIslandEvent(
                    id = "2",
                    category = AppTraceIslandCategory.HTTP_ERROR,
                    priority = AppTraceIslandEventPriority.HIGH,
                    title = "POST /oauth2/token",
                    subtitle = "HTTP 406 · 321 ms",
                    statusCode = 406,
                    durationMs = 321L,
                ),
            )
        }
    }
}
