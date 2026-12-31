package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Edge-to-edge expandable group section styled identically to Activity Feed's group card:
 * left 3dp accent bar, tinted header, title + chevron, optional subtitle/stats row,
 * count pill + optional secondary pill, and hairline dividers separating flat child rows.
 */
@Composable
fun CommonFeedStyleGroupCard(
    title: String,
    countLabel: String,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    statsLabel: String? = null,
    secondaryLabel: String? = null,
    accentColor: Color = palette.primary,
    headerBackground: Color = palette.surfaceContainerLow,
    borderColor: Color = palette.outlineVariant,
    showIndicatorDot: Boolean = false,
    toggleContentDescription: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pillBg = accentColor.copy(alpha = if (palette.isDark) 0.20f else 0.10f)
    val resolvedCd = toggleContentDescription ?: stringResource(
        id = if (isExpanded) R.string.apptrace_studio_collapse else R.string.apptrace_studio_expand,
    )

    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = borderColor.copy(alpha = 0.7f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(intrinsicSize = IntrinsicSize.Min)
                    .background(color = headerBackground)
                    .clickable(onClick = onToggleExpanded),
            ) {
                Box(
                    modifier = Modifier
                        .width(width = 3.dp)
                        .fillMaxHeight()
                        .background(color = accentColor),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(start = 13.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = title,
                            color = palette.onSurface,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(weight = 1f),
                        )
                        Icon(
                            imageVector = if (isExpanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = resolvedCd,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }

                    if (!subtitle.isNullOrBlank() || !statsLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    color = palette.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(weight = 1f),
                                )
                            } else {
                                Box(modifier = Modifier.weight(weight = 1f))
                            }
                            if (!statsLabel.isNullOrBlank()) {
                                Text(
                                    text = statsLabel,
                                    color = palette.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(size = 4.dp),
                            color = pillBg,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                if (showIndicatorDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(size = 6.dp)
                                            .clip(shape = CircleShape)
                                            .background(color = accentColor),
                                    )
                                }
                                Text(
                                    text = countLabel,
                                    color = accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (!secondaryLabel.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(size = 4.dp),
                                color = palette.surface.copy(alpha = if (palette.isDark) 0.55f else 0.85f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = borderColor.copy(alpha = 0.6f),
                                ),
                            ) {
                                Text(
                                    text = secondaryLabel,
                                    color = accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (isExpanded) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = borderColor.copy(alpha = 0.7f),
                )
                content()
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = borderColor.copy(alpha = 0.7f),
            )
        }
    }
}

@Preview(name = "CommonFeedStyleGroupCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun CommonFeedStyleGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        CommonFeedStyleGroupCard(
            title = "GET /api/v1/products",
            subtitle = "api.example.com",
            statsLabel = "Latest 14:20:05",
            countLabel = "1 ACTIVE · 2 RULES",
            secondaryLabel = "MOCK",
            showIndicatorDot = true,
            isExpanded = true,
            onToggleExpanded = {},
            palette = palette,
        ) {
            Text(
                text = "Child row preview",
                color = palette.onSurface,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Preview(name = "CommonFeedStyleGroupCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun CommonFeedStyleGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        CommonFeedStyleGroupCard(
            title = "GET /api/v1/products",
            subtitle = "api.example.com",
            statsLabel = "Latest 2m ago",
            countLabel = "2 SAVED",
            isExpanded = false,
            onToggleExpanded = {},
            palette = palette,
        ) {}
    }
}
