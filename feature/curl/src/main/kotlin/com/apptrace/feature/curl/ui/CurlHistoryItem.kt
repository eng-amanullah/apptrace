package com.apptrace.feature.curl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.network.CurlParser
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonRowBadge
import com.apptrace.core.ui.common.CommonStripIconButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.StoredCurlRequest
import java.net.URI

/** Unit bucket for compact relative timestamps shown on saved cURL rows. */
internal enum class CurlAgeUnit { SECONDS, MINUTES, HOURS, DAYS }

/** Formats elapsed time since [timestampMillis] relative to [nowMillis] into a value and unit. */
internal fun formatCurlRelativeAge(
    timestampMillis: Long,
    nowMillis: Long,
): Pair<Int, CurlAgeUnit> {
    val diffSeconds = ((nowMillis - timestampMillis) / 1_000L).coerceAtLeast(minimumValue = 0L)
    return when {
        diffSeconds < 60L -> diffSeconds.toInt() to CurlAgeUnit.SECONDS
        diffSeconds < 3_600L -> (diffSeconds / 60L).toInt() to CurlAgeUnit.MINUTES
        diffSeconds < 86_400L -> (diffSeconds / 3_600L).toInt() to CurlAgeUnit.HOURS
        else -> (diffSeconds / 86_400L).toInt() to CurlAgeUnit.DAYS
    }
}

/**
 * Edge-to-edge flat saved cURL row matching the Activity Feed row design:
 * method badge, endpoint title, protocol + host + metadata line, relative age + chevron,
 * and an expandable inline command preview with Copy, Load, and Delete actions.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CurlHistoryItem(
    item: StoredCurlRequest,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isExpanded: Boolean = false,
    showBottomDivider: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onLoad: ((StoredCurlRequest) -> Unit)? = null,
    onDelete: ((StoredCurlRequest) -> Unit)? = null,
    onCopy: ((String) -> Unit)? = null,
) {
    val parsed = remember(key1 = item.command) { CurlParser.parse(raw = item.command) }
    val method = parsed?.method ?: "cURL"
    val parsedUri = remember(key1 = parsed?.url) {
        parsed?.url?.let { raw -> runCatching { URI(raw) }.getOrNull() }
    }
    val path = parsedUri?.path?.ifBlank { "/" } ?: parsed?.url ?: item.command.take(40)
    val host = parsedUri?.host.orEmpty()
    val isHttps = parsedUri?.scheme.equals(other = "https", ignoreCase = true)
    val headerCount = parsed?.headers?.size ?: 0
    val headerSummary = if (headerCount == 1) {
        stringResource(id = R.string.apptrace_curl_header_count_one)
    } else {
        stringResource(id = R.string.apptrace_curl_header_count_many, headerCount)
    }
    val trimmedBody = parsed?.body?.trim()
    val bodySummary = stringResource(
        id = when {
            trimmedBody?.startsWith("{") == true || trimmedBody?.startsWith("[") == true -> R.string.apptrace_curl_body_json
            trimmedBody?.contains("=") == true -> R.string.apptrace_curl_body_form
            !trimmedBody.isNullOrBlank() -> R.string.apptrace_curl_body_text
            else -> R.string.apptrace_curl_body_none
        },
    )
    val metaLine = "$headerSummary • $bodySummary"

    val isGet = method.equals(other = "GET", ignoreCase = true)
    val methodBg = if (isGet) palette.successSoft else palette.primary.copy(alpha = if (palette.isDark) 0.20f else 0.12f)
    val methodFg = if (isGet) palette.success else palette.primary
    val rowBackground = when {
        isSelected -> palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
        isExpanded -> palette.primary.copy(alpha = if (palette.isDark) 0.08f else 0.04f)
        else -> palette.surface
    }
    val accentColor = palette.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = rowBackground)
            .drawWithContent {
                drawContent()
                if (isExpanded || isSelected) {
                    drawRect(
                        color = accentColor,
                        topLeft = Offset.Zero,
                        size = Size(width = 2.dp.toPx(), height = size.height),
                    )
                }
            },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            CommonRowBadge(
                label = method,
                textColor = methodFg,
                backgroundColor = methodBg,
                modifier = Modifier.padding(top = 2.dp),
            )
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
                        text = path,
                        color = palette.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(
                            id = if (isExpanded) {
                                R.string.apptrace_studio_collapse
                            } else {
                                R.string.apptrace_studio_expand
                            },
                        ),
                        tint = if (isExpanded) palette.primary else palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }

                if (host.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = stringResource(
                                id = if (isHttps) R.string.apptrace_protocol_https else R.string.apptrace_protocol_http,
                            ),
                            tint = if (isHttps) palette.info else palette.warning,
                            modifier = Modifier.size(size = 14.dp),
                        )
                        Text(
                            text = host,
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Text(
                        text = metaLine,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.weight(weight = 1f),
                    )
                    if (item.updatedAtMillis > 0L) {
                        val (ageValue, ageUnit) = remember(key1 = item.updatedAtMillis) {
                            formatCurlRelativeAge(
                                timestampMillis = item.updatedAtMillis,
                                nowMillis = System.currentTimeMillis(),
                            )
                        }
                        val ageText = when (ageUnit) {
                            CurlAgeUnit.SECONDS -> stringResource(id = R.string.apptrace_simple_time_ago_sec, ageValue)
                            CurlAgeUnit.MINUTES -> stringResource(id = R.string.apptrace_simple_time_ago_min, ageValue)
                            CurlAgeUnit.HOURS -> stringResource(id = R.string.apptrace_simple_time_ago_hour, ageValue)
                            CurlAgeUnit.DAYS -> stringResource(id = R.string.apptrace_simple_time_ago_day, ageValue)
                        }
                        Text(
                            text = ageText,
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                                fontFeatureSettings = "tnum",
                            ),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 12.dp),
                    ) {
                        Text(
                            text = item.command,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 36.dp),
                        )

                        CommonStripIconButton(
                            modifier = Modifier
                                .align(alignment = Alignment.TopEnd),
                            icon = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(id = R.string.apptrace_curl_copy),
                            active = true,
                            palette = palette,
                            onClick = { onCopy?.invoke(item.command) },
                        )

                        /*Surface(
                            shape = RoundedCornerShape(size = 6.dp),
                            color = palette.surfaceContainer,
                            modifier = Modifier
                                .align(alignment = Alignment.TopEnd)
                                .size(size = 28.dp),
                        ) {
                            IconButton(
                                onClick = { onCopy?.invoke(item.command) },
                                modifier = Modifier.size(size = 28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(id = R.string.apptrace_curl_copy),
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(size = 15.dp),
                                )
                            }
                        }*/
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = { onLoad?.invoke(item) },
                        shape = RoundedCornerShape(size = 8.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(size = 18.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.apptrace_curl_load),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    OutlinedButton(
                        onClick = { onDelete?.invoke(item) },
                        shape = RoundedCornerShape(size = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.errorSoft,
                            contentColor = palette.error,
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = palette.error.copy(alpha = 0.4f),
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = palette.error,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(size = 18.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.apptrace_curl_delete),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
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

@Preview(name = "CurlHistoryItem — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun CurlHistoryItemCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlHistoryItem(
            item = StoredCurlRequest(
                id = 1,
                command = "curl -X POST https://api.example.com/demo/full-200 -H 'Authorization: Bearer token' -d '{\"deviceId\":\"c8a91f02\"}'",
                state = "executed",
                updatedAtMillis = System.currentTimeMillis() - 120_000L,
            ),
            palette = LocalAppTracePalette.current,
            onClick = {},
            onLongClick = {},
        )
    }
}

@Preview(name = "CurlHistoryItem — Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun CurlHistoryItemExpandedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CurlHistoryItem(
            item = StoredCurlRequest(
                id = 2,
                command = "curl -X POST https://auth.example.com/authorization-server/oauth2/token -H 'Content-Type: application/x-www-form-urlencoded' -d 'grant_type=refresh_token'",
                state = "executed",
                updatedAtMillis = System.currentTimeMillis() - 3_600_000L,
            ),
            palette = LocalAppTracePalette.current,
            isExpanded = true,
            onClick = {},
            onLongClick = {},
        )
    }
}
