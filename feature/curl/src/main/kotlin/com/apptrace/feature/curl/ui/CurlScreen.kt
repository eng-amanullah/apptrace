package com.apptrace.feature.curl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.network.CurlParser
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.common.scrollbar.verticalScrollScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.curl.data.CurlRequestStore
import com.apptrace.feature.curl.data.StoredCurlRequest
import com.apptrace.feature.curl.data.findSavedCurlRequest
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Dedicated cURL runner bottom tab: paste a command, save it, replay it, and inspect the live response.
 */
@Composable
fun CurlScreen(
    palette: AppTracePalette,
    groupSavedCurls: Boolean = false,
    initialTabIndex: Int = 0,
    searchQuery: String = "",
    pendingCurlCommand: String? = null,
    onTabChanged: (Int) -> Unit = {},
    onCurlCommandConsumed: () -> Unit = {},
    onIntent: (InspectorIntent) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { CurlRequestStore(context) }
    var curlInput by remember { mutableStateOf(value = "") }
    var isSending by remember { mutableStateOf(value = false) }
    var isTogglingSave by remember { mutableStateOf(value = false) }
    var lastResult by remember { mutableStateOf<NetworkReplayResult?>(value = null) }
    var history by remember { mutableStateOf<List<StoredCurlRequest>>(emptyList()) }
    val parsedCurl = remember(key1 = curlInput) { CurlParser.parse(raw = curlInput) }
    val isSaved = remember(key1 = curlInput, key2 = history) {
        findSavedCurlRequest(requests = history, command = curlInput) != null
    }
    val pagerState = rememberPagerState(
        initialPage = initialTabIndex.coerceIn(0, 1),
        pageCount = { 2 },
    )
    val curlScrollState = rememberScrollState()
    val savedListState = rememberLazyListState()

    fun refreshHistory() {
        scope.launch {
            history = withContext(Dispatchers.IO) { store.list() }
        }
    }

    LaunchedEffect(store) { refreshHistory() }
    LaunchedEffect(pagerState.settledPage) {
        onTabChanged(pagerState.settledPage)
    }
    LaunchedEffect(pendingCurlCommand) {
        pendingCurlCommand?.let { command ->
            curlInput = command
            lastResult = null
            pagerState.scrollToPage(page = 0)
            onCurlCommandConsumed()
        }
    }
    DisposableEffect(store) {
        onDispose { store.close() }
    }

    fun toggleSaveCurl(command: String) {
        if (isTogglingSave || isSending) return
        val existing = findSavedCurlRequest(requests = history, command = command)
        if ((existing == null) && (CurlParser.parse(raw = command) == null)) return
        isTogglingSave = true
        scope.launch {
            history = try {
                withContext(Dispatchers.IO) {
                    if (existing != null) {
                        store.deleteByCommand(command = command)
                    } else {
                        store.save(command = command, state = "saved")
                    }
                    store.list()
                }
            } finally {
                isTogglingSave = false
            }
        }
    }

    fun sendCurl(command: String, existingId: Long? = null) {
        val parsed = CurlParser.parse(raw = command) ?: return
        if (isSending) return
        isSending = true
        scope.launch {
            val requestId = withContext(Dispatchers.IO) {
                if (existingId == null) {
                    store.save(command = command, state = "executed")
                } else {
                    store.markExecuted(id = existingId)
                    existingId
                }
            }
            refreshHistory()
            val draftLog = NetworkLog(
                id = UUID.randomUUID().toString(),
                method = parsed.method,
                url = parsed.url,
                requestTimeMillis = System.currentTimeMillis(),
                requestHeaders = parsed.headers,
                requestBody = parsed.body,
            )
            val result = withContext(Dispatchers.IO) {
                NetworkReplayClient.replay(log = draftLog)
            }
            withContext(Dispatchers.IO) { store.markExecuted(id = requestId) }
            lastResult = result
            isSending = false
            refreshHistory()
        }
    }

    val tabItems = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_tab_curl)),
        CommonTabItem(
            label = stringResource(id = R.string.apptrace_curl_saved_tab),
            count = history.size
        ),
    )
    val selectedTabIndex = pagerState.currentPage.coerceIn(0, 1)

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_tab_curl),
        palette = palette,
        showTopBar = false,
        showScrollbar = false,
        showScrollJumpControls = true,
        listState = if (selectedTabIndex == 1) savedListState else null,
        scrollState = if (selectedTabIndex == 0) curlScrollState else null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            CommonTabBar(
                tabs = tabItems,
                selectedIndex = selectedTabIndex,
                palette = palette,
                onTabSelected = { index ->
                    scope.launch {
                        pagerState.animateScrollToPage(page = index)
                    }
                },
            )

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { page ->
                if (page == 1) {
                    CurlSavedTab(
                        history = history,
                        groupByEndpoint = groupSavedCurls,
                        palette = palette,
                        listState = savedListState,
                        searchQuery = searchQuery,
                        onToggleGrouped = {
                            onIntent(
                                InspectorIntent.UpdateSettings { cur ->
                                    cur.copy(groupCurlItemsEnabled = !groupSavedCurls)
                                },
                            )
                        },
                        onOpen = { item ->
                            curlInput = item.command
                            scope.launch { pagerState.animateScrollToPage(page = 0) }
                        },
                        onLoad = { item ->
                            curlInput = item.command
                            scope.launch { pagerState.animateScrollToPage(page = 0) }
                        },
                        onCopy = { command ->
                            onIntent(
                                InspectorIntent.CopyText(
                                    label = AppTraceConstants.LABEL_CURL,
                                    text = command,
                                ),
                            )
                        },
                        onDeleteSelected = { ids ->
                            val commandsToDelete = history
                                .filter { it.id in ids }
                                .map(StoredCurlRequest::command)
                            scope.launch {
                                history = withContext(Dispatchers.IO) {
                                    ids.forEach(store::delete)
                                    commandsToDelete.forEach(store::deleteByCommand)
                                    store.list()
                                }
                            }
                        },
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isTablet = this.maxWidth >= 640.dp

                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(weight = 1f)
                                    .fillMaxWidth()
                                    .verticalScrollScrollbar(
                                        state = curlScrollState,
                                        color = palette.primary,
                                    ),
                            ) {
                                if (isTablet && lastResult != null) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(state = curlScrollState)
                                            .padding(all = 16.dp),
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            CommonTextField(
                                                value = curlInput,
                                                onValueChange = { curlInput = it },
                                                label = stringResource(id = R.string.apptrace_curl_command_label),
                                                placeholder = stringResource(id = R.string.apptrace_curl_command_placeholder),
                                                palette = palette,
                                                singleLine = false,
                                                minLines = 7,
                                                maxLines = 16,
                                                modifier = Modifier.fillMaxWidth(),
                                            )

                                            if (parsedCurl != null) {
                                                Text(
                                                    text = "${parsedCurl.method} ${parsedCurl.url} • ${parsedCurl.headers.size} header(s)",
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = palette.success,
                                                )
                                            } else if (curlInput.isNotBlank()) {
                                                Text(
                                                    text = stringResource(id = R.string.apptrace_curl_invalid_url),
                                                    fontSize = 11.sp,
                                                    color = palette.error,
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            lastResult?.let { result ->
                                                CurlResponseCard(
                                                    result = result,
                                                    palette = palette,
                                                    onCopyResponse = { text ->
                                                        onIntent(
                                                            InspectorIntent.CopyText(
                                                                label = context.getString(R.string.apptrace_curl_response_label),
                                                                text = text,
                                                            ),
                                                        )
                                                    },
                                                    onViewFeed = {
                                                        onIntent(InspectorIntent.SelectHubTab(index = 0))
                                                    },
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(state = curlScrollState)
                                            .padding(all = 16.dp),
                                    ) {
                                        CommonTextField(
                                            value = curlInput,
                                            onValueChange = { curlInput = it },
                                            label = stringResource(id = R.string.apptrace_curl_command_label),
                                            placeholder = stringResource(id = R.string.apptrace_curl_command_placeholder),
                                            palette = palette,
                                            singleLine = false,
                                            minLines = 7,
                                            maxLines = 16,
                                            modifier = Modifier.fillMaxWidth(),
                                        )

                                        if (parsedCurl != null) {
                                            Text(
                                                text = "${parsedCurl.method} ${parsedCurl.url} • ${parsedCurl.headers.size} header(s)",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = palette.success,
                                            )
                                        } else if (curlInput.isNotBlank()) {
                                            Text(
                                                text = stringResource(id = R.string.apptrace_curl_invalid_url),
                                                fontSize = 11.sp,
                                                color = palette.error,
                                            )
                                        }

                                        lastResult?.let { result ->
                                            CurlResponseCard(
                                                result = result,
                                                palette = palette,
                                                onCopyResponse = { text ->
                                                    onIntent(
                                                        InspectorIntent.CopyText(
                                                            label = context.getString(R.string.apptrace_curl_response_label),
                                                            text = text,
                                                        ),
                                                    )
                                                },
                                                onViewFeed = {
                                                    onIntent(InspectorIntent.SelectHubTab(index = 0))
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isSending) {
                            LinearProgressIndicator(
                                color = palette.primary,
                                trackColor = palette.primaryTint.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(height = 3.dp),
                            )
                        }

                        Surface(
                            color = palette.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = palette.outlineVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                CommonButton(
                                    text = if (isSending) {
                                        stringResource(id = R.string.apptrace_curl_running)
                                    } else {
                                        stringResource(id = R.string.apptrace_curl_run)
                                    },
                                    icon = Icons.Rounded.PlayArrow,
                                    palette = palette,
                                    enabled = !isSending && parsedCurl != null,
                                    onClick = { sendCurl(command = curlInput) },
                                    modifier = Modifier.weight(weight = 1f),
                                )
                                OutlinedButton(
                                    enabled = !isSending && !isTogglingSave && (isSaved || parsedCurl != null),
                                    onClick = { toggleSaveCurl(command = curlInput) },
                                    shape = RoundedCornerShape(size = 10.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSaved) palette.success else palette.outlineVariant,
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (isSaved) palette.success else palette.onSurface,
                                        containerColor = if (isSaved) {
                                            palette.success.copy(alpha = 0.10f)
                                        } else {
                                            palette.surfaceContainerLow
                                        },
                                    ),
                                    contentPadding = PaddingValues(
                                        horizontal = 14.dp,
                                        vertical = 10.dp
                                    ),
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) {
                                            Icons.Rounded.Bookmark
                                        } else {
                                            Icons.Rounded.BookmarkBorder
                                        },
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(size = 16.dp),
                                    )
                                    Text(
                                        text = if (isSaved) {
                                            stringResource(id = R.string.apptrace_curl_saved)
                                        } else {
                                            stringResource(id = R.string.apptrace_curl_save)
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
