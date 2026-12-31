package com.apptrace.feature.recomposition.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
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
import com.apptrace.feature.recomposition.tracker.RecompositionEntry
import com.apptrace.feature.recomposition.tracker.RecompositionStability
import java.util.Locale

/**
 * Edge-to-edge flat Compose recomposition row matching the Activity Feed row design:
 * optional 2dp left accent bar, top-aligned stability badge, composable title with count,
 * tag line, rate/interval metadata line, and optional bottom hairline divider.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecompositionRow(
    entry: RecompositionEntry,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    showBottomDivider: Boolean = true,
) {
    val (badgeColor, badgeBg) = when (entry.stability) {
        RecompositionStability.UNSTABLE -> palette.error to palette.errorSoft
        RecompositionStability.WARM -> palette.warning to palette.warningSoft
        RecompositionStability.STABLE -> palette.success to palette.successSoft
    }
    val leftBarColor = when (entry.stability) {
        RecompositionStability.UNSTABLE -> palette.error
        RecompositionStability.WARM -> palette.warning
        RecompositionStability.STABLE -> Color.Transparent
    }
    val rowBg = when (entry.stability) {
        RecompositionStability.UNSTABLE -> palette.errorSoft.copy(alpha = if (palette.isDark) 0.25f else 0.30f)
        else -> palette.surface
    }
    val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
    val avgLabel = if (entry.avgIntervalMs > 0L) {
        stringResource(id = R.string.apptrace_recomp_avg_ms, entry.avgIntervalMs)
    } else {
        null
    }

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
                label = entry.stability.label,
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
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = entry.name,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (entry.stability == RecompositionStability.UNSTABLE) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        color = if (entry.stability == RecompositionStability.UNSTABLE) {
                            palette.error
                        } else {
                            palette.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Text(
                        text = "${entry.count}×",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = badgeColor,
                        maxLines = 1,
                    )
                }
                if (entry.tag.isNotBlank()) {
                    Text(
                        text = entry.tag,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Text(
                        text = rateStr,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                    )
                    avgLabel?.let { label ->
                        Text(
                            text = label,
                            fontSize = 12.sp,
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

@Preview(name = "RecompositionRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun RecompositionRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionRow(
            entry = RecompositionEntry("ProductCard", "Home", 48, 1000L, 6000L, 106L, 9.4f, RecompositionStability.UNSTABLE),
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}

@Preview(name = "RecompositionRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun RecompositionRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        RecompositionRow(
            entry = RecompositionEntry("CartBadge", "TopBar", 12, 1000L, 7000L, 545L, 1.8f, RecompositionStability.WARM),
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}
