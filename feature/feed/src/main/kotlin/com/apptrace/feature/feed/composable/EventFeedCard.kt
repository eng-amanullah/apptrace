package com.apptrace.feature.feed.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType

/**
 * Flat Chucker-style event, crash, or ANR feed row matching the AppTrace Minimal design:
 * left unseen accent bar, status/type badge with inline unseen dot, optional inline stack or
 * property preview drawer, and source/timing metadata.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EventFeedCard(
    event: TraceEvent,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSeen: Boolean = false,
    compact: Boolean = false,
    isSelected: Boolean = false,
    isExpanded: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onToggleExpand: (() -> Unit)? = null,
) {
    val isCrashlyticsWarning = event.type == TraceEventType.EVENT &&
        (event.meta.contains(other = "crashlytics", ignoreCase = true) ||
            event.title.contains(other = "non_fatal", ignoreCase = true))
    val tone = when {
        event.type == TraceEventType.CRASH || event.type == TraceEventType.ANR -> AppTraceTone.ERROR
        isCrashlyticsWarning -> AppTraceTone.WARNING
        else -> AppTraceTone.INFO
    }
    val toneColor = palette.toneFg(tone = tone)
    val toneBg = palette.toneBg(tone = tone)
    val previewLines = remember(key1 = event.stackTrace, key2 = event.details, key3 = event.type) {
        buildEventPreviewLines(event = event)
    }
    val hasExpandableDetails = onToggleExpand != null && previewLines.isNotEmpty()
    val unseenBarColor = palette.primary
    val rowBackground = when {
        isSelected -> palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
        !isSeen -> palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
        else -> palette.surface
    }
    val titleWeight = if (!isSeen) FontWeight.Bold else FontWeight.Medium
    val titleColor = when {
        event.type == TraceEventType.EVENT -> palette.onSurface
        else -> toneColor
    }
    val previewBg = when {
        event.type == TraceEventType.CRASH || event.type == TraceEventType.ANR -> palette.errorSoft
        isCrashlyticsWarning -> palette.warningSoft
        else -> palette.surfaceContainerLow
    }
    val previewBorder = when {
        event.type == TraceEventType.CRASH || event.type == TraceEventType.ANR ->
            palette.error.copy(alpha = 0.3f)
        isCrashlyticsWarning -> palette.warning.copy(alpha = 0.3f)
        else -> palette.outlineVariant.copy(alpha = 0.6f)
    }
    val previewTextColor = when {
        event.type == TraceEventType.CRASH || event.type == TraceEventType.ANR -> palette.error
        isCrashlyticsWarning -> palette.warning
        else -> palette.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = rowBackground)
            .drawWithContent {
                drawContent()
                if (!isSeen) {
                    drawRect(
                        color = unseenBarColor,
                        topLeft = Offset.Zero,
                        size = Size(width = 2.dp.toPx(), height = size.height),
                    )
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        if (compact) {
            val metaLine = buildString {
                append(AppTraceFormat.time(epochMillis = event.timestampMillis))
                event.blockedMs?.let { append(" • $it ms") }
                if (event.meta.isNotEmpty()) append(" • ${event.meta}")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.width(width = 62.dp),
                ) {
                    if (!isSeen) {
                        Box(
                            modifier = Modifier
                                .size(size = 6.dp)
                                .clip(shape = CircleShape)
                                .background(color = palette.primary),
                        )
                    }
                    EventTypeBadge(
                        eventType = event.type,
                        toneColor = toneColor,
                        toneBg = toneBg,
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(
                        text = event.title,
                        color = titleColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isExpanded && hasExpandableDetails) {
                        FeedInlinePreviewBox(
                            lines = previewLines,
                            backgroundColor = previewBg,
                            borderColor = previewBorder,
                            textColor = previewTextColor,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                if (hasExpandableDetails) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(id = R.string.apptrace_feed_toggle_details),
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier
                            .size(size = 24.dp)
                            .clip(shape = CircleShape)
                            .clickable(onClick = onToggleExpand)
                            .padding(all = 3.dp),
                    )
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
            return@Column
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier
                    .width(width = 62.dp)
                    .padding(top = 2.dp),
            ) {
                if (!isSeen) {
                    Box(
                        modifier = Modifier
                            .size(size = 7.dp)
                            .clip(shape = CircleShape)
                            .background(color = palette.primary),
                    )
                }
                EventTypeBadge(
                    eventType = event.type,
                    toneColor = toneColor,
                    toneBg = toneBg,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = event.title,
                        color = titleColor,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = titleWeight,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    if (event.type == TraceEventType.EVENT && event.meta.isNotBlank()) {
                        Text(
                            text = event.meta,
                            color = toneColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (hasExpandableDetails) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = stringResource(id = R.string.apptrace_feed_toggle_details),
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier
                                .size(size = 24.dp)
                                .clip(shape = CircleShape)
                                .clickable(onClick = onToggleExpand)
                                .padding(all = 3.dp),
                        )
                    }
                }

                if (event.subtitle.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (event.type == TraceEventType.EVENT) {
                                Icons.Rounded.Bolt
                            } else {
                                Icons.Rounded.BugReport
                            },
                            contentDescription = null,
                            tint = toneColor,
                            modifier = Modifier.size(size = 14.dp),
                        )
                        Text(
                            text = event.subtitle,
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Text(
                        text = AppTraceFormat.time(epochMillis = event.timestampMillis),
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.then(
                            other = if (event.blockedMs != null) Modifier.weight(weight = 1f) else Modifier,
                        ),
                    )

                    event.blockedMs?.let { blocked ->
                        Text(
                            text = "$blocked ms",
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.then(
                                other = if (event.meta.isNotEmpty()) Modifier else Modifier.weight(weight = 1f),
                            ),
                        )
                    }

                    if (event.type != TraceEventType.EVENT && event.meta.isNotEmpty()) {
                        Text(
                            text = event.meta,
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }
                }

                if (isExpanded && hasExpandableDetails) {
                    FeedInlinePreviewBox(
                        lines = previewLines,
                        backgroundColor = previewBg,
                        borderColor = previewBorder,
                        textColor = previewTextColor,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun EventTypeBadge(
    eventType: TraceEventType,
    toneColor: Color,
    toneBg: Color,
) {
    if (eventType == TraceEventType.EVENT) {
        Surface(
            shape = RoundedCornerShape(size = 4.dp),
            color = toneBg,
            border = BorderStroke(width = 1.dp, color = toneColor.copy(alpha = 0.25f)),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_feed_badge_evt),
                color = toneColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
    } else {
        Text(
            text = eventType.badgeLabel.take(n = 5),
            color = toneColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

private fun buildEventPreviewLines(event: TraceEvent): List<String> = when (event.type) {
    TraceEventType.CRASH, TraceEventType.ANR -> {
        val allLines = event.stackTrace
            .orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()
        val atLines = allLines.filter { it.startsWith(prefix = "at ") }
        when {
            atLines.isNotEmpty() -> atLines.take(n = 2)
            allLines.isNotEmpty() -> allLines.take(n = 2)
            else -> emptyList()
        }
    }

    TraceEventType.EVENT -> {
        event.details
            .orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(n = 3)
            .toList()
    }
}

private val previewTraceEvent = TraceEvent(
    id = "ev-preview-1",
    type = TraceEventType.ANR,
    title = "Main Thread Blocked • Input dispatching timed out",
    subtitle = "com.apptrace.sample.HomeActivity",
    timestampMillis = 1_797_901_700_000L,
    blockedMs = 5140L,
    stackTrace = "at com.apptrace.sample.HomeActivity.loadFeed(HomeActivity.kt:84)\nat android.os.Handler.dispatchMessage(Handler.java:106)",
)

@Preview(name = "EventFeedCard — ANR Light", showBackground = true, widthDp = 390)
@Composable
private fun EventFeedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        EventFeedCard(
            event = previewTraceEvent,
            palette = LocalAppTracePalette.current,
            isSeen = false,
            isExpanded = true,
            onToggleExpand = {},
            onClick = {},
        )
    }
}

@Preview(name = "EventFeedCard — Event Dark", showBackground = true, widthDp = 390)
@Composable
private fun EventFeedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        EventFeedCard(
            event = previewTraceEvent.copy(
                type = TraceEventType.EVENT,
                title = "checkout_submitted",
                subtitle = "cart_value=142.50",
                meta = "Firebase",
                blockedMs = null,
                stackTrace = null,
                details = "item_count=3\ncurrency=USD\npayment=card",
            ),
            palette = LocalAppTracePalette.current,
            isSeen = true,
            isExpanded = true,
            onToggleExpand = {},
            onClick = {},
        )
    }
}
