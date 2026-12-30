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
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleEndpointGroup
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData

/**
 * Collapsible endpoint group card matching Stitch AppTrace Simple "Grouped Feed".
 */
@Composable
fun SimpleEndpointGroupCard(
    group: SimpleEndpointGroup,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onInspectNetwork: (NetworkLog) -> Unit,
    onOpenEvent: (TraceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeBg = when {
        group.hasError -> palette.errorSoft
        group.isEventGroup -> palette.surfaceContainerLow
        else -> palette.primaryTint
    }
    val badgeFg = when {
        group.hasError -> palette.onErrorSoft
        group.isEventGroup -> palette.onSurfaceVariant
        else -> palette.onPrimaryTint
    }

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(size = 36.dp)
                        .clip(shape = CircleShape)
                        .background(color = badgeBg),
                ) {
                    Text(
                        text = group.items.size.toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = badgeFg,
                    )
                }

                Column(modifier = Modifier.weight(weight = 1f)) {
                    Text(
                        text = group.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = if (group.isEventGroup) FontFamily.Default else FontFamily.Monospace,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (group.subtitle.isNotBlank()) {
                        Text(
                            text = group.subtitle,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 20.dp),
                )
            }

            if (expanded) {
                group.items.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = palette.outlineVariant,
                            thickness = 1.dp,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    when (item) {
                        is UnifiedFeedItem.Network -> {
                            val log = item.log
                            val statusText = listOfNotNull(
                                log.statusCode?.toString(),
                                log.statusMessage?.takeIf { it.isNotBlank() },
                            ).joinToString(separator = " ").ifBlank { log.error ?: "—" }
                            val isErr = log.isClientError || log.isServerOrNetworkError
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectNetwork(log) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "${log.method} · $statusText",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isErr) palette.error else palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(weight = 1f),
                                )
                                Text(
                                    text = SimpleFormatters.formatDurationCompact(durationMs = log.durationMs),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }

                        is UnifiedFeedItem.Event -> {
                            val ev = item.event
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenEvent(ev) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = ev.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(weight = 1f),
                                )
                                Text(
                                    text = ev.meta,
                                    fontSize = 12.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "SimpleEndpointGroupCard — Light", showBackground = true)
@Composable
private fun SimpleEndpointGroupCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleEndpointGroupCard(
            group = SimpleEndpointGroup(
                key = "net:POST:/v2/payments/confirm",
                title = "/v2/payments/confirm",
                subtitle = "api.shop.io",
                items = listOf(UnifiedFeedItem.Network(log = SimplePreviewData.timeoutLog)),
                hasError = true,
                isEventGroup = false,
            ),
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onInspectNetwork = {},
            onOpenEvent = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleEndpointGroupCard — Dark", showBackground = true)
@Composable
private fun SimpleEndpointGroupCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleEndpointGroupCard(
            group = SimpleEndpointGroup(
                key = "net:GET:/v2/user/profile",
                title = "/v2/user/profile",
                subtitle = "api.shop.io",
                items = listOf(UnifiedFeedItem.Network(log = SimplePreviewData.okLog)),
                hasError = false,
                isEventGroup = false,
            ),
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onInspectNetwork = {},
            onOpenEvent = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
