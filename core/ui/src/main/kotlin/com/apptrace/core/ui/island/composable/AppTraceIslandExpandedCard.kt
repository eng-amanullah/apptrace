package com.apptrace.core.ui.island.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
 * Expanded Dynamic Island card matching Stitch `3d`: branded header with LIVE/PAUSED pill
 * and Pause/Collapse buttons, 3-column telemetry counter grid, latest event strip, and
 * full-width Open AppTrace pill button.
 */
@Composable
internal fun AppTraceIslandExpandedCard(
    event: AppTraceIslandEvent?,
    apiCount: Int,
    crashCount: Int,
    eventCount: Int,
    isPaused: Boolean,
    hostAppName: String,
    cutoutHeightDp: Int,
    onInspectClick: () -> Unit,
    onTogglePauseClick: () -> Unit,
    onCollapseClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOverCutout: Boolean = true,
) {
    val statusDotColor = if (isPaused) IslandColors.EventAccent else IslandColors.LiveGreen
    val statusPillBg = if (isPaused) IslandColors.EventBg else IslandColors.LiveGreenBg
    val statusPillLabel = stringResource(
        id = if (isPaused) R.string.apptrace_island_paused else R.string.apptrace_island_live,
    )
    val subtitleText = when {
        hostAppName.isNotBlank() && isPaused -> {
            stringResource(id = R.string.apptrace_island_paused_subtitle, hostAppName)
        }
        hostAppName.isNotBlank() -> {
            stringResource(id = R.string.apptrace_island_recording_subtitle, hostAppName)
        }
        isPaused -> stringResource(id = R.string.apptrace_island_paused_fallback)
        else -> stringResource(id = R.string.apptrace_island_recording_fallback)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = if (isOverCutout) (cutoutHeightDp.coerceAtLeast(20) / 2 + 8).dp else 12.dp,
                bottom = 12.dp,
            ),
    ) {
        // Header row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 32.dp)
                    .clip(shape = CircleShape)
                    .background(color = Color.White)
                    .padding(all = 4.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_apptrace_logo),
                    contentDescription = stringResource(id = R.string.apptrace_app_name),
                    modifier = Modifier.size(size = 22.dp),
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_app_name),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = IslandColors.PrimaryText,
                        maxLines = 1,
                    )
                    Surface(
                        shape = RoundedCornerShape(percent = 50),
                        color = statusPillBg,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(size = 6.dp)
                                    .clip(shape = CircleShape)
                                    .background(color = statusDotColor),
                            )
                            Text(
                                text = statusPillLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusDotColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = subtitleText,
                    fontSize = 12.sp,
                    color = IslandColors.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onTogglePauseClick,
                    modifier = Modifier
                        .size(size = 30.dp)
                        .clip(shape = CircleShape)
                        .background(color = IslandColors.SurfaceStrip),
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = stringResource(
                            id = if (isPaused) {
                                R.string.apptrace_island_resume
                            } else {
                                R.string.apptrace_island_pause
                            },
                        ),
                        tint = IslandColors.SecondaryText,
                        modifier = Modifier.size(size = 16.dp),
                    )
                }
                IconButton(
                    onClick = onCollapseClick,
                    modifier = Modifier
                        .size(size = 30.dp)
                        .clip(shape = CircleShape)
                        .background(color = IslandColors.SurfaceStrip),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = stringResource(id = R.string.apptrace_island_dismiss),
                        tint = IslandColors.SecondaryText,
                        modifier = Modifier.size(size = 16.dp),
                    )
                }
            }
        }

        // 3-column telemetry counters
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            IslandMetricTile(
                icon = Icons.Rounded.SwapVert,
                iconTint = IslandColors.ApiAccent,
                count = apiCount,
                countColor = IslandColors.PrimaryText,
                label = stringResource(id = R.string.apptrace_island_metric_api),
                borderColor = IslandColors.Border,
                onClick = onInspectClick,
                modifier = Modifier.weight(weight = 1f),
            )
            IslandMetricTile(
                icon = Icons.Rounded.BugReport,
                iconTint = IslandColors.CrashAccent,
                count = crashCount,
                countColor = IslandColors.CrashAccent,
                label = stringResource(id = R.string.apptrace_island_metric_crash),
                borderColor = IslandColors.CrashAccent.copy(alpha = 0.4f),
                onClick = onInspectClick,
                modifier = Modifier.weight(weight = 1f),
            )
            IslandMetricTile(
                icon = Icons.Rounded.Bolt,
                iconTint = IslandColors.EventAccent,
                count = eventCount,
                countColor = IslandColors.PrimaryText,
                label = stringResource(id = R.string.apptrace_island_metric_events),
                borderColor = IslandColors.Border,
                onClick = onInspectClick,
                modifier = Modifier.weight(weight = 1f),
            )
        }

        // Latest event strip
        if (event != null) {
            val badgeBg = IslandColors.badgeBackgroundFor(event.category)
            val badgeFg = IslandColors.badgeTextFor(event.category)
            val badgeText = IslandDisplayFormatter.formatPeekBadge(event = event)
            val metaText = IslandDisplayFormatter.formatPeekMeta(event = event)
                ?: stringResource(id = R.string.apptrace_island_just_now)

            Surface(
                shape = RoundedCornerShape(size = 10.dp),
                color = IslandColors.SurfaceStrip,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInspectClick),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(size = 4.dp),
                        color = badgeBg,
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = event.title,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = IslandColors.PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Text(
                        text = metaText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = IslandColors.SecondaryText,
                        maxLines = 1,
                    )
                }
            }
        }

        // Primary action pill
        Button(
            onClick = onInspectClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = IslandColors.InspectButtonBg,
                contentColor = IslandColors.InspectButtonText,
            ),
            shape = RoundedCornerShape(percent = 50),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(height = 38.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(size = 16.dp),
            )
            Spacer(modifier = Modifier.width(width = 6.dp))
            Text(
                text = stringResource(id = R.string.apptrace_island_open_apptrace),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IslandMetricTile(
    icon: ImageVector,
    iconTint: Color,
    count: Int,
    countColor: Color,
    label: String,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 10.dp),
        color = IslandColors.SurfaceTileElevated,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(size = 16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                Text(
                    text = IslandDisplayFormatter.formatCompactCount(count),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = countColor,
                    maxLines = 1,
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = IslandColors.SecondaryText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview(name = "AppTraceIslandExpandedCard — Light", showBackground = true, widthDp = 360)
@Composable
private fun AppTraceIslandExpandedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Surface(
            shape = RoundedCornerShape(size = 24.dp),
            color = IslandColors.Background,
            border = BorderStroke(width = 1.dp, color = IslandColors.Border),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            AppTraceIslandExpandedCard(
                event = AppTraceIslandEvent(
                    id = "1",
                    category = AppTraceIslandCategory.HTTP_ERROR,
                    priority = AppTraceIslandEventPriority.HIGH,
                    title = "POST /oauth2/token",
                    subtitle = "HTTP 406 Not Acceptable",
                    statusCode = 406,
                    durationMs = 321L,
                ),
                apiCount = 14,
                crashCount = 2,
                eventCount = 8,
                isPaused = false,
                hostAppName = "Cockpit Stage",
                cutoutHeightDp = 0,
                isOverCutout = false,
                onInspectClick = {},
                onTogglePauseClick = {},
                onCollapseClick = {},
            )
        }
    }
}

@Preview(name = "AppTraceIslandExpandedCard — Dark", showBackground = true, widthDp = 360)
@Composable
private fun AppTraceIslandExpandedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Surface(
            shape = RoundedCornerShape(size = 24.dp),
            color = IslandColors.Background,
            border = BorderStroke(width = 1.dp, color = IslandColors.Border),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            AppTraceIslandExpandedCard(
                event = AppTraceIslandEvent(
                    id = "2",
                    category = AppTraceIslandCategory.HTTP_SUCCESS,
                    priority = AppTraceIslandEventPriority.NORMAL,
                    title = "POST /v1/eligibility",
                    subtitle = "HTTP 200 OK",
                    statusCode = 200,
                    durationMs = 114L,
                ),
                apiCount = 14,
                crashCount = 2,
                eventCount = 8,
                isPaused = true,
                hostAppName = "Cockpit Stage",
                cutoutHeightDp = 0,
                isOverCutout = false,
                onInspectClick = {},
                onTogglePauseClick = {},
                onCollapseClick = {},
            )
        }
    }
}
