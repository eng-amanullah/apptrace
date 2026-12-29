package com.apptrace.feature.curl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.network.CurlParser
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.curl.data.CurlRequestStore
import com.apptrace.feature.curl.data.StoredCurlRequest
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Dedicated cURL runner bottom tab: paste a command, save it, and replay it into the Activity feed.
 */
@Composable
fun CurlScreen(
    palette: AppTracePalette,
    groupSavedCurls: Boolean = false,
    pendingCurlCommand: String? = null,
    onCurlCommandConsumed: () -> Unit = {},
    onIntent: (InspectorIntent) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { CurlRequestStore(context) }
    var curlInput by remember { mutableStateOf(value = "") }
    var isSending by remember { mutableStateOf(value = false) }
    var lastResult by remember { mutableStateOf<NetworkReplayResult?>(value = null) }
    var history by remember { mutableStateOf<List<StoredCurlRequest>>(emptyList()) }
    val parsedCurl = remember(key1 = curlInput) { CurlParser.parse(raw = curlInput) }
    val pagerState = rememberPagerState(pageCount = { 2 })

    fun refreshHistory() {
        scope.launch {
            history = withContext(Dispatchers.IO) { store.list() }
        }
    }

    LaunchedEffect(store) { refreshHistory() }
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
        CommonTabItem(label = "cURL"),
        CommonTabItem(label = "Saved cURL (${history.size})"),
    )
    val selectedTabIndex = pagerState.currentPage.coerceIn(0, 1)

    CommonScaffold(
        title = "cURL",
        palette = palette,
        showTopBar = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background),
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
                                    label = "cURL Command",
                                    text = command
                                )
                            )
                        },
                        onDeleteSelected = { ids ->
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    ids.forEach(store::delete)
                                }
                                history = withContext(Dispatchers.IO) { store.list() }
                            }
                        },
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(weight = 1f)
                                .verticalScroll(state = rememberScrollState())
                                .padding(all = 16.dp),
                        ) {
                            OutlinedTextField(
                                value = curlInput,
                                onValueChange = { curlInput = it },
                                label = { Text(text = "Paste cURL command", fontSize = 11.sp) },
                                placeholder = {
                                    Text(
                                        text = "curl -X POST https://api.example.com/items -H \"Content-Type: application/json\" -d '{\"a\":1}'",
                                        fontSize = 11.sp,
                                    )
                                },
                                minLines = 8,
                                maxLines = 18,
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                ),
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
                                    text = "Could not find a valid http/https URL in cURL",
                                    fontSize = 11.sp,
                                    color = palette.error,
                                )
                            }
                            lastResult?.let { result ->
                                Text(
                                    text = result.summary(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (result.isSuccess) palette.success else palette.error,
                                )
                            }
                        }

                        CommonButton(
                            text = if (isSending) "Sending..." else "Send cURL",
                            palette = palette,
                            enabled = !isSending && parsedCurl != null,
                            onClick = { sendCurl(curlInput) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
