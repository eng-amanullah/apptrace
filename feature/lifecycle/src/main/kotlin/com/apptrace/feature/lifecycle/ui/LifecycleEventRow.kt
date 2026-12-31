package com.apptrace.feature.lifecycle.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonRowBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry

/**
 * Edge-to-edge flat lifecycle event row matching the Activity Feed row design:
 * optional 2dp left accent bar, top-aligned event badge, component title + kind pill,
 * monospace full name, timestamp/duration metadata line, and optional bottom hairline divider.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LifecycleEventRow(
    entry: LifecycleEventEntry,
    formattedTime: String,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    showBottomDivider: Boolean = true,
) {
    val (badgeColor, badgeBg) = when (entry.event) {
        "RESUMED" -> palette.success to palette.successSoft
        "DESTROYED" -> palette.error to palette.errorSoft
        "PAUSED", "STOPPED" -> palette.warning to palette.warningSoft
        else -> palette.info to palette.infoSoft
    }
    val leftBarColor = when (entry.event) {
        "DESTROYED" -> palette.error
        "PAUSED", "STOPPED" -> palette.warning
        else -> Color.Transparent
    }
    val rowBg = when (entry.event) {
        "DESTROYED" -> palette.errorSoft.copy(alpha = if (palette.isDark) 0.22f else 0.30f)
        else -> palette.surface
    }
    val kindLabel = stringResource(
        id = when (entry.kind) {
            LifecycleEventEntry.KIND_FRAGMENT -> R.string.apptrace_lifecycle_kind_fragment
            LifecycleEventEntry.KIND_SCREEN -> R.string.apptrace_lifecycle_kind_screen
            else -> R.string.apptrace_lifecycle_kind_activity
        },
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = rowBg)
            .drawWithContent {
                drawContent()
                if (leftBarColor != Color.Transparent) {
                    drawRect(
                        color = leftBarColor,
                        topLeft = Offset.Zero,
                        size = Size(width = 2.dp.toPx(), height = size.height),
                    )
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onCopy,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            CommonRowBadge(
                label = entry.event,
                textColor = badgeColor,
                backgroundColor = badgeBg,
                borderColor = badgeColor.copy(alpha = 0.25f),
                modifier = Modifier.padding(top = 2.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = entry.activityName,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (entry.event == "DESTROYED") FontWeight.Bold else FontWeight.Medium,
                        color = if (entry.event == "DESTROYED") palette.error else palette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(size = 4.dp),
                        color = palette.outlineVariant.copy(alpha = 0.35f),
                    ) {
                        Text(
                            text = kindLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = entry.fullName,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Text(
                        text = formattedTime,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                    )
                    entry.durationMs?.let { durationMs ->
                        Text(
                            text = "$durationMs ms",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (showBottomDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}

@Preview(name = "LifecycleEventRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleEventRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleEventRow(
            entry = LifecycleEventEntry(2L, "CheckoutActivity", "com.apptrace.sample.CheckoutActivity", "PAUSED", 1_700_000_001_500L, durationMs = 4_230L),
            formattedTime = "10:15:01",
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}

@Preview(name = "LifecycleEventRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleEventRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LifecycleEventRow(
            entry = LifecycleEventEntry(3L, "CheckoutActivity", "com.apptrace.sample.CheckoutActivity", "DESTROYED", 1_700_000_002_500L, durationMs = 4_230L),
            formattedTime = "10:15:02",
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}
