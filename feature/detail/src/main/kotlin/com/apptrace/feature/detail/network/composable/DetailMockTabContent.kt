package com.apptrace.feature.detail.network.composable

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonFormatPillRow
import com.apptrace.core.ui.common.CommonPagedBodyEditor
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.components.detectMockBodyFormat
import com.apptrace.core.ui.components.formatMockBody
import com.apptrace.core.ui.components.formatMockBodyOnPaste
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.components.resolveMockBodyFormatSwitch
import com.apptrace.core.ui.model.MockBodyFormat
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Compact inline endpoint Mock editor tab matching `code copy 4.html` 1:1.
 * Save & Delete actions are rendered in the pinned bottom bar of [Network Detail Content].
 */
@Composable
fun DetailMockTabContent(
    log: NetworkLog,
    endpointPath: String,
    existingRule: MockRule?,
    endpointMocks: List<MockRule> = listOfNotNull(existingRule),
    palette: AppTracePalette,
    onDraftChanged: (rule: MockRule) -> Unit,
    onEnabledChanged: (enabled: Boolean) -> Unit = {},
    onToggleExisting: ((String) -> Unit)? = null,
    onRequestToggleRule: ((MockRule, Boolean) -> Unit)? = null,
    onEditRule: ((MockRule) -> Unit)? = null,
    onAddAnotherMock: (() -> Unit)? = null,
    isMockToggleDisabled: Boolean = false,
    fillAvailableHeight: Boolean = false,
    outerScrollState: ScrollState = rememberScrollState(),
    bodyScrollState: ScrollState = rememberScrollState(),
    bodyListState: LazyListState = rememberLazyListState(),
    onBodySectionActiveChanged: (active: Boolean) -> Unit = {},
    onLargeBodyChanged: (isLarge: Boolean) -> Unit = {},
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
) {
    val hasExistingMocks = endpointMocks.isNotEmpty()
    val anyExistingEnabled = endpointMocks.any { it.enabled }
    val ruleId = remember(key1 = existingRule?.id, key2 = endpointPath) {
        existingRule?.id ?: UUID.randomUUID().toString()
    }
    var enabled by remember(key1 = ruleId, key2 = existingRule?.enabled, key3 = hasExistingMocks) {
        mutableStateOf(value = hasExistingMocks && anyExistingEnabled)
    }
    LaunchedEffect(key1 = enabled, key2 = hasExistingMocks) {
        onEnabledChanged(!hasExistingMocks && enabled)
    }
    var statusText by remember(key1 = ruleId) {
        mutableStateOf(value = (existingRule?.statusCode ?: log.statusCode ?: 200).toString())
    }
    var delayText by remember(key1 = ruleId) {
        mutableStateOf(value = (existingRule?.delayMs ?: 0L).toString())
    }
    val isInlineEditorActive = !hasExistingMocks && enabled
    var activeSection by remember(key1 = log.id) { mutableIntStateOf(value = 0) }
    val initialRawBody = remember(key1 = ruleId) {
        existingRule?.responseBody
            ?: (if (isInlineEditorActive) log.responseBody?.takeIf { it.isNotBlank() } else null)
            ?: "{}"
    }
    val initialDetectedFormat = remember(key1 = ruleId) {
        if (existingRule?.responseBodyBase64 == true) {
            MockBodyFormat.BASE64
        } else {
            detectMockBodyFormat(raw = initialRawBody)
        }
    }
    var bodyFormat by remember(key1 = ruleId) {
        mutableStateOf(value = initialDetectedFormat)
    }
    var bodyText by remember(key1 = ruleId) {
        val formatted = if (initialRawBody.length <= AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS) {
            formatMockBody(raw = initialRawBody, format = initialDetectedFormat)
        } else {
            initialRawBody
        }
        mutableStateOf(value = formatted)
    }
    var lastJsonBody by remember(key1 = ruleId) {
        mutableStateOf(value = if (initialDetectedFormat == MockBodyFormat.JSON) bodyText else "")
    }
    var lastNonEmptyStatus by remember(key1 = ruleId) {
        mutableStateOf(value = statusText.takeIf { it != "204" } ?: "200")
    }
    // Prefill with the lazily hydrated response body only when the inline editor is actually active.
    LaunchedEffect(key1 = ruleId, key2 = log.responseBody?.length, key3 = isInlineEditorActive) {
        if (!isInlineEditorActive || existingRule != null) return@LaunchedEffect
        val hydrated = log.responseBody?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (bodyText.isBlank() || bodyText == "{}") {
            val detected = detectMockBodyFormat(raw = hydrated)
            val formatted = if (hydrated.length <= AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS) {
                withContext(context = Dispatchers.Default) {
                    formatMockBody(raw = hydrated, format = detected)
                }
            } else {
                hydrated
            }
            bodyFormat = detected
            bodyText = formatted
            if (detected == MockBodyFormat.JSON) {
                lastJsonBody = formatted
            }
        }
    }
    val isLargeMockBody = bodyText.length > AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS
    val isBodySectionActive = isInlineEditorActive && activeSection == 2
    LaunchedEffect(key1 = isBodySectionActive) {
        onBodySectionActiveChanged(isBodySectionActive)
    }
    LaunchedEffect(key1 = isLargeMockBody) {
        onLargeBodyChanged(isLargeMockBody)
    }
    val mockJsonState = rememberAsyncJsonState(
        raw = if (isInlineEditorActive && bodyFormat == MockBodyFormat.JSON) bodyText else null,
    )
    val parsedBodyJson = mockJsonState.parsed
    val headerRows = remember(key1 = ruleId) {
        val initial = existingRule?.responseHeaders?.entries?.map { it.key to it.value }
            ?: listOf(
                "Content-Type" to (log.contentType ?: AppTraceConstants.MIME_JSON),
                "X-AppTrace-Mock" to "true",
            )
        mutableStateListOf<Pair<String, String>>().apply { addAll(elements = initial) }
    }

    val headersSnapshot = headerRows.toList()
    LaunchedEffect(
        ruleId,
        isInlineEditorActive,
        enabled,
        statusText,
        delayText,
        bodyFormat,
        bodyText,
        headersSnapshot,
    ) {
        if (!isInlineEditorActive) return@LaunchedEffect
        val headersMap = headersSnapshot
            .filter { (k, _) -> k.isNotBlank() }
            .associate { (k, v) -> k.trim() to v.trim() }
        onDraftChanged(
            MockRule(
                id = ruleId,
                method = log.method,
                pathPattern = endpointPath,
                statusCode = statusText.toIntOrNull() ?: 200,
                delayMs = delayText.toLongOrNull() ?: 0L,
                responseBody = if (bodyFormat == MockBodyFormat.BASE64) {
                    bodyText.trim()
                } else {
                    bodyText.ifBlank { "{}" }
                },
                responseHeaders = headersMap,
                enabled = enabled,
                multipartFieldPattern = existingRule?.multipartFieldPattern,
                multipartFilenamePattern = existingRule?.multipartFilenamePattern,
                multipartContentTypePattern = existingRule?.multipartContentTypePattern,
                responseBodyBase64 = bodyFormat == MockBodyFormat.BASE64,
            ),
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(
                other = if (fillAvailableHeight) {
                    Modifier.verticalScroll(state = outerScrollState)
                } else {
                    Modifier
                },
            ),
    ) {
        // Enable toggle row
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_detail_mock_this_endpoint),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = if (isMockToggleDisabled) {
                            stringResource(id = R.string.apptrace_detail_mock_loading_response)
                        } else if (endpointMocks.isEmpty()) {
                            stringResource(id = R.string.apptrace_detail_mock_this_subtitle)
                        } else {
                            val active = endpointMocks.count { it.enabled }
                            stringResource(id = R.string.apptrace_detail_mock_active_count, active, endpointMocks.size)
                        },
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = if (hasExistingMocks) anyExistingEnabled else enabled,
                    enabled = !isMockToggleDisabled,
                    onCheckedChange = { checked ->
                        if (hasExistingMocks) {
                            val target = if (checked) {
                                endpointMocks.firstOrNull { !it.enabled } ?: endpointMocks.first()
                            } else {
                                endpointMocks.firstOrNull { it.enabled } ?: endpointMocks.first()
                            }
                            if (onRequestToggleRule != null) {
                                onRequestToggleRule(target, checked)
                            } else {
                                onToggleExisting?.invoke(target.id)
                            }
                        } else {
                            enabled = checked
                        }
                    },
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
        }

        // Saved mocks list for this endpoint (supports multiple mocks, 1 active at a time)
        if (endpointMocks.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_detail_mocks_for_endpoint, endpointMocks.size),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurfaceVariant,
                    )
                    if (onAddAnotherMock != null) {
                        val addMockColor = if (isMockToggleDisabled) {
                            palette.onSurfaceVariant.copy(alpha = 0.4f)
                        } else {
                            palette.primary
                        }
                        TextButton(
                            onClick = onAddAnotherMock,
                            enabled = !isMockToggleDisabled,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = addMockColor,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 14.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_detail_new_mock),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = addMockColor,
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    endpointMocks.forEach { rule ->
                        val isCardActive = rule.enabled && !isMockToggleDisabled
                        val statusColor = when {
                            isMockToggleDisabled -> palette.onSurfaceVariant.copy(alpha = 0.5f)
                            !rule.enabled -> palette.onSurfaceVariant
                            rule.statusCode in 200..299 -> palette.success
                            rule.statusCode in 400..499 -> palette.warning
                            rule.statusCode >= 500 -> palette.error
                            else -> palette.onSurfaceVariant
                        }
                        val primaryTextColor = if (isMockToggleDisabled) {
                            palette.onSurfaceVariant.copy(alpha = 0.6f)
                        } else {
                            palette.onSurface
                        }
                        val secondaryTextColor = if (isMockToggleDisabled) {
                            palette.onSurfaceVariant.copy(alpha = 0.5f)
                        } else {
                            palette.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = if (isCardActive) palette.surface else palette.surfaceContainerLow,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isCardActive) {
                                    palette.primary.copy(alpha = 0.5f)
                                } else {
                                    palette.outlineVariant.copy(alpha = 0.6f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isMockToggleDisabled && onEditRule != null) {
                                    onEditRule?.invoke(rule)
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = rule.statusCode.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.width(width = 36.dp),
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(
                                        text = "${rule.method} ${rule.pathPattern}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(
                                            id = R.string.apptrace_detail_mock_meta,
                                            rule.delayMs,
                                            AppTraceFormat.bytes(size = rule.responseBody.length.toLong()),
                                            stringResource(
                                                id = if (rule.enabled) R.string.apptrace_active else R.string.apptrace_paused,
                                            ),
                                        ),
                                        fontSize = 11.sp,
                                        color = secondaryTextColor,
                                    )
                                }
                                Switch(
                                    checked = rule.enabled,
                                    enabled = !isMockToggleDisabled,
                                    onCheckedChange = { wantEnabled ->
                                        if (onRequestToggleRule != null) {
                                            onRequestToggleRule(rule, wantEnabled)
                                        } else {
                                            onToggleExisting?.invoke(rule.id)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Inline prefilled editor shown only when NO mocks exist yet and the switch is enabled
        AnimatedVisibility(
            visible = !hasExistingMocks && enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val sectionLabels = listOf(
                    stringResource(id = R.string.apptrace_detail_match),
                    stringResource(id = R.string.apptrace_curl_response_headers_tab),
                    stringResource(id = R.string.apptrace_curl_response_body_tab),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    sectionLabels.forEachIndexed { idx, label ->
                        val selected = activeSection == idx
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = if (selected) palette.primary else palette.surfaceContainerLow,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) palette.primary else palette.outlineVariant,
                            ),
                            modifier = Modifier
                                .clip(shape = RoundedCornerShape(size = 8.dp))
                                .clickable { activeSection = idx },
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                if (activeSection == 0) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Matched Path
                        Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                            Text(
                                text = stringResource(id = R.string.apptrace_detail_matched_path),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurfaceVariant,
                            )
                            Text(
                                text = "${log.method} $endpointPath",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                            )
                        }

                        // Compact Status Code & Delay row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonTextField(
                                value = statusText,
                                onValueChange = {
                                    statusText = it.filter { ch -> ch.isDigit() }.take(n = 3)
                                },
                                label = stringResource(id = R.string.apptrace_detail_http_status),
                                placeholder = AppTraceConstants.DEFAULT_MOCK_STATUS_TEXT,
                                palette = palette,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(weight = 1f),
                            )
                            CommonTextField(
                                value = delayText,
                                onValueChange = {
                                    delayText = it.filter { ch -> ch.isDigit() }.take(n = 6)
                                },
                                label = stringResource(id = R.string.apptrace_field_delay_ms),
                                placeholder = AppTraceConstants.DEFAULT_MOCK_DELAY_TEXT,
                                palette = palette,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                    }
                }

                if (activeSection == 1) {
                    // Compact Editable Response Headers
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_detail_mock_headers),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { headerRows.add("" to "") }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(size = 16.dp),
                                )
                                Text(
                                    text = stringResource(id = R.string.apptrace_add_header),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                            headerRows.forEachIndexed { index, pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(intrinsicSize = IntrinsicSize.Min),
                                ) {
                                    CommonTextField(
                                        value = pair.first,
                                        onValueChange = { headerRows[index] = it to pair.second },
                                        placeholder = stringResource(id = R.string.apptrace_header_name_hint),
                                        palette = palette,
                                        singleLine = false,
                                        modifier = Modifier
                                            .weight(weight = 1f)
                                            .fillMaxHeight(),
                                    )
                                    CommonTextField(
                                        value = pair.second,
                                        onValueChange = { headerRows[index] = pair.first to it },
                                        placeholder = stringResource(id = R.string.apptrace_value_hint),
                                        palette = palette,
                                        singleLine = false,
                                        modifier = Modifier
                                            .weight(weight = 1f)
                                            .fillMaxHeight(),
                                    )
                                    IconButton(
                                        onClick = { headerRows.removeAt(index = index) },
                                        modifier = Modifier.size(size = 28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(id = R.string.apptrace_remove_header),
                                            tint = palette.onSurfaceVariant,
                                            modifier = Modifier.size(size = 16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeSection == 2) {
                    val formattedBody = remember(key1 = bodyText, key2 = bodyFormat) {
                        if (
                            bodyFormat != MockBodyFormat.EMPTY &&
                            bodyText.isNotBlank() &&
                            bodyText.length <= AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS
                        ) {
                            formatMockBody(raw = bodyText, format = bodyFormat)
                                .takeIf { it != bodyText }
                        } else {
                            null
                        }
                    }
                    val bodyPlaceholder = stringResource(
                        id = when (bodyFormat) {
                            MockBodyFormat.JSON -> R.string.apptrace_mock_body_hint_json
                            MockBodyFormat.TEXT -> R.string.apptrace_mock_body_hint_text
                            MockBodyFormat.XML -> R.string.apptrace_mock_body_hint_xml
                            MockBodyFormat.HTML -> R.string.apptrace_mock_body_hint_html
                            MockBodyFormat.BASE64 -> R.string.apptrace_mock_body_hint_base64
                            MockBodyFormat.EMPTY -> R.string.apptrace_mock_body_hint_empty
                        },
                    )
                    val isJsonReady = bodyFormat != MockBodyFormat.JSON ||
                        (parsedBodyJson != null && !isLargeMockBody)

                    // Editable Mock Body (scrollable inside the scrollable mock tab content)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = bodyFormat.mimeType.ifEmpty {
                                    stringResource(id = R.string.apptrace_no_content)
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            if (bodyFormat != MockBodyFormat.EMPTY && isJsonReady) {
                                val canFormat = formattedBody != null
                                Text(
                                    text = stringResource(id = R.string.apptrace_format),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canFormat) {
                                        palette.primary
                                    } else {
                                        palette.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier
                                        .clip(shape = RoundedCornerShape(size = 6.dp))
                                        .clickable(enabled = canFormat) {
                                            if (formattedBody != null) {
                                                bodyText = formattedBody
                                                if (bodyFormat == MockBodyFormat.JSON) {
                                                    lastJsonBody = formattedBody
                                                }
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        CommonFormatPillRow(
                            items = MockBodyFormat.entries,
                            selected = bodyFormat,
                            labelOf = { it.label },
                            palette = palette,
                            onSelect = { fmt ->
                                val result = resolveMockBodyFormatSwitch(
                                    previousFormat = bodyFormat,
                                    targetFormat = fmt,
                                    currentBody = bodyText,
                                    currentStatus = statusText,
                                    lastJsonBody = lastJsonBody,
                                    lastNonEmptyStatus = lastNonEmptyStatus,
                                )
                                bodyFormat = result.format
                                bodyText = result.body
                                statusText = result.status
                                lastJsonBody = result.lastJsonBody
                                lastNonEmptyStatus = result.lastNonEmptyStatus
                            },
                        )

                        CommonPagedBodyEditor(
                            value = bodyText,
                            onValueChange = { incoming ->
                                val activeFormat = if (bodyFormat == MockBodyFormat.EMPTY && incoming.isNotEmpty()) {
                                    MockBodyFormat.TEXT.also { bodyFormat = it }
                                } else {
                                    bodyFormat
                                }
                                val formatted = formatMockBodyOnPaste(
                                    previous = bodyText,
                                    updated = incoming,
                                    format = activeFormat,
                                )
                                bodyText = formatted
                                if (activeFormat == MockBodyFormat.JSON && formatted.isNotBlank()) {
                                    lastJsonBody = formatted
                                }
                            },
                            palette = palette,
                            scrollState = bodyScrollState,
                            listState = bodyListState,
                            showScrollbar = true,
                            placeholder = bodyPlaceholder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(height = 360.dp),
                        )
                    }
                }
            }
        }
    }
}

private val previewMockLog = NetworkLog(
    id = "mock-preview-1",
    method = "POST",
    url = "https://apigw.example.com/oauth2/token",
    requestTimeMillis = 1_797_901_700_000L,
    statusCode = 200,
    contentType = AppTraceConstants.MIME_JSON,
    responseBody = """{"status":true,"token_type":"Bearer","expires_in":3600}""",
)

@Preview(name = "Mock — New Rule (Light)", showBackground = true, widthDp = 390, heightDp = 560)
@Composable
private fun DetailMockNewRuleLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog,
                endpointPath = "/oauth2/token",
                existingRule = null,
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
            )
        }
    }
}

@Preview(name = "Mock — Existing Rule (Dark)", showBackground = true, widthDp = 390, heightDp = 560)
@Composable
private fun DetailMockExistingRuleDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog,
                endpointPath = "/oauth2/token",
                existingRule = MockRule(
                    id = "r1",
                    method = "POST",
                    pathPattern = "/oauth2/token",
                    statusCode = 406,
                    delayMs = 150L,
                    responseBody = """{"status":false,"message":"Mocked"}""",
                ),
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
                onToggleExisting = {},
            )
        }
    }
}

@Preview(
    name = "Mock — Empty Body & No Headers (Light)",
    showBackground = true,
    widthDp = 390,
    heightDp = 520
)
@Composable
private fun DetailMockEmptyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog.copy(responseBody = null),
                endpointPath = "/session",
                existingRule = MockRule(
                    id = "r-empty",
                    method = "DELETE",
                    pathPattern = "/session",
                    statusCode = 204,
                    delayMs = 0L,
                    responseBody = "",
                    responseHeaders = emptyMap(),
                    enabled = false,
                ),
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
                onToggleExisting = {},
            )
        }
    }
}

@Preview(
    name = "Mock — Large JSON Response (Dark)",
    showBackground = true,
    widthDp = 390,
    heightDp = 620
)
@Composable
private fun DetailMockLargeJsonDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog.copy(
                    responseBody = """{"status":true,"totalCount":3,"items":[{"id":"POQ-1","name":"4G Unlimited","price":499},{"id":"POQ-2","name":"Voice Combo","price":149},{"id":"POQ-3","name":"Roaming Pack","price":999}]}""",
                ),
                endpointPath = "/catalog",
                existingRule = null,
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
            )
        }
    }
}
