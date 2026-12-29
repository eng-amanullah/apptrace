package com.apptrace.feature.curl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.network.CurlParser
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.StoredCurlRequest

/**
 * Expandable/Collapsible Saved cURL item matching Stitch design specifications:
 * - Collapsed: Method badge, endpoint path, host/headers summary, time, expand_more chevron.
 * - Expanded: Border highlight, monospace code box with copy button, Load and Delete action buttons.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CurlHistoryItem(
    item: StoredCurlRequest,
    palette: AppTracePalette,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onLoad: ((StoredCurlRequest) -> Unit)? = null,
    onDelete: ((StoredCurlRequest) -> Unit)? = null,
    onCopy: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val parsed = remember(key1 = item.command) { CurlParser.parse(raw = item.command) }
    val method = parsed?.method ?: "cURL"
    val path = parsed?.url?.let {
        runCatching {
            val u = java.net.URI(it)
            u.path.ifBlank { "/" }
        }.getOrDefault(it)
    } ?: item.command.take(28)
    val host = parsed?.url?.let {
        runCatching { java.net.URI(it).host }.getOrDefault("")
    }.orEmpty()
    val headerCount = parsed?.headers?.size ?: 0
    val bodySummary = when {
        parsed?.body?.startsWith("{") == true -> "JSON body"
        parsed?.body?.contains("=") == true -> "Form body"
        !parsed?.body.isNullOrBlank() -> "Text body"
        else -> "No body"
    }
    val subtitleText = listOfNotNull(
        host.ifEmpty { null },
        "$headerCount header${if (headerCount == 1) "" else "s"}",
        bodySummary,
    ).joinToString(separator = " • ")

    val isGet = method.equals(other = "GET", ignoreCase = true)
    val methodBg = if (isGet) palette.success.copy(alpha = 0.15f) else palette.primary.copy(alpha = 0.15f)
    val methodFg = if (isGet) palette.success else palette.primary
    val borderColor = when {
        isSelected -> palette.primary
        isExpanded -> palette.primary.copy(alpha = 0.5f)
        else -> palette.outlineVariant.copy(alpha = 0.6f)
    }

    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = if (isSelected) palette.primary.copy(alpha = 0.10f) else palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            isExpanded = !isExpanded
                            onClick()
                        },
                        onLongClick = onLongClick,
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(size = 4.dp),
                            color = methodBg,
                        ) {
                            Text(
                                text = method,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = methodFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = path,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = subtitleText,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                ) {
                    if (item.updatedAtMillis > 0L) {
                        Text(
                            text = AppTraceFormat.time(epochMillis = item.updatedAtMillis),
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = if (isExpanded) palette.primary else palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))

                    // cURL Command Box with Copy Button
                    Surface(
                        shape = RoundedCornerShape(size = 6.dp),
                        color = palette.background,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(all = 10.dp),
                        ) {
                            Text(
                                text = item.command,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 32.dp),
                            )
                            IconButton(
                                onClick = { onCopy?.invoke(item.command) },
                                modifier = Modifier
                                    .align(alignment = Alignment.TopEnd)
                                    .size(size = 28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy cURL",
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(size = 15.dp),
                                )
                            }
                        }
                    }

                    // Action Buttons: Load & Delete
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = { onLoad?.invoke(item) },
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 16.dp),
                            )
                            Text(text = "Load", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onDelete?.invoke(item) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = palette.error,
                            ),
                            border = BorderStroke(width = 1.dp, color = palette.error.copy(alpha = 0.4f)),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 16.dp),
                            )
                            Text(text = "Delete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "CurlHistoryItem — Collapsed Light", showBackground = true, widthDp = 360)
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

@Preview(name = "CurlHistoryItem — Expanded Dark", showBackground = true, widthDp = 360)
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
            onClick = {},
            onLongClick = {},
        )
    }
}
