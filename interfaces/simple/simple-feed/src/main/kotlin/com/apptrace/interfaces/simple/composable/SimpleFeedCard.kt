package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.AgeUnit
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData

/**
 * Expandable feed card matching the Stitch AppTrace Simple Live Stream design.
 * Expands instantaneously (`if (expanded)`) to avoid animation lag inside lists.
 */
@Composable
fun SimpleFeedCard(
    item: UnifiedFeedItem,
    expanded: Boolean,
    nowMillis: Long,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onInspectNetwork: (NetworkLog) -> Unit,
    onMock200: (NetworkLog) -> Unit,
    onCopyCurl: (NetworkLog) -> Unit,
    onOpenEvent: (TraceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotColor: Color
    val titleText: String
    val subtitleText: String
    val subtitleColor: Color
    val trailingText: String
    val isMonoTitle: Boolean

    when (item) {
        is UnifiedFeedItem.Network -> {
            val log = item.log
            val isErr = log.isClientError || log.isServerOrNetworkError
            dotColor = when {
                isErr -> palette.error
                log.isMocked -> palette.primary
                log.isSuccess -> palette.success
                else -> palette.warning
            }
            titleText = log.path
            val statusPart = when {
                log.statusCode != null -> listOfNotNull(
                    log.statusCode.toString(),
                    log.statusMessage?.takeIf { it.isNotBlank() },
                ).joinToString(separator = " ")

                log.error != null -> stringResource(id = R.string.apptrace_simple_network_error)
                else -> stringResource(id = R.string.apptrace_simple_pending)
            }
            val mockTag = if (log.isMocked) " · ${stringResource(id = R.string.apptrace_simple_label_mock)}" else ""
            subtitleText = "${log.method} · $statusPart$mockTag"
            subtitleColor = if (isErr) palette.error else palette.onSurfaceVariant
            trailingText = SimpleFormatters.formatDurationCompact(durationMs = log.durationMs)
            isMonoTitle = true
        }

        is UnifiedFeedItem.Event -> {
            val event = item.event
            dotColor = when (event.type) {
                TraceEventType.CRASH -> palette.secondary
                TraceEventType.ANR -> palette.warning
                TraceEventType.EVENT -> palette.primary
            }
            titleText = event.title
            val typePrefix = when (event.type) {
                TraceEventType.CRASH -> stringResource(id = R.string.apptrace_simple_label_crash)
                TraceEventType.ANR -> stringResource(id = R.string.apptrace_simple_label_anr)
                TraceEventType.EVENT -> event.meta.ifBlank {
                    stringResource(id = R.string.apptrace_simple_label_event)
                }
            }
            subtitleText = if (event.subtitle.isNotBlank()) "$typePrefix · ${event.subtitle}" else typePrefix
            subtitleColor = palette.onSurfaceVariant
            val (value, unit) = SimpleFormatters.formatAgeParts(
                timestampMillis = event.timestampMillis,
                nowMillis = nowMillis,
            )
            trailingText = when (unit) {
                AgeUnit.SECONDS -> stringResource(id = R.string.apptrace_simple_time_ago_sec, value)
                AgeUnit.MINUTES -> stringResource(id = R.string.apptrace_simple_time_ago_min, value)
                AgeUnit.HOURS -> stringResource(id = R.string.apptrace_simple_time_ago_hour, value)
            }
            isMonoTitle = false
        }
    }

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(size = 10.dp)
                            .clip(shape = CircleShape)
                            .background(color = dotColor),
                    )
                    Column(modifier = Modifier.weight(weight = 1f)) {
                        Text(
                            text = titleText,
                            fontSize = if (isMonoTitle) 13.sp else 15.sp,
                            fontWeight = if (isMonoTitle) FontWeight.Medium else FontWeight.SemiBold,
                            fontFamily = if (isMonoTitle) FontFamily.Monospace else FontFamily.Default,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitleText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(
                        text = trailingText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            }

            if (expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape = RoundedCornerShape(size = 14.dp))
                        .background(color = palette.surfaceContainerLow)
                        .padding(all = 12.dp),
                ) {
                    when (item) {
                        is UnifiedFeedItem.Network -> {
                            val log = item.log
                            val snippet = log.error
                                ?: log.responseBody?.take(n = 140)
                                ?: log.statusMessage
                                ?: log.host
                            if (snippet.isNotBlank()) {
                                Text(
                                    text = snippet,
                                    fontSize = 12.sp,
                                    fontFamily = if (log.error == null && log.responseBody != null) {
                                        FontFamily.Monospace
                                    } else {
                                        FontFamily.Default
                                    },
                                    color = palette.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                                    Surface(
                                        onClick = { onInspectNetwork(log) },
                                        shape = CircleShape,
                                        color = palette.primary,
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.apptrace_simple_action_inspect),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        )
                                    }
                                    Surface(
                                        onClick = { onMock200(log) },
                                        shape = CircleShape,
                                        color = palette.surfaceContainer,
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.apptrace_simple_action_mock_200),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                                SimpleCircularIconButton(
                                    icon = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(id = R.string.apptrace_simple_action_copy_curl),
                                    palette = palette,
                                    onClick = { onCopyCurl(log) },
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                )
                            }
                        }

                        is UnifiedFeedItem.Event -> {
                            val event = item.event
                            val detailText = event.details?.take(n = 180)
                                ?: event.stackTrace?.lineSequence()?.firstOrNull()
                                ?: event.subtitle
                            if (detailText.isNotBlank()) {
                                Text(
                                    text = detailText,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                onClick = { onOpenEvent(event) },
                                shape = CircleShape,
                                color = palette.primary,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_simple_action_view_trace),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "SimpleFeedCard — Light", showBackground = true, backgroundColor = 0xFFF8FAF9, widthDp = 390)
@Composable
private fun SimpleFeedCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleFeedCard(
            item = UnifiedFeedItem.Network(log = SimplePreviewData.timeoutLog),
            expanded = true,
            nowMillis = SimplePreviewData.nowMs,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onInspectNetwork = {},
            onMock200 = {},
            onCopyCurl = {},
            onOpenEvent = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleFeedCard — Dark", showBackground = true, backgroundColor = 0xFF111414, widthDp = 390)
@Composable
private fun SimpleFeedCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleFeedCard(
            item = UnifiedFeedItem.Event(event = SimplePreviewData.crashEvent),
            expanded = true,
            nowMillis = SimplePreviewData.nowMs,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onInspectNetwork = {},
            onMock200 = {},
            onCopyCurl = {},
            onOpenEvent = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
