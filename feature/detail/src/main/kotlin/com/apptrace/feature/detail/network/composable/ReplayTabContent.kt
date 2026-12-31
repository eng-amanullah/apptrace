package com.apptrace.feature.detail.network.composable

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonDropdownField
import com.apptrace.core.ui.common.CommonPagedBodyEditor
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.components.isLikelyJsonBody
import com.apptrace.core.ui.components.tryFormatCommonPrettyJson
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.model.EditableHeaderRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val HTTP_METHODS = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")
internal const val MAX_INLINE_REPLAY_BODY_CHARS = 32_768
internal const val MAX_PRETTY_REPLAY_BODY_CHARS = 16_384
internal const val DEFAULT_EXPANDED_REPLAY_HEADERS_LIMIT = 6

internal fun shouldExpandReplayHeadersByDefault(headerCount: Int): Boolean =
    headerCount <= DEFAULT_EXPANDED_REPLAY_HEADERS_LIMIT

internal fun isLargeReplayBody(body: String?): Boolean =
    (body?.length ?: 0) > MAX_INLINE_REPLAY_BODY_CHARS

internal fun shouldHydrateReplayBody(hydrated: String?, currentBody: String): Boolean =
    !hydrated.isNullOrBlank() &&
        !isLargeReplayBody(hydrated) &&
        currentBody.isBlank()

/**
 * Pretty-prints valid JSON only when both input and formatted output stay safely within
 * the inline editor limits so minified payloads cannot expand and crash `OutlinedTextField`.
 */
internal fun formatReplayBodySafely(raw: String): String {
    if (raw.length > MAX_PRETTY_REPLAY_BODY_CHARS) return raw
    val formatted = tryFormatCommonPrettyJson(
        raw = raw,
        maxChars = MAX_PRETTY_REPLAY_BODY_CHARS,
    ) ?: return raw
    return if (formatted.length <= MAX_INLINE_REPLAY_BODY_CHARS) formatted else raw
}

internal fun isReplayFormChanged(
    currentMethod: String,
    originalMethod: String,
    currentUrl: String,
    originalUrl: String,
    currentHeaders: List<EditableHeaderRow>,
    originalHeaders: Map<String, String>,
    currentBody: String,
    originalBody: String?,
    isLargeBody: Boolean,
    useOriginalLargeBody: Boolean,
): Boolean {
    if (currentMethod != originalMethod.uppercase(java.util.Locale.US)) return true
    if (currentUrl != originalUrl) return true
    if (useOriginalLargeBody != isLargeBody) return true
    val expectedBody = if (isLargeBody) "" else originalBody.orEmpty()
    if (currentBody.length != expectedBody.length || currentBody != expectedBody) return true
    if (currentHeaders.size != originalHeaders.size) return true
    var idx = 0
    for ((origKey, origVal) in originalHeaders) {
        val row = currentHeaders[idx++]
        if (row.key != origKey || row.value != origVal) return true
    }
    return false
}

internal fun parseHeaderLines(raw: String): Map<String, String> = buildMap {
    raw.lineSequence().forEach { line ->
        val sep = line.indexOf(':')
        if (sep > 0) {
            val k = line.substring(0, sep).trim()
            val v = line.substring(sep + 1).trim()
            if (k.isNotEmpty()) put(k, v)
        }
    }
}

internal fun restoreRedactedReplayHeaders(
    headers: Map<String, String>,
    originalHeaders: Map<String, String>,
): Map<String, String> = headers.mapValues { (key, value) ->
    if (value != AppTraceConstants.REDACTED_PLACEHOLDER) {
        value
    } else {
        originalHeaders.entries
            .firstOrNull { (originalKey, originalValue) ->
                (originalKey.equalsIgnoreCase(other = key)) &&
                    (originalValue != AppTraceConstants.REDACTED_PLACEHOLDER)
            }
            ?.value ?: value
    }
}

private fun String.equalsIgnoreCase(other: String): Boolean =
    this.equals(other = other, ignoreCase = true)

/**
 * Standalone **Replay** tab for [com.apptrace.feature.detail.network.ui.NetworkDetailContent].
 * Matches Stitch spec with method/URL row, structured header pairs with Add/Remove, JSON format, and sticky Send button.
 */
@SuppressLint("AutoboxingStateCreation")
@Composable
internal fun ReplayTabContent(
    log: NetworkLog,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    replayLog: NetworkLog = log,
    isActiveTab: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val methodOptions = remember(key1 = log.method) {
        val current = log.method.uppercase(java.util.Locale.US)
        if (current in HTTP_METHODS) HTTP_METHODS else listOf(current) + HTTP_METHODS
    }
    var method by remember(key1 = log.id) { mutableStateOf(value = log.method.uppercase(java.util.Locale.US)) }
    var url by remember(key1 = log.id) { mutableStateOf(value = log.url) }

    // Structured Header Rows
    var headerCounter by remember(key1 = log.id) { mutableLongStateOf(value = 0L) }
    val editableHeaders = remember(key1 = log.id, key2 = log.requestHeaders) {
        var nextId = 0L
        mutableStateListOf<EditableHeaderRow>().apply {
            log.requestHeaders.entries.forEach { (k, v) ->
                add(EditableHeaderRow(id = nextId++, key = k, value = v))
            }
        }.also {
            headerCounter = nextId
        }
    }
    var headersExpanded by remember(key1 = log.id) {
        mutableStateOf(value = shouldExpandReplayHeadersByDefault(headerCount = log.requestHeaders.size))
    }

    val reqBodyLength = log.requestBody?.length ?: 0
    val isLargeBody = remember(key1 = log.id, key2 = reqBodyLength) {
        isLargeReplayBody(log.requestBody)
    }
    var useOriginalLargeBody by remember(key1 = log.id, key2 = isLargeBody) {
        mutableStateOf(value = isLargeBody)
    }
    var body by remember(key1 = log.id, key2 = isLargeBody) {
        mutableStateOf(value = if (isLargeBody) "" else log.requestBody.orEmpty())
    }
    var isSending by remember { mutableStateOf(value = false) }
    var isFormatting by remember { mutableStateOf(value = false) }
    var lastResult by remember { mutableStateOf<NetworkReplayResult?>(value = null) }
    var hasVisitedTab by remember(key1 = log.id) { mutableStateOf(value = isActiveTab) }
    LaunchedEffect(key1 = isActiveTab) {
        if (isActiveTab && !hasVisitedTab) {
            hasVisitedTab = true
        }
    }

    val isFormChanged by remember(key1 = log.id, key2 = isLargeBody) {
        derivedStateOf {
            isReplayFormChanged(
                currentMethod = method,
                originalMethod = log.method,
                currentUrl = url,
                originalUrl = log.url,
                currentHeaders = editableHeaders,
                originalHeaders = log.requestHeaders,
                currentBody = body,
                originalBody = log.requestBody,
                isLargeBody = isLargeBody,
                useOriginalLargeBody = useOriginalLargeBody,
            )
        }
    }

    LaunchedEffect(key1 = log.id, key2 = reqBodyLength) {
        if (isLargeBody) return@LaunchedEffect
        val hydrated = log.requestBody ?: return@LaunchedEffect
        if (!shouldHydrateReplayBody(hydrated = hydrated, currentBody = body)) return@LaunchedEffect
        body = withContext(context = Dispatchers.Default) {
            formatReplayBodySafely(raw = hydrated)
        }
    }

    if (!hasVisitedTab) {
        Box(modifier = modifier.fillMaxSize())
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(weight = 1f)
                .fillMaxWidth()
                .verticalLazyScrollbar(
                    state = listState,
                    color = palette.primary,
                    alignEnd = true,
                ),
        ) {
            LazyColumn(
                state = listState,
                /*contentPadding = PaddingValues(all = 16.dp),*/
                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "replay_header") {
                    Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(space = 2.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_replay_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.apptrace_replay_previous,
                            (log.statusCode ?: log.error ?: "200 OK").toString(),
                        ) + (log.durationMs?.let { " • $it ms" } ?: ""),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.success,
                    )
                }
                OutlinedButton(
                    modifier = Modifier
                        .padding(end = 16.dp),
                    onClick = {
                        method = log.method.uppercase(java.util.Locale.US)
                        url = log.url
                        editableHeaders.clear()
                        log.requestHeaders.entries.forEach { (k, v) ->
                            editableHeaders.add(EditableHeaderRow(id = headerCounter++, key = k, value = v))
                        }
                        body = if (isLargeBody) "" else log.requestBody.orEmpty()
                        useOriginalLargeBody = isLargeBody
                        lastResult = null
                    },
                    enabled = isFormChanged,
                    shape = RoundedCornerShape(size = 8.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = palette.outlineVariant,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surfaceContainerLow,
                        contentColor = palette.onSurfaceVariant,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(size = 15.dp),
                    )
                    Text(text = stringResource(id = R.string.apptrace_reset), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                }
                }

                item(key = "replay_divider") {
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f))
                }

                // Method & URL Row horizontally aligned on the same line
                item(key = "replay_method_url") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_replay_request_url),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonDropdownField(
                                label = "",
                                selectedValue = method,
                                options = methodOptions,
                                onOptionSelected = { method = it },
                                palette = palette,
                                modifier = Modifier.width(width = 110.dp),
                            )
                            CommonTextField(
                                value = url,
                                onValueChange = { url = it },
                                placeholder = stringResource(id = R.string.apptrace_replay_url_placeholder),
                                palette = palette,
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                    }
                }

                // Collapsible Request Headers Section
                item(key = "replay_headers_header") {
                    val hasHeaders = editableHeaders.isNotEmpty()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasHeaders) { headersExpanded = !headersExpanded }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_replay_headers_count, editableHeaders.size),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onSurfaceVariant,
                            )
                            if (hasHeaders) {
                                Icon(
                                    imageVector = if (headersExpanded) {
                                        Icons.Rounded.ExpandLess
                                    } else {
                                        Icons.Rounded.ExpandMore
                                    },
                                    contentDescription = if (headersExpanded) {
                                        stringResource(id = R.string.apptrace_hide)
                                    } else {
                                        stringResource(id = R.string.apptrace_reveal)
                                    },
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(size = 18.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(shape = RoundedCornerShape(size = 8.dp))
                                .clickable(role = Role.Button) {
                                    editableHeaders.add(EditableHeaderRow(id = headerCounter++, key = "", value = ""))
                                    headersExpanded = true
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 16.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_add_header),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                            )
                        }
                    }
                }

                if (headersExpanded) {
                    itemsIndexed(
                        items = editableHeaders,
                        key = { _, header -> "replay_header_${header.id}" },
                    ) { index, header ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            CommonTextField(
                                value = header.key,
                                onValueChange = { newKey ->
                                    if (index in editableHeaders.indices) {
                                        editableHeaders[index] = header.copy(key = newKey)
                                    }
                                },
                                placeholder = stringResource(id = R.string.apptrace_header_hint),
                                palette = palette,
                                modifier = Modifier.weight(weight = 1f),
                            )
                            CommonTextField(
                                value = header.value,
                                onValueChange = { newVal ->
                                    if (index in editableHeaders.indices) {
                                        editableHeaders[index] = header.copy(value = newVal)
                                    }
                                },
                                placeholder = stringResource(id = R.string.apptrace_value_hint),
                                palette = palette,
                                modifier = Modifier.weight(weight = 1f),
                            )
                            IconButton(
                                onClick = {
                                    if (index in editableHeaders.indices) {
                                        editableHeaders.removeAt(index)
                                    }
                                },
                                modifier = Modifier.size(size = 36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(id = R.string.apptrace_remove_header),
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(size = 18.dp),
                                )
                            }
                        }
                    }
                }

                // Request Body Editor
                item(key = "replay_body_editor") {
                    if (isLargeBody && useOriginalLargeBody) {
                val sizeLabel = remember(key1 = reqBodyLength) {
                    AppTraceFormat.bytes(size = reqBodyLength.toLong())
                }
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_replay_large_body, sizeLabel),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = stringResource(id = R.string.apptrace_replay_large_body_note),
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = {
                                if (body.length > MAX_INLINE_REPLAY_BODY_CHARS) {
                                    body = ""
                                }
                                useOriginalLargeBody = false
                            },
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_replay_replace_body),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                            )
                        }
                    }
                }
            } else {
                val canFormat = !isFormatting &&
                    body.isNotBlank() &&
                    body.length <= MAX_PRETTY_REPLAY_BODY_CHARS &&
                    isLikelyJsonBody(rawBody = body)
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_curl_response_body_tab),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurfaceVariant,
                        )
                        val formatTint = if (canFormat) {
                            palette.primary
                        } else {
                            palette.onSurface.copy(alpha = 0.38f)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(shape = RoundedCornerShape(size = 8.dp))
                                .clickable(
                                    enabled = canFormat,
                                    role = Role.Button,
                                    onClick = {
                                        if (isFormatting) return@clickable
                                        val snapshot = body
                                        isFormatting = true
                                        scope.launch {
                                            val formatted = withContext(context = Dispatchers.Default) {
                                                formatReplayBodySafely(raw = snapshot)
                                            }
                                            if (body == snapshot && formatted != snapshot) {
                                                body = formatted
                                            }
                                            isFormatting = false
                                        }
                                    },
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DataObject,
                                contentDescription = null,
                                tint = formatTint,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 14.dp),
                            )
                            Text(
                                text = stringResource(
                                    id = if (isFormatting) {
                                        R.string.apptrace_formatting_ellipsis
                                    } else {
                                        R.string.apptrace_format
                                    },
                                ),
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = formatTint,
                            )
                        }
                    }
                    if (isLargeReplayBody(body)) {
                        CommonPagedBodyEditor(
                            value = body,
                            onValueChange = { body = it },
                            palette = palette,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 260.dp),
                        )
                    } else {
                        CommonTextField(
                            value = body,
                            onValueChange = { body = it },
                            placeholder = stringResource(id = R.string.apptrace_replay_body_hint),
                            palette = palette,
                            singleLine = false,
                            minLines = 4,
                            maxLines = 10,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    }
                }
                }

                lastResult?.let { res ->
                    item(key = "replay_last_result") {
                        val statusColor = if (res.isSuccess) palette.success else palette.error
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = statusColor.copy(alpha = 0.08f),
                            border = BorderStroke(width = 1.dp, color = statusColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = res.summary(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(all = 12.dp),
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Action Bar matching Stitch spec
        Surface(
            color = palette.surface,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(insets = WindowInsets.navigationBars.union(insets = WindowInsets.ime)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Button(
                    onClick = {
                        if (isSending) return@Button
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        isSending = true
                        scope.launch {
                            val headerMap = buildMap {
                                editableHeaders.forEach { row ->
                                    val k = row.key.trim()
                                    val v = row.value.trim()
                                    if (k.isNotEmpty()) put(k, v)
                                }
                            }
                            val result = withContext(Dispatchers.IO) {
                                NetworkReplayClient.replay(
                                    log = replayLog,
                                    overrideUrl = url.trim(),
                                    overrideMethod = method.trim().ifEmpty { log.method },
                                    overrideHeaders = restoreRedactedReplayHeaders(
                                        headers = headerMap,
                                        originalHeaders = replayLog.requestHeaders,
                                    ),
                                    overrideBody = if (isLargeBody && useOriginalLargeBody) {
                                        replayLog.requestBody
                                    } else {
                                        body.ifEmpty { null }
                                    },
                                )
                            }
                            lastResult = result
                            isSending = false
                        }
                    },
                    enabled = !isSending && url.isNotBlank(),
                    shape = RoundedCornerShape(size = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(size = 18.dp),
                    )
                    Text(
                        text = stringResource(
                            id = if (isSending) R.string.apptrace_sending_ellipsis else R.string.apptrace_replay_send,
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                /*Text(
                    text = stringResource(id = R.string.apptrace_replay_status_note),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )*/
            }
        }
    }
}

private val previewReplayLog = NetworkLog(
    id = "replay-preview-1",
    method = "POST",
    url = "https://api.example.com/v1/items",
    requestTimeMillis = 1_797_901_700_000L,
    durationMs = 148L,
    statusCode = 200,
    contentType = "application/json",
    requestHeaders = mapOf("Accept" to "application/json"),
    requestBody = """{"name":"sample"}""",
)

@Preview(name = "ReplayTabContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ReplayTabContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ReplayTabContent(
            log = previewReplayLog,
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "ReplayTabContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ReplayTabContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ReplayTabContent(
            log = previewReplayLog,
            palette = LocalAppTracePalette.current,
        )
    }
}
