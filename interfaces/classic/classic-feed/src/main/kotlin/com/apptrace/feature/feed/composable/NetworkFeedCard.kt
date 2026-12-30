package com.apptrace.feature.feed.composable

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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.feed.util.buildCacheSummaryLines
import com.apptrace.feature.feed.util.extractCacheMaxAge

/**
 * Flat Chucker-style network feed row matching the AppTrace Minimal design:
 * left unseen accent bar, status code with inline unseen dot, method + path, host + badges,
 * metadata row, and optional expandable cache-header preview drawer.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NetworkFeedCard(
    log: NetworkLog,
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
    val tone = when {
        log.isServerOrNetworkError -> AppTraceTone.ERROR
        log.isClientError -> AppTraceTone.WARNING
        log.isSuccess -> AppTraceTone.SUCCESS
        else -> AppTraceTone.INFO
    }
    val statusColor = palette.toneFg(tone = tone)
    val pathColor = if (log.isServerOrNetworkError || log.isClientError) statusColor else palette.onSurface
    val badge = log.statusCode?.toString()
        ?: if (log.error != null) stringResource(id = R.string.apptrace_status_err) else "..."
    val isCachedOnly = log.isCached && !log.isMocked
    val cacheMaxAge = remember(key1 = log.responseHeaders, key2 = isCachedOnly) {
        if (isCachedOnly) extractCacheMaxAge(responseHeaders = log.responseHeaders) else null
    }
    val cacheSummaryLines = remember(key1 = log.responseHeaders, key2 = isCachedOnly) {
        if (isCachedOnly) buildCacheSummaryLines(responseHeaders = log.responseHeaders) else emptyList()
    }
    val hasExpandableDetails = onToggleExpand != null && isCachedOnly && cacheSummaryLines.isNotEmpty()
    val rawDurationText = AppTraceFormat.duration(durationMs = log.durationMs)
    val durationText = if (isCachedOnly && log.durationMs == 0L) {
        stringResource(id = R.string.apptrace_feed_cached_duration, rawDurationText)
    } else {
        rawDurationText
    }
    val unseenBarColor = palette.primary
    val rowBackground = when {
        isSelected -> palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
        !isSeen -> palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
        else -> palette.surface
    }
    val titleWeight = if (!isSeen) FontWeight.Bold else FontWeight.Medium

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
            val hostOrMock = when {
                log.isMocked -> stringResource(id = R.string.apptrace_badge_mocked)
                isCachedOnly -> buildString {
                    append(log.host.ifEmpty { log.url })
                    append(" • ")
                    append(
                        if (cacheMaxAge != null) {
                            stringResource(id = R.string.apptrace_feed_cached_max_age, cacheMaxAge)
                        } else {
                            stringResource(id = R.string.apptrace_badge_cached)
                        },
                    )
                }
                else -> log.host.ifEmpty { log.url }
            }
            val metaLine = buildString {
                append(hostOrMock)
                append(" • ")
                append(AppTraceFormat.time(epochMillis = log.requestTimeMillis))
                append(" • ")
                append(durationText)
                append(" • ")
                append(AppTraceFormat.bytes(size = log.totalSizeBytes))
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
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.width(width = 48.dp),
                ) {
                    if (!isSeen) {
                        Box(
                            modifier = Modifier
                                .size(size = 6.dp)
                                .clip(shape = CircleShape)
                                .background(color = palette.primary),
                        )
                    }
                    Text(
                        text = badge,
                        color = statusColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(
                        text = "${log.method} ${log.path}",
                        color = pathColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        color = if (isCachedOnly) palette.info else palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isExpanded && hasExpandableDetails) {
                        FeedInlinePreviewBox(
                            lines = cacheSummaryLines,
                            backgroundColor = palette.surfaceContainerLow,
                            borderColor = palette.outlineVariant.copy(alpha = 0.6f),
                            textColor = palette.onSurfaceVariant,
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
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                modifier = Modifier
                    .width(width = 52.dp)
                    .padding(top = 2.dp),
            ) {
                if (!isSeen) {
                    Box(
                        modifier = Modifier
                            .size(size = 8.dp)
                            .clip(shape = CircleShape)
                            .background(color = palette.primary),
                    )
                }
                Text(
                    text = badge,
                    color = statusColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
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
                        text = "${log.method} ${log.path}",
                        color = pathColor,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = titleWeight,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                    )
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

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Icon(
                            imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = stringResource(
                                id = if (log.isHttps) {
                                    R.string.apptrace_protocol_https
                                } else {
                                    R.string.apptrace_protocol_http
                                },
                            ),
                            tint = if (log.isHttps) palette.info else palette.warning,
                            modifier = Modifier.size(size = 14.dp),
                        )
                        Text(
                            text = log.host.ifEmpty { log.url },
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }
                    when {
                        log.isMocked -> {
                            Text(
                                text = stringResource(id = R.string.apptrace_badge_mocked),
                                color = palette.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                        isCachedOnly -> {
                            Surface(
                                shape = RoundedCornerShape(size = 6.dp),
                                color = palette.primary.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
                                modifier = Modifier.padding(start = 8.dp),
                            ) {
                                Text(
                                    text = if (cacheMaxAge != null) {
                                        stringResource(
                                            id = R.string.apptrace_feed_cached_max_age,
                                            cacheMaxAge,
                                        )
                                    } else {
                                        stringResource(id = R.string.apptrace_badge_cached)
                                    },
                                    color = palette.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    val timeText = if (isCachedOnly) {
                        AppTraceFormat.time(epochMillis = log.cachedFromMillis ?: log.requestTimeMillis)
                    } else {
                        AppTraceFormat.time(epochMillis = log.requestTimeMillis)
                    }
                    Text(
                        text = timeText,
                        color = if (isCachedOnly) palette.primary else palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (isCachedOnly) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Text(
                        text = durationText,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Text(
                        text = AppTraceFormat.bytes(size = log.totalSizeBytes),
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(weight = 1f),
                    )
                }

                if (isExpanded && hasExpandableDetails) {
                    FeedInlinePreviewBox(
                        lines = cacheSummaryLines,
                        backgroundColor = palette.surfaceContainerLow,
                        borderColor = palette.outlineVariant.copy(alpha = 0.6f),
                        textColor = palette.onSurfaceVariant,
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

private val previewNetworkLog = NetworkLog(
    id = "preview-1",
    method = "POST",
    url = "https://api-demo.apptrace.example.com/v2/auth/oauth2/token",
    requestTimeMillis = 1_797_901_700_000L,
    responseTimeMillis = 1_797_901_700_321L,
    durationMs = 321L,
    statusCode = 406,
    statusMessage = "Not Acceptable",
    contentType = AppTraceConstants.MIME_JSON,
    requestSizeBytes = 9400L,
    responseSizeBytes = 60L,
)

@Preview(name = "NetworkFeedCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun NetworkFeedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkFeedCard(
            log = previewNetworkLog,
            palette = LocalAppTracePalette.current,
            isSeen = false,
            onClick = {},
        )
    }
}

@Preview(name = "NetworkFeedCard — Cached Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun NetworkFeedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        NetworkFeedCard(
            log = previewNetworkLog.copy(
                method = "GET",
                statusCode = 200,
                durationMs = 0L,
                isCached = true,
                responseHeaders = mapOf(
                    "Cache-Control" to "public, max-age=300",
                    "Age" to "42",
                    "ETag" to "\"w/94f2a\"",
                ),
            ),
            palette = LocalAppTracePalette.current,
            isSeen = true,
            isExpanded = true,
            onToggleExpand = {},
            onClick = {},
        )
    }
}
