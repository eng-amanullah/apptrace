package com.apptrace.logcat.composable

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.apptrace.logcat.utils.LogcatEntry

/**
 * Edge-to-edge flat Logcat row matching the Activity Feed row design:
 * optional 2dp left accent bar, level badge, tag title with timestamp, message preview,
 * expandable inline raw log box, and optional bottom hairline divider.
 */
@Composable
fun LogcatRow(
    entry: LogcatEntry,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    showBottomDivider: Boolean = true,
) {
    val isError = (entry.level == "E") || (entry.level == "A") || (entry.level == "F")
    val isWarning = entry.level == "W"
    val levelColor = when (entry.level) {
        "E", "A", "F" -> palette.error
        "W" -> palette.warning
        "I" -> palette.info
        else -> palette.onSurfaceVariant
    }
    val levelBg = when (entry.level) {
        "E", "A", "F" -> palette.errorSoft
        "W" -> palette.warningSoft
        "I" -> palette.infoSoft
        else -> palette.surfaceContainer
    }
    val rowBg = when {
        expanded -> palette.primary.copy(alpha = if (palette.isDark) 0.10f else 0.04f)
        isError -> palette.errorSoft.copy(alpha = if (palette.isDark) 0.30f else 0.40f)
        isWarning -> palette.warningSoft.copy(alpha = if (palette.isDark) 0.22f else 0.30f)
        else -> palette.surface
    }
    val leftBarColor = when {
        isError -> palette.error
        isWarning -> palette.warning
        expanded -> palette.primary
        else -> Color.Transparent
    }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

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
            .animateContentSize(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            CommonRowBadge(
                label = entry.level,
                textColor = levelColor,
                backgroundColor = levelBg,
                borderColor = levelColor.copy(alpha = if (isError || isWarning) 0.25f else 0f),
                modifier = Modifier.padding(top = 2.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = entry.tag.ifBlank { "Logcat" },
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (isError || expanded) FontWeight.Bold else FontWeight.Medium,
                        color = if (isError) palette.error else palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(end = 8.dp),
                    )
                    if (entry.timestamp.isNotEmpty()) {
                        Text(
                            text = entry.timestamp,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                if (!expanded) {
                    Text(
                        text = entry.message,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (isError) palette.error else palette.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(size = 6.dp),
                        color = if (isError) palette.errorSoft else palette.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isError) {
                                palette.error.copy(alpha = 0.3f)
                            } else {
                                dividerColor
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .heightIn(max = 220.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(state = rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = entry.raw,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = if (isError) palette.error else palette.onSurface,
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TextButton(
                            onClick = onCopy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 14.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_action_copy),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                    }
                }
            }
        }
        if (showBottomDivider) {
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }
    }
}

private val previewEntry = LogcatEntry(
    id = 1L,
    timestamp = "19:14:22.104",
    level = "E",
    tag = "OkHttp",
    message = "HTTP 406 Not Acceptable /oauth2/token",
    raw = "12-23 19:14:22.104 E/OkHttp(1234): HTTP 406 Not Acceptable /oauth2/token",
)

@Preview(name = "LogcatRow — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun LogcatRowCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LogcatRow(
            entry = previewEntry,
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
        )
    }
}

@Preview(name = "LogcatRow — Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun LogcatRowExpandedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LogcatRow(
            entry = previewEntry,
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
        )
    }
}
