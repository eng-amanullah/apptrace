package com.apptrace.feature.curl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.util.CurlResponseFormatter

/**
 * Live execution response card for the cURL Runner tab with Body/Headers tabs and feed shortcut.
 */
@Composable
internal fun CurlResponseCard(
    result: NetworkReplayResult,
    palette: AppTracePalette,
    onCopyResponse: (String) -> Unit,
    onViewFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember(key1 = result) { mutableIntStateOf(value = 0) }
    val formattedBody = remember(key1 = result.responseBody) {
        CurlResponseFormatter.formatBody(raw = result.responseBody)
    }
    val statusCode = result.statusCode
    val isFailed = result.error != null || (statusCode != null && statusCode >= 400)
    val isWarning = statusCode != null && statusCode in 400..499
    val badgeBg = when {
        result.error != null || (statusCode != null && statusCode >= 500) -> palette.errorSoft
        isWarning -> palette.warningSoft
        statusCode != null && statusCode in 200..299 -> palette.successSoft
        else -> palette.infoSoft
    }
    val badgeFg = when {
        result.error != null || (statusCode != null && statusCode >= 500) -> palette.error
        isWarning -> palette.warning
        statusCode != null && statusCode in 200..299 -> palette.success
        else -> palette.info
    }
    val statusText = when {
        result.error != null -> stringResource(id = R.string.apptrace_curl_request_failed)
        statusCode != null -> "$statusCode ${result.statusMessage.ifBlank { "OK" }}"
        else -> "Done"
    }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
    val tabs = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_curl_response_body_tab)),
        CommonTabItem(
            label = stringResource(id = R.string.apptrace_curl_response_headers_tab),
            count = result.responseHeaders.size,
        ),
    )

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isFailed) palette.error.copy(alpha = 0.45f) else palette.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header: status pill, duration & byte size, copy action
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(size = 6.dp),
                        color = badgeBg,
                    ) {
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = badgeFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = if (result.responseBytes > 0L) {
                            "${result.durationMs} ms • ${AppTraceFormat.bytes(size = result.responseBytes)}"
                        } else {
                            "${result.durationMs} ms"
                        },
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                val copyText = remember(key1 = result, key2 = selectedTab) {
                    CurlResponseFormatter.toCopyTextForTab(result = result, tabIndex = selectedTab)
                }
                IconButton(
                    onClick = { onCopyResponse(copyText) },
                    enabled = copyText.isNotBlank(),
                    modifier = Modifier.size(size = 32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(id = R.string.apptrace_curl_response_copy),
                        tint = palette.onSurfaceVariant.copy(alpha = if (copyText.isNotBlank()) 1f else 0.4f),
                        modifier = Modifier.size(size = 16.dp),
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = dividerColor)

            if (result.error != null) {
                Text(
                    text = result.error.orEmpty(),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 12.dp),
                )
            } else {
                CommonTabBar(
                    tabs = tabs,
                    selectedIndex = selectedTab,
                    palette = palette,
                    onTabSelected = { selectedTab = it },
                )

                if (selectedTab == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(color = palette.background)
                            .heightIn(max = 260.dp)
                            .verticalScroll(state = rememberScrollState())
                            .padding(all = 12.dp),
                    ) {
                        if (formattedBody.isBlank()) {
                            Text(
                                text = stringResource(id = R.string.apptrace_curl_response_empty_body),
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                        } else {
                            SelectionContainer {
                                Text(
                                    text = formattedBody,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = palette.onSurface,
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(color = palette.background)
                            .heightIn(max = 260.dp)
                            .verticalScroll(state = rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        if (result.responseHeaders.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.apptrace_curl_response_empty_headers),
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        } else {
                            val entries = result.responseHeaders.entries.toList()
                            entries.forEachIndexed { index, (name, value) ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                ) {
                                    Text(
                                        text = name,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onSurfaceVariant,
                                        modifier = Modifier.weight(weight = 0.4f),
                                    )
                                    SelectionContainer(
                                        modifier = Modifier.weight(weight = 0.6f),
                                    ) {
                                        Text(
                                            text = value,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = palette.onSurface,
                                        )
                                    }
                                }
                                if (index < entries.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = dividerColor)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = dividerColor)

            // Footer: logged notice + shortcut to Activity Feed
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_curl_logged_to_feed),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                TextButton(onClick = onViewFeed) {
                    Text(
                        text = stringResource(id = R.string.apptrace_curl_view_feed),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }
}

private val previewSuccessResult = NetworkReplayResult(
    statusCode = 200,
    statusMessage = "OK",
    durationMs = 142L,
    responseHeaders = mapOf(
        "Content-Type" to "application/json",
        "Cache-Control" to "no-store",
    ),
    responseBody = """{"status":"ok","user":{"id":"u_42","role":"admin"}}""",
    responseBytes = 51L,
)

private val previewErrorResult = NetworkReplayResult(
    statusCode = 500,
    statusMessage = "Internal Server Error",
    durationMs = 89L,
    responseHeaders = mapOf("Content-Type" to "application/json"),
    responseBody = """{"error":"upstream timeout"}""",
    responseBytes = 28L,
)

@Preview(name = "CurlResponseCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun CurlResponseCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Box(modifier = Modifier.padding(all = 16.dp)) {
            CurlResponseCard(
                result = previewSuccessResult,
                palette = LocalAppTracePalette.current,
                onCopyResponse = {},
                onViewFeed = {},
            )
        }
    }
}

@Preview(name = "CurlResponseCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun CurlResponseCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Box(modifier = Modifier.padding(all = 16.dp)) {
            CurlResponseCard(
                result = previewErrorResult,
                palette = LocalAppTracePalette.current,
                onCopyResponse = {},
                onViewFeed = {},
            )
        }
    }
}
