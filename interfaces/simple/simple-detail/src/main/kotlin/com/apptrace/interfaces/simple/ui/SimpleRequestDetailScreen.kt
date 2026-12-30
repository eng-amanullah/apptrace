package com.apptrace.interfaces.simple.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.inspector.utils.buildNetworkCurlText
import com.apptrace.feature.inspector.utils.buildNetworkShareText
import com.apptrace.feature.inspector.utils.rememberHydratedNetworkLog
import com.apptrace.feature.inspector.utils.rememberRedactedNetworkLog
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleDeepLinkCard
import com.apptrace.interfaces.simple.composable.SimpleEmptyDetailCard
import com.apptrace.interfaces.simple.composable.SimpleHeadersCard
import com.apptrace.interfaces.simple.composable.SimpleJsonBodyCard
import com.apptrace.interfaces.simple.composable.SimpleSegmentedControl
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAB_RESPONSE = 0
private const val TAB_REQUEST = 1

/**
 * Screen 2 of AppTrace Simple — focused Request Detail reusing the exact same
 * hydration, header redaction, async JSON/raw rendering, and off-main-thread
 * export logic as Classic, plus Deep link card, Replay action, and Stitch Empty states.
 */
@Composable
fun SimpleRequestDetailScreen(
    log: NetworkLog,
    redactSensitiveHeaders: Boolean,
    redactedHeaders: Set<String>,
    palette: AppTracePalette,
    loadBodies: (suspend (NetworkLog) -> NetworkLog)?,
    onBack: () -> Unit,
    onShareText: (subject: String, text: String) -> Unit,
    onMock200: (NetworkLog) -> Unit,
    onOpenCurl: (curlCommand: String) -> Unit,
    onCopyText: (label: String, text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hydrated = rememberHydratedNetworkLog(log = log, loadBodies = loadBodies)
    val resolvedLog = rememberRedactedNetworkLog(
        log = hydrated.log,
        redactSensitiveHeaders = redactSensitiveHeaders,
        redactedHeaders = redactedHeaders,
    )

    var selectedTab by rememberSaveable(key = log.id) { mutableIntStateOf(value = TAB_RESPONSE) }
    var responseHeadersExpanded by rememberSaveable(key = "res_hdr_${log.id}") {
        mutableStateOf(value = false)
    }
    var requestHeadersExpanded by rememberSaveable(key = "req_hdr_${log.id}") {
        mutableStateOf(value = false)
    }
    var isReplaying by remember { mutableStateOf(value = false) }

    val deepLink = remember(key1 = resolvedLog) {
        SimpleFormatters.extractDeepLink(log = resolvedLog)
    }

    val isError = resolvedLog.isClientError || resolvedLog.isServerOrNetworkError
    val isSlow = (resolvedLog.durationMs ?: 0L) >= AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS
    val badgeBg = when {
        isError -> palette.errorSoft
        resolvedLog.isMocked -> palette.primaryTint
        resolvedLog.isSuccess -> palette.successSoft
        else -> palette.warningSoft
    }
    val badgeFg = when {
        isError -> palette.onErrorSoft
        resolvedLog.isMocked -> palette.onPrimaryTint
        resolvedLog.isSuccess -> palette.success
        else -> palette.warning
    }
    val statusBadgeText = when {
        resolvedLog.statusCode != null -> listOfNotNull(
            resolvedLog.statusCode.toString(),
            resolvedLog.statusMessage?.takeIf { it.isNotBlank() },
        ).joinToString(separator = " ")

        resolvedLog.error != null -> stringResource(id = R.string.apptrace_simple_network_error)
        else -> stringResource(id = R.string.apptrace_simple_pending)
    }
    val hintText = when {
        resolvedLog.isMocked -> stringResource(id = R.string.apptrace_simple_detail_hint_mocked)
        isError -> stringResource(id = R.string.apptrace_simple_detail_hint_error)
        isSlow -> stringResource(id = R.string.apptrace_simple_detail_hint_slow)
        resolvedLog.statusCode == null -> stringResource(id = R.string.apptrace_simple_detail_hint_pending)
        else -> stringResource(id = R.string.apptrace_simple_detail_hint_ok)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Contextual Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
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
                text = listOfNotNull(
                    resolvedLog.method,
                    resolvedLog.host.takeIf { it.isNotBlank() },
                ).joinToString(separator = " · "),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            SimpleCircularIconButton(
                icon = Icons.Rounded.Share,
                contentDescription = stringResource(id = R.string.apptrace_simple_detail_share_cd),
                palette = palette,
                onClick = {
                    scope.launch {
                        val text = buildNetworkShareText(log = resolvedLog)
                        onShareText("${resolvedLog.method} ${resolvedLog.path}", text)
                    }
                },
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
            // Status Hero Card
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 20.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = badgeBg,
                        ) {
                            Text(
                                text = statusBadgeText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        Text(
                            text = SimpleFormatters.formatHeroMetrics(
                                durationMs = resolvedLog.durationMs,
                                sizeBytes = resolvedLog.totalSizeBytes,
                            ),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = palette.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = resolvedLog.path,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurface,
                    )

                    Text(
                        text = hintText,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = palette.onSurfaceVariant,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Surface(
                            onClick = { onMock200(resolvedLog) },
                            shape = CircleShape,
                            color = palette.primary,
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = palette.onPrimary,
                                    modifier = Modifier.size(size = 18.dp),
                                )
                                Box(modifier = Modifier.padding(start = 6.dp)) {
                                    Text(
                                        text = stringResource(id = R.string.apptrace_simple_action_mock_200),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onPrimary,
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                scope.launch {
                                    val curl = buildNetworkCurlText(log = resolvedLog)
                                    onCopyText("cURL", curl)
                                }
                            },
                            shape = CircleShape,
                            color = palette.surfaceContainer,
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_action_copy_curl),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }

                        SimpleCircularIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(id = R.string.apptrace_simple_action_replay),
                            palette = palette,
                            containerColor = palette.surfaceContainer,
                            contentColor = if (isReplaying) palette.primary else palette.onSurface,
                            onClick = {
                                if (!isReplaying) {
                                    isReplaying = true
                                    scope.launch {
                                        val replayResult = withContext(Dispatchers.IO) {
                                            NetworkReplayClient.replay(log = resolvedLog)
                                        }
                                        isReplaying = false
                                        val statusLabel = replayResult.statusCode?.toString()
                                            ?: replayResult.error
                                            ?: "done"
                                        AppTraceMessageBus.show(
                                            text = "Replay: $statusLabel",
                                            isLong = false,
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }

            // 2-Tab Body Switcher
            SimpleSegmentedControl(
                options = listOf(
                    TAB_RESPONSE to stringResource(id = R.string.apptrace_simple_detail_tab_response),
                    TAB_REQUEST to stringResource(id = R.string.apptrace_simple_detail_tab_request),
                ),
                selected = selectedTab,
                palette = palette,
                usePrimaryActive = false,
                onSelect = { selectedTab = it },
            )

            // Active Body & Headers Panel
            if (selectedTab == TAB_RESPONSE) {
                val responseBodyText = resolvedLog.responseBody ?: resolvedLog.error
                if (!hydrated.isLoadingBodies && responseBodyText.isNullOrBlank()) {
                    SimpleEmptyDetailCard(
                        icon = Icons.Rounded.Inbox,
                        title = stringResource(id = R.string.apptrace_simple_detail_empty_response_title),
                        subtitle = stringResource(id = R.string.apptrace_simple_detail_empty_response_subtitle),
                        ctaLabel = stringResource(id = R.string.apptrace_simple_detail_empty_response_cta),
                        palette = palette,
                        onCtaClick = { onMock200(resolvedLog) },
                    )
                } else {
                    SimpleJsonBodyCard(
                        title = stringResource(id = R.string.apptrace_simple_detail_body_json),
                        body = responseBodyText,
                        isHydratingBody = hydrated.isLoadingBodies,
                        palette = palette,
                        onCopy = { body -> onCopyText("Response", body) },
                    )
                }
                SimpleHeadersCard(
                    headers = resolvedLog.responseHeaders,
                    expanded = responseHeadersExpanded,
                    palette = palette,
                    onToggleExpand = { responseHeadersExpanded = !responseHeadersExpanded },
                )
                if (deepLink != null) {
                    SimpleDeepLinkCard(
                        deepLink = deepLink,
                        palette = palette,
                        onOpen = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, deepLink.toUri()).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        },
                    )
                }
            } else {
                val requestBodyText = resolvedLog.requestBody
                if (!hydrated.isLoadingBodies && requestBodyText.isNullOrBlank()) {
                    SimpleEmptyDetailCard(
                        icon = Icons.Rounded.Outbox,
                        title = stringResource(id = R.string.apptrace_simple_detail_empty_request_title),
                        subtitle = stringResource(id = R.string.apptrace_simple_detail_empty_request_subtitle),
                        ctaLabel = stringResource(id = R.string.apptrace_simple_detail_empty_request_cta),
                        palette = palette,
                        onCtaClick = {
                            scope.launch {
                                val curl = buildNetworkCurlText(log = resolvedLog)
                                onOpenCurl(curl)
                            }
                        },
                    )
                } else {
                    SimpleJsonBodyCard(
                        title = stringResource(id = R.string.apptrace_simple_detail_payload_json),
                        body = requestBodyText,
                        isHydratingBody = hydrated.isLoadingBodies,
                        palette = palette,
                        onCopy = { body -> onCopyText("Request", body) },
                    )
                }
                SimpleHeadersCard(
                    headers = resolvedLog.requestHeaders,
                    expanded = requestHeadersExpanded,
                    palette = palette,
                    onToggleExpand = { requestHeadersExpanded = !requestHeadersExpanded },
                )
            }

            Spacer(modifier = Modifier.padding(bottom = 16.dp))
        }
    }
}

@Preview(name = "SimpleRequestDetailScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleRequestDetailScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleRequestDetailScreen(
            log = SimplePreviewData.timeoutLog,
            redactSensitiveHeaders = true,
            redactedHeaders = AppTraceConstants.DEFAULT_REDACTED_HEADERS,
            palette = LocalAppTracePalette.current,
            loadBodies = null,
            onBack = {},
            onShareText = { _, _ -> },
            onMock200 = {},
            onOpenCurl = {},
            onCopyText = { _, _ -> },
        )
    }
}

@Preview(name = "SimpleRequestDetailScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleRequestDetailScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleRequestDetailScreen(
            log = SimplePreviewData.timeoutLog,
            redactSensitiveHeaders = true,
            redactedHeaders = AppTraceConstants.DEFAULT_REDACTED_HEADERS,
            palette = LocalAppTracePalette.current,
            loadBodies = null,
            onBack = {},
            onShareText = { _, _ -> },
            onMock200 = {},
            onOpenCurl = {},
            onCopyText = { _, _ -> },
        )
    }
}
