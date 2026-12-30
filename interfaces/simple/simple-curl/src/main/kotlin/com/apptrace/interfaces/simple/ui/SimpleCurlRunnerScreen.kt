package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.network.CurlParser
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleJsonBodyCard
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleFormatters
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Calm cURL Runner matching Stitch AppTrace Simple "cURL Runner", wired to
 * real [CurlParser] and [NetworkReplayClient].
 */
@Composable
fun SimpleCurlRunnerScreen(
    initialCommand: String,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onCopyBody: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    val parsedInitial = remember(key1 = initialCommand) {
        if (initialCommand.isNotBlank()) CurlParser.parse(raw = initialCommand) else null
    }
    var method by rememberSaveable(key = initialCommand) {
        mutableStateOf(value = parsedInitial?.method ?: "GET")
    }
    var url by rememberSaveable(key = "url_$initialCommand") {
        mutableStateOf(value = parsedInitial?.url.orEmpty())
    }
    var headersText by rememberSaveable(key = "hdr_$initialCommand") {
        mutableStateOf(
            value = parsedInitial?.headers?.entries
                ?.joinToString(separator = "\n") { (key, value) -> "$key: $value" }
                .orEmpty(),
        )
    }
    var bodyText by rememberSaveable(key = "body_$initialCommand") {
        mutableStateOf(value = parsedInitial?.body.orEmpty())
    }
    var optionsExpanded by rememberSaveable {
        mutableStateOf(value = headersText.isNotBlank() || bodyText.isNotBlank())
    }
    var isSending by remember { mutableStateOf(value = false) }
    var lastResult by remember { mutableStateOf<NetworkReplayResult?>(value = null) }

    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val methods = listOf("GET", "POST")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            SimpleCircularIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(id = R.string.apptrace_simple_detail_back_cd),
                palette = palette,
                onClick = onBack,
            )
            Text(
                text = stringResource(id = R.string.apptrace_simple_curl_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            // Request Builder Card
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                            methods.forEach { m ->
                                val selected = method == m
                                Box(
                                    modifier = Modifier
                                        .clip(shape = CircleShape)
                                        .background(
                                            color = if (selected) palette.primary else palette.surfaceContainerLow,
                                        )
                                        .clickable { method = m }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = m,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty()
                                val parsed = CurlParser.parse(raw = pasted)
                                if (parsed != null) {
                                    method = parsed.method
                                    url = parsed.url
                                    headersText = parsed.headers.entries.joinToString(separator = "\n") { (key, value) ->
                                        "$key: $value"
                                    }
                                    bodyText = parsed.body.orEmpty()
                                    optionsExpanded = headersText.isNotBlank() || bodyText.isNotBlank()
                                } else if (pasted.isNotBlank()) {
                                    url = pasted.trim()
                                }
                            },
                            shape = CircleShape,
                            color = palette.surfaceContainerLow,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(size = 15.dp),
                                )
                                Text(
                                    text = stringResource(id = R.string.apptrace_simple_action_paste),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // URL Input
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape = RoundedCornerShape(size = 14.dp))
                            .background(color = palette.surfaceContainerLow)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        if (url.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_curl_url_hint),
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = url,
                            onValueChange = { url = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                            ),
                            cursorBrush = SolidColor(value = palette.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Collapsible Headers & Body
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { optionsExpanded = !optionsExpanded }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_simple_curl_headers_body),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurfaceVariant,
                        )
                        Icon(
                            imageVector = if (optionsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(size = 18.dp),
                        )
                    }

                    if (optionsExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape = RoundedCornerShape(size = 14.dp))
                                .background(color = palette.surfaceContainerLow)
                                .padding(all = 12.dp),
                        ) {
                            if (headersText.isEmpty()) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_simple_curl_headers_hint),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = headersText,
                                onValueChange = { headersText = it },
                                minLines = 2,
                                textStyle = TextStyle(
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurface,
                                ),
                                cursorBrush = SolidColor(value = palette.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape = RoundedCornerShape(size = 14.dp))
                                .background(color = palette.surfaceContainerLow)
                                .padding(all = 12.dp),
                        ) {
                            if (bodyText.isEmpty()) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_simple_curl_body_hint),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = bodyText,
                                onValueChange = { bodyText = it },
                                minLines = 3,
                                textStyle = TextStyle(
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurface,
                                ),
                                cursorBrush = SolidColor(value = palette.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Send Request Pill
                    val canSend = url.isNotBlank() && !isSending
                    Surface(
                        onClick = {
                            if (!canSend) return@Surface
                            isSending = true
                            val headers = headersText.lineSequence()
                                .mapNotNull { line ->
                                    val idx = line.indexOf(char = ':')
                                    if (idx <= 0) null else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
                                }
                                .toMap()
                            val draftLog = NetworkLog(
                                id = UUID.randomUUID().toString(),
                                method = method,
                                url = url.trim(),
                                requestTimeMillis = System.currentTimeMillis(),
                                requestHeaders = headers,
                                requestBody = bodyText.takeIf { it.isNotBlank() },
                            )
                            scope.launch {
                                lastResult = withContext(Dispatchers.IO) {
                                    NetworkReplayClient.replay(log = draftLog)
                                }
                                isSending = false
                            }
                        },
                        shape = CircleShape,
                        color = if (canSend) palette.primary else palette.disabledContainerColor,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 13.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (canSend) palette.onPrimary else palette.disabledContentColor,
                                modifier = Modifier.size(size = 18.dp),
                            )
                            Text(
                                text = stringResource(
                                    id = if (isSending) {
                                        R.string.apptrace_simple_action_sending
                                    } else {
                                        R.string.apptrace_simple_action_send_request
                                    },
                                ),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canSend) palette.onPrimary else palette.disabledContentColor,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }

            // Last Response Section
            val result = lastResult
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_curl_last_response),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceVariant,
                )
                if (result != null) {
                    val isErr = (result.error != null) || ((result.statusCode ?: 0) >= 400)
                    val statusLabel = result.statusCode?.toString()
                        ?: stringResource(id = R.string.apptrace_simple_network_error)
                    val durationLabel = SimpleFormatters.formatDurationCompact(durationMs = result.durationMs)
                    Text(
                        text = "$statusLabel · $durationLabel",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = if (isErr) palette.error else palette.success,
                    )
                }
            }

            if (result == null) {
                Surface(
                    shape = RoundedCornerShape(size = 20.dp),
                    color = palette.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_curl_empty_response),
                        fontSize = 14.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(all = 20.dp),
                    )
                }
            } else {
                SimpleJsonBodyCard(
                    title = stringResource(id = R.string.apptrace_simple_detail_body_json),
                    body = result.responseBody.ifBlank { result.error },
                    isHydratingBody = false,
                    palette = palette,
                    onCopy = onCopyBody,
                )
            }

            Spacer(modifier = Modifier.height(height = 20.dp))
        }
    }
}

@Preview(name = "SimpleCurlRunnerScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleCurlRunnerScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleCurlRunnerScreen(
            initialCommand = "curl -X POST https://api.shop.io/v2/payments/confirm",
            palette = LocalAppTracePalette.current,
            onBack = {},
            onCopyBody = {},
        )
    }
}

@Preview(name = "SimpleCurlRunnerScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleCurlRunnerScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleCurlRunnerScreen(
            initialCommand = "",
            palette = LocalAppTracePalette.current,
            onBack = {},
            onCopyBody = {},
        )
    }
}
