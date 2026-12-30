package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.components.CommonChunkedRawTextViewer
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.CommonJsonTreeLazyList
import com.apptrace.core.ui.components.buildJsonBodySummaryMeta
import com.apptrace.core.ui.components.isAllJsonContainersExpanded
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.components.toggleAllJsonContainersExpansion
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Rounded payload card using the exact same async JSON parser, virtualized [CommonJsonTreeLazyList],
 * and [CommonChunkedRawTextViewer] engine as Classic so large payloads never crash or stall.
 */
@Composable
fun SimpleJsonBodyCard(
    title: String,
    body: String?,
    palette: AppTracePalette,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
    isHydratingBody: Boolean = false,
) {
    val jsonState = rememberAsyncJsonState(raw = body)
    val parsedJson = jsonState.parsed
    val bodyKey = body?.length ?: 0
    val collapsedNodes = rememberSaveable(title, bodyKey, saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }
    val areAllExpanded = remember(key1 = parsedJson, key2 = collapsedNodes.toMap()) {
        if (parsedJson != null) {
            isAllJsonContainersExpanded(element = parsedJson, collapsedNodes = collapsedNodes)
        } else {
            false
        }
    }
    var rawVisibleCharCount by remember(key1 = title, key2 = bodyKey) {
        mutableIntStateOf(value = AppTraceConstants.RAW_BODY_INITIAL_VISIBLE_CHARS)
    }
    var rawPagination by remember(key1 = title, key2 = bodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    val summaryMeta = remember(key1 = bodyKey, key2 = parsedJson, key3 = jsonState.isLoading) {
        if (bodyKey <= 0) {
            null
        } else {
            buildJsonBodySummaryMeta(
                rawBodyLength = bodyKey,
                parsedJson = parsedJson,
                isLoading = jsonState.isLoading,
            )
        }
    }
    val canCopy = !isHydratingBody && !jsonState.isLoading && !body.isNullOrBlank()
    val copyText = jsonState.pretty ?: body.orEmpty()

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurfaceVariant,
                    )
                    if (summaryMeta != null) {
                        Text(
                            text = summaryMeta,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 2.dp),
                ) {
                    if (parsedJson != null) {
                        IconButton(
                            onClick = {
                                toggleAllJsonContainersExpansion(
                                    element = parsedJson,
                                    collapsedNodes = collapsedNodes,
                                )
                            },
                            enabled = canCopy,
                            modifier = Modifier.size(size = 32.dp),
                        ) {
                            Icon(
                                imageVector = if (areAllExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                contentDescription = stringResource(id = R.string.apptrace_simple_expand_all_cd),
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(size = 18.dp),
                            )
                        }
                    }
                    if (!body.isNullOrBlank()) {
                        IconButton(
                            onClick = { onCopy(copyText) },
                            enabled = canCopy,
                            modifier = Modifier.size(size = 32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(id = R.string.apptrace_simple_detail_copy_body_cd),
                                tint = if (canCopy) palette.onSurfaceVariant else palette.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(size = 16.dp),
                            )
                        }
                    }
                }
            }
            when {
                isHydratingBody && body.isNullOrBlank() -> CommonJsonShimmer(palette = palette)
                body.isNullOrBlank() -> Text(
                    text = stringResource(id = R.string.apptrace_simple_detail_no_body),
                    fontSize = 13.sp,
                    color = palette.onSurfaceVariant,
                )
                jsonState.isLoading -> CommonJsonShimmer(palette = palette)
                parsedJson != null -> CommonJsonTreeLazyList(
                    element = parsedJson,
                    collapsedNodes = collapsedNodes,
                    searchQuery = "",
                    palette = palette,
                    useMaxHeightCap = true,
                    autoPaginate = false,
                    enabled = canCopy,
                )
                else -> {
                    CommonChunkedRawTextViewer(
                        rawBodyLength = body.length,
                        displayText = copyText,
                        searchQuery = "",
                        rawVisibleCharCount = rawVisibleCharCount,
                        activeMatchIndex = 0,
                        matchNavNonce = 0,
                        fillAvailableHeight = false,
                        palette = palette,
                        onRawPaginationChange = { shown, total ->
                            rawPagination = shown to total
                        },
                    )
                    val (shown, total) = rawPagination
                    if (total > shown && total > 0) {
                        Text(
                            text = stringResource(
                                id = R.string.apptrace_payload_load_more_raw,
                                AppTraceFormat.bytes(size = shown.toLong()),
                                AppTraceFormat.bytes(size = total.toLong()),
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            modifier = Modifier
                                .clickable {
                                    rawVisibleCharCount += AppTraceConstants.RAW_BODY_INITIAL_VISIBLE_CHARS *
                                        AppTraceConstants.RAW_BODY_AUTO_PAGINATE_STEP_MULTIPLIER
                                }
                                .padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "SimpleJsonBodyCard — Light", showBackground = true, backgroundColor = 0xFFF8FAF9, widthDp = 390)
@Composable
private fun SimpleJsonBodyCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleJsonBodyCard(
            title = "Body (JSON)",
            body = "{\n  \"error\": \"gateway_timeout\",\n  \"retryable\": true\n}",
            palette = LocalAppTracePalette.current,
            onCopy = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleJsonBodyCard — Dark", showBackground = true, backgroundColor = 0xFF111414, widthDp = 390)
@Composable
private fun SimpleJsonBodyCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleJsonBodyCard(
            title = "Payload (JSON)",
            body = "{\n  \"order_id\": \"ord_44291\"\n}",
            palette = LocalAppTracePalette.current,
            onCopy = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
