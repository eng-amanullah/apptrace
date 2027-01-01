package com.apptrace.feature.detail.network.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.components.CompactJsonTreeParser
import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.core.ui.components.findConflictingActiveMocks
import com.apptrace.core.ui.components.isLikelyJsonBody
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.ItemPosition
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.findMatchingMockRules
import com.apptrace.feature.detail.network.composable.DeeplinkExtractor
import com.apptrace.feature.detail.network.composable.DeeplinksTabContent
import com.apptrace.feature.detail.network.composable.DetailFetchProgressBar
import com.apptrace.feature.detail.network.composable.DetailMockSaveBar
import com.apptrace.feature.detail.network.composable.DetailMockTabContent
import com.apptrace.feature.detail.network.composable.DetailSearchHeader
import com.apptrace.feature.detail.network.composable.NetworkDetailBottomSheets
import com.apptrace.feature.detail.network.composable.NetworkDetailTopBarActions
import com.apptrace.feature.detail.network.composable.PayloadTabScreen
import com.apptrace.feature.detail.network.composable.ReplayTabContent
import com.apptrace.feature.detail.network.composable.overviewTabContent
import com.apptrace.feature.detail.network.contract.NetworkDetailEvent
import com.apptrace.feature.detail.network.contract.NetworkDetailState
import com.apptrace.feature.detail.network.util.NetworkDetailSearchCounter
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pure stateless UI for the Network Detail screen.
 * Receives immutable [NetworkDetailState] and emits [NetworkDetailEvent] / [InspectorIntent].
 */
@Composable
fun NetworkDetailContent(
    log: NetworkLog,
    replayLog: NetworkLog = log,
    state: NetworkDetailState,
    initialTabIndex: Int = 0,
    endpointPath: String,
    endpointMocks: List<MockRule>,
    allMockRules: List<MockRule> = endpointMocks,
    shareText: String,
    isLoadingBodies: Boolean = false,
    palette: AppTracePalette,
    itemPosition: ItemPosition = ItemPosition.CENTER,
    onTabChanged: (index: Int) -> Unit = {},
    onEvent: (event: NetworkDetailEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val canShare = true
    @Suppress("ProduceStateDoesNotAssignValue")
    val detectedDeeplinks by produceState(
        initialValue = emptyList(),
        key1 = log.id,
        key2 = log.responseHeaders,
        key3 = log.responseBody?.length,
    ) {
        value = withContext(context = Dispatchers.Default) {
            DeeplinkExtractor.extractDeeplinks(log = log)
        }
    }
    val tabs = listOf(
        stringResource(id = R.string.apptrace_detail_tab_overview),
        stringResource(id = R.string.apptrace_detail_tab_request),
        stringResource(id = R.string.apptrace_detail_tab_response),
        if (endpointMocks.isNotEmpty()) {
            "${stringResource(id = R.string.apptrace_detail_tab_mock)} (${endpointMocks.size})"
        } else {
            stringResource(id = R.string.apptrace_detail_tab_mock)
        },
        if (detectedDeeplinks.isNotEmpty()) {
            "Deeplinks (${detectedDeeplinks.size})"
        } else {
            "Deeplinks"
        },
        "Replay",
    )
    val resBodyKey = log.responseBody?.length ?: -1
    val hasActualResponseBody = !log.responseBody.isNullOrBlank()
    val reqBodyKey = log.requestBody?.length ?: -1
    var requestCompactState by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(
            value = if (!log.requestBody.isNullOrBlank()) {
                CompactJsonTreeState(
                    isLoading = true,
                    isComplete = false,
                    totalBytes = log.requestBody?.length ?: 0,
                )
            } else {
                CompactJsonTreeState()
            },
        )
    }
    var responseCompactState by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(
            value = if (!log.responseBody.isNullOrBlank()) {
                CompactJsonTreeState(
                    isLoading = true,
                    isComplete = false,
                    totalBytes = log.responseBody?.length ?: 0,
                )
            } else {
                CompactJsonTreeState()
            },
        )
    }
    var responsePayloadLoading by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = false)
    }
    var responseTreePagination by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    var responseTreeFlattening by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = false)
    }
    var requestTreeFlattening by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = false)
    }
    val hasActualRequestBody = !log.requestBody.isNullOrBlank()
    LaunchedEffect(
        key1 = log.id,
        key2 = isLoadingBodies,
        key3 = hasActualRequestBody to hasActualResponseBody,
    ) {
        if (!isLoadingBodies && !hasActualRequestBody) {
            requestCompactState = CompactJsonTreeState()
        }
        if (!isLoadingBodies && !hasActualResponseBody) {
            responseCompactState = CompactJsonTreeState()
            responsePayloadLoading = false
            responseTreePagination = 0 to 0
            responseTreeFlattening = false
        }
    }
    val isMockTabLocked by remember(key1 = log.id, key2 = isLoadingBodies, key3 = resBodyKey) {
        derivedStateOf {
            resolveMockTabLocked(
                isLoadingBodies = isLoadingBodies,
                responseBody = log.responseBody,
                responsePayloadLoading = false,
                responseTreePagination = 0 to 0,
            )
        }
    }
    var requestPayloadLoading by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = false)
    }
    var requestTreePagination by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    var requestRawPagination by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    val requestTreePageLimits = remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateMapOf<String, Int>()
    }
    val responseTreePageLimits = remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateMapOf<String, Int>()
    }
    val enabledTabIndices = remember { listOf(0, 1, 2, 3, 4, 5) }
    val initialPagerPage = initialTabIndex.coerceIn(0, 5)
    val pagerState = rememberPagerState(
        initialPage = initialPagerPage,
        pageCount = { enabledTabIndices.size },
    )
    val settledTabIndex by remember(key1 = pagerState) {
        derivedStateOf { pagerState.settledPage }
    }
    val isReplayTabActive by remember(key1 = pagerState) {
        derivedStateOf { pagerState.settledPage == 5 }
    }
    var lastShownTabIndex by remember(key1 = log.id) { mutableIntStateOf(value = initialPagerPage) }
    // When a newly unlocked tab (e.g. Mock) is inserted before Replay, keep the user on the same logical tab.
    LaunchedEffect(key1 = enabledTabIndices) {
        val targetPage = enabledTabIndices.indexOf(lastShownTabIndex)
        if (targetPage >= 0 && targetPage != pagerState.currentPage && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(page = targetPage)
        }
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(key1 = settledTabIndex) {
        lastShownTabIndex = settledTabIndex
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onTabChanged(settledTabIndex)
    }
    val scope = rememberCoroutineScope()
    val existingEndpointRule = remember(key1 = endpointMocks) {
        endpointMocks.firstOrNull { it.enabled } ?: endpointMocks.firstOrNull()
    }
    var mockDraft by remember(key1 = existingEndpointRule?.id, key2 = endpointPath) {
        mutableStateOf(value = existingEndpointRule)
    }
    var inlineMockEnabled by remember(key1 = existingEndpointRule?.id, key2 = endpointPath) {
        mutableStateOf(value = existingEndpointRule?.enabled ?: false)
    }
    var pendingMockConflict by remember {
        mutableStateOf<Triple<MockRule, List<MockRule>, Boolean>?>(value = null)
    }
    val rawCharStep = 6_000
    var requestRawVisibleChars by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableIntStateOf(value = rawCharStep)
    }
    var responseRawVisibleChars by remember(key1 = log.id, key2 = resBodyKey) {
        mutableIntStateOf(value = rawCharStep)
    }
    var responseRawPagination by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    var requestTreeLoadMoreTrigger by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var responseTreeLoadMoreTrigger by remember(key1 = log.id, key2 = resBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var requestTreeExpandAllTrigger by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var responseTreeExpandAllTrigger by remember(key1 = log.id, key2 = resBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var requestIsTreeMode by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = true)
    }
    var responseIsTreeMode by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = true)
    }
    // Automatically stream BOTH Request and Response into compact byte-indexed trees on landing,
    // prioritizing the active tab first with zero parallel GC contention or AST explosion.
    LaunchedEffect(key1 = log.id, key2 = reqBodyKey, key3 = resBodyKey) {
        val reqBody = log.requestBody?.takeIf { it.isNotBlank() }
        val resBody = log.responseBody?.takeIf { it.isNotBlank() }
        val responseFirst = initialPagerPage == 2

        suspend fun streamPayload(
            raw: String?,
            onState: (CompactJsonTreeState) -> Unit,
        ) {
            if (raw == null) {
                onState(
                    if (isLoadingBodies) {
                        CompactJsonTreeState(isLoading = true, isComplete = false)
                    } else {
                        CompactJsonTreeState()
                    },
                )
                return
            }
            if (!isLikelyJsonBody(rawBody = raw)) {
                onState(
                    CompactJsonTreeState(
                        isLoading = false,
                        isComplete = true,
                        isInvalidJson = true,
                        bytesProcessed = raw.length,
                        totalBytes = raw.length,
                    ),
                )
                return
            }
            onState(
                CompactJsonTreeState(
                    isLoading = true,
                    isComplete = false,
                    bytesProcessed = 0,
                    totalBytes = raw.length,
                ),
            )
            val result = withContext(context = Dispatchers.Default) {
                CompactJsonTreeParser.parseStreaming(
                    raw = raw,
                    onProgress = { progressState ->
                        withContext(context = Dispatchers.Main.immediate) {
                            onState(progressState)
                        }
                    },
                )
            }
            onState(result)
        }

        if (responseFirst) {
            streamPayload(raw = resBody) { responseCompactState = it }
            streamPayload(raw = reqBody) { requestCompactState = it }
        } else {
            streamPayload(raw = reqBody) { requestCompactState = it }
            streamPayload(raw = resBody) { responseCompactState = it }
        }
    }
    val isPagerScrolling = remember(key1 = pagerState) { { pagerState.isScrollInProgress } }
    LaunchedEffect(
        key1 = requestRawPagination,
        key2 = requestPayloadLoading,
    ) {
        val (shown, total) = requestRawPagination
        if (!requestPayloadLoading && total > shown && total > 0) {
            snapshotFlow { !pagerState.isScrollInProgress }.first { it }
            delay(timeMillis = 32L)
            snapshotFlow { !pagerState.isScrollInProgress }.first { it }
            val step = maxOf(rawCharStep * 8, requestRawVisibleChars * 2)
                .coerceAtMost(maximumValue = 200_000)
            requestRawVisibleChars = (requestRawVisibleChars + step)
                .coerceAtLeast(minimumValue = rawCharStep)
        }
    }
    LaunchedEffect(
        key1 = responseRawPagination,
        key2 = responsePayloadLoading,
    ) {
        val (shown, total) = responseRawPagination
        if (!responsePayloadLoading && total > shown && total > 0) {
            snapshotFlow { !pagerState.isScrollInProgress }.first { it }
            delay(timeMillis = 32L)
            snapshotFlow { !pagerState.isScrollInProgress }.first { it }
            val step = maxOf(rawCharStep * 8, responseRawVisibleChars * 2)
                .coerceAtMost(maximumValue = 200_000)
            responseRawVisibleChars = (responseRawVisibleChars + step)
                .coerceAtLeast(minimumValue = rawCharStep)
        }
    }
    var requestTreeMatchCount by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf<Int?>(value = null)
    }
    var responseTreeMatchCount by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf<Int?>(value = null)
    }
    val isTabLocked = requestPayloadLoading || responsePayloadLoading
    @Suppress("ProduceStateDoesNotAssignValue")
    val effectiveSearchQuery by produceState(
        initialValue = state.searchQuery,
        key1 = state.searchQuery,
    ) {
        if (state.searchQuery.isBlank()) {
            value = ""
        } else {
            delay(timeMillis = 200L)
            value = state.searchQuery
        }
    }
    var activeMatchIndex by remember(
        key1 = effectiveSearchQuery.trim(),
        key2 = settledTabIndex,
    ) {
        mutableIntStateOf(value = 0)
    }
    var matchNavNonce by remember(
        key1 = effectiveSearchQuery.trim(),
        key2 = settledTabIndex,
    ) {
        mutableIntStateOf(value = 0)
    }

    val overviewListState = rememberLazyListState()
    val mockScrollState = rememberScrollState()
    val mockBodyScrollState = rememberScrollState()
    val mockBodyListState = rememberLazyListState()
    var mockBodySectionActive by remember(key1 = log.id) {
        mutableStateOf(value = false)
    }
    var mockBodyIsLarge by remember(key1 = log.id) {
        mutableStateOf(value = false)
    }
    val deeplinksListState = rememberLazyListState()
    val requestBodyListState = rememberLazyListState()
    val responseBodyListState = rememberLazyListState()
    val requestScrollState = rememberScrollState()
    val responseScrollState = rememberScrollState()
    val replayListState = rememberLazyListState()
    val isHydratingRequestBody = isLoadingBodies && (log.requestBody == null)
    val isHydratingResponseBody = isLoadingBodies && (log.responseBody == null)
    val hasRequestBody = !log.requestBody.isNullOrBlank() || isHydratingRequestBody
    val hasResponseBody = !log.responseBody.isNullOrBlank() || isHydratingResponseBody
    var requestBodyVisible by remember(key1 = log.id, key2 = hasRequestBody) {
        mutableStateOf(value = hasRequestBody)
    }
    var responseBodyVisible by remember(key1 = log.id, key2 = hasResponseBody) {
        mutableStateOf(value = hasResponseBody)
    }
    val activePageIndex = enabledTabIndices.getOrElse(index = settledTabIndex) { 0 }
    val activeListState = when (activePageIndex) {
        0 -> overviewListState
        1 -> if (hasRequestBody) requestBodyListState else null
        2 -> if (hasResponseBody) responseBodyListState else null
        3 -> if (mockBodySectionActive && mockBodyIsLarge) mockBodyListState else null
        4 -> deeplinksListState
        5 -> replayListState
        else -> null
    }
    val activeScrollState = when (activePageIndex) {
        1 -> if (!hasRequestBody) requestScrollState else null
        2 -> if (!hasResponseBody) responseScrollState else null
        3 -> when {
            mockBodySectionActive && !mockBodyIsLarge -> mockBodyScrollState
            !mockBodySectionActive -> mockScrollState
            else -> null
        }
        else -> null
    }
    val activeShowScrollbar = when (activePageIndex) {
        1 -> !hasRequestBody
        2 -> !hasResponseBody
        3 -> !mockBodySectionActive
        5 -> false
        else -> true
    }
    val activeShowJumpControls = when (activePageIndex) {
        0 -> false
        1 -> !hasRequestBody || requestBodyVisible
        2 -> !hasResponseBody || responseBodyVisible
        else -> true
    }

    val headerIconTint = palette.headerIconTint
    val isDetailLoading = isLoadingBodies || requestCompactState.isLoading || responseCompactState.isLoading || requestPayloadLoading || responsePayloadLoading
    CommonScaffold(
        title = "${log.method} ${log.path}",
        subtitle = log.host,
        palette = palette,
        isLoading = isDetailLoading,
        showScrollbar = activeShowScrollbar,
        showScrollJumpControls = activeShowJumpControls,
        listState = activeListState,
        scrollState = activeScrollState,
        subtitleLeading = {
            Icon(
                imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = null,
                tint = if (log.isHttps) {
                    if (palette.isDark) palette.success else palette.onPrimary
                } else {
                    palette.warning
                },
                modifier = Modifier.size(size = 12.dp),
            )
        },
        onBackClick = { onIntent(InspectorIntent.PopRoute) },
        actions = {
            NetworkDetailTopBarActions(
                showSearch = state.showSearch,
                isTabLocked = isTabLocked,
                canShare = canShare,
                headerIconTint = headerIconTint,
                onToggleSearch = { onEvent(NetworkDetailEvent.ToggleSearch) },
                onCopyCurl = { onEvent(NetworkDetailEvent.CopyCurl(log = log, onIntent = onIntent)) },
                onOpenShare = { onEvent(NetworkDetailEvent.OpenShareSheet) },
            )
        },
        headerBottomContent = {
            AnimatedVisibility(visible = state.showSearch) {
                CommonSearchField(
                    value = state.searchQuery,
                    onValueChange = { onEvent(NetworkDetailEvent.UpdateSearchQuery(query = it)) },
                    placeholder = stringResource(id = R.string.apptrace_detail_search_hint),
                    palette = palette,
                    autoFocus = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = if (palette.isDark) palette.surface else palette.primary)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            CommonTabBar(
                tabs = tabs.map { label -> CommonTabItem(label = label, enabled = true) },
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { idx ->
                    scope.launch { pagerState.scrollToPage(page = idx) }
                },
            )

            if (state.showSearch) {
                val trimmedQuery = effectiveSearchQuery.trim()

                val activeVisibleCharCap = when (settledTabIndex) {
                    1 -> requestRawVisibleChars
                    2 -> responseRawVisibleChars
                    else -> Int.MAX_VALUE
                }

                @Suppress("ProduceStateDoesNotAssignValue")
                val matchCount by produceState(
                    initialValue = if (trimmedQuery.isEmpty()) 0 else null,
                    key1 = log.id,
                    key2 = settledTabIndex,
                    key3 = Triple(
                        trimmedQuery,
                        activeVisibleCharCap,
                        (log.requestBody?.length ?: 0) to (log.responseBody?.length ?: 0),
                    ),
                ) {
                    value = NetworkDetailSearchCounter.countMatches(
                        log = log,
                        currentTabIndex = settledTabIndex,
                        trimmedQuery = trimmedQuery,
                        activeVisibleCharCap = activeVisibleCharCap,
                    )
                }
                val resolvedMatchCount = when {
                    settledTabIndex == 1 && requestTreeMatchCount != null -> requestTreeMatchCount
                        ?: 0

                    settledTabIndex == 2 && responseTreeMatchCount != null -> responseTreeMatchCount
                        ?: 0

                    else -> matchCount ?: 0
                }

                DetailSearchHeader(
                    searchQuery = state.searchQuery,
                    trimmedQuery = trimmedQuery,
                    matchCount = matchCount,
                    resolvedMatchCount = resolvedMatchCount,
                    activeMatchIndex = activeMatchIndex,
                    palette = palette,
                    onPreviousMatch = {
                        if (resolvedMatchCount > 0) {
                            activeMatchIndex = (activeMatchIndex - 1 + resolvedMatchCount) % resolvedMatchCount
                            matchNavNonce++
                        }
                    },
                    onNextMatch = {
                        if (resolvedMatchCount > 0) {
                            activeMatchIndex = (activeMatchIndex + 1) % resolvedMatchCount
                            matchNavNonce++
                        }
                    },
                )
            }
        },
        bottomBar = {
            val activeBottomTab = pagerState.currentPage
            if (activeBottomTab == 3 && endpointMocks.isEmpty() && inlineMockEnabled) {
                val canSave = mockDraft?.let { rule ->
                    rule.pathPattern.isNotBlank() &&
                            rule.method.isNotBlank() &&
                            rule.statusCode in 100..599 &&
                            rule.delayMs >= 0L
                } == true
                val matchingDraftRules = remember(key1 = mockDraft, key2 = allMockRules) {
                    val draftRule = mockDraft ?: return@remember emptyList()
                    findMatchingMockRules(rules = allMockRules, candidate = draftRule)
                }
                DetailMockSaveBar(
                    enabled = canSave && !isMockTabLocked,
                    palette = palette,
                    isAlreadySaved = matchingDraftRules.isNotEmpty(),
                    onUnsaveClick = {
                        matchingDraftRules.forEach { saved ->
                            onIntent(InspectorIntent.RemoveMockRule(id = saved.id))
                        }
                    },
                    onSaveClick = {
                        mockDraft?.let { rule ->
                            if (rule.enabled) {
                                val conflicts = findConflictingActiveMocks(
                                    target = rule,
                                    allRules = endpointMocks,
                                )
                                if (conflicts.isNotEmpty()) {
                                    pendingMockConflict = Triple(rule, conflicts, true)
                                } else {
                                    onIntent(InspectorIntent.AddMockRule(rule = rule))
                                }
                            } else {
                                onIntent(InspectorIntent.AddMockRule(rule = rule))
                            }
                        }
                    },
                )
            } else {
                val showFetchBar = shouldShowDetailFetchProgressBar(
                    isLoadingBodies = isLoadingBodies,
                    requestBody = log.requestBody,
                    responseBody = log.responseBody,
                    requestCompactState = requestCompactState,
                    responseCompactState = responseCompactState,
                )
                val reqIncomplete = !requestCompactState.isComplete || (isLoadingBodies && log.requestBody == null)
                val resIncomplete = !responseCompactState.isComplete || (isLoadingBodies && log.responseBody == null)
                val isReqRawPaginating = !requestIsTreeMode && requestRawPagination.second > requestRawPagination.first
                val isResRawPaginating = !responseIsTreeMode && responseRawPagination.second > responseRawPagination.first

                val activeIsRaw = when (activeBottomTab) {
                    1 -> isReqRawPaginating
                    2 -> isResRawPaginating
                    else -> false
                }
                if (activeIsRaw) {
                    val (shown, total) = if (activeBottomTab == 1) requestRawPagination else responseRawPagination
                    val progress = (shown.toFloat() / total.toFloat()).coerceIn(
                        minimumValue = 0f,
                        maximumValue = 1f,
                    )
                    val remainingBytes = (total - shown).toLong().coerceAtLeast(minimumValue = 0L)
                    DetailFetchProgressBar(
                        progress = progress,
                        countLabel = "${AppTraceFormat.bytes(size = shown.toLong())} / ${AppTraceFormat.bytes(size = total.toLong())}",
                        downloadedLabel = AppTraceFormat.bytes(size = shown.toLong()),
                        remainingLabel = AppTraceFormat.bytes(size = remainingBytes),
                        palette = palette,
                    )
                } else if (showFetchBar) {
                    val reqTotal = (requestCompactState.totalBytes.takeIf { it > 0 } ?: log.requestBody?.length ?: 0).toLong()
                    val resTotal = (responseCompactState.totalBytes.takeIf { it > 0 } ?: log.responseBody?.length ?: 0).toLong()
                    val reqDone = requestCompactState.bytesProcessed.toLong().coerceIn(0L, reqTotal)
                    val resDone = responseCompactState.bytesProcessed.toLong().coerceIn(0L, resTotal)

                    val (downloadedBytes, totalBytes) = when {
                        activeBottomTab == 1 && reqIncomplete && reqTotal > 0L -> reqDone to reqTotal
                        activeBottomTab == 2 && resIncomplete && resTotal > 0L -> resDone to resTotal
                        else -> (reqDone + resDone) to (reqTotal + resTotal)
                    }
                    val progress = if (totalBytes > 0L) {
                        (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(
                            minimumValue = 0f,
                            maximumValue = 1f,
                        )
                    } else {
                        0f
                    }
                    val remainingBytes = (totalBytes - downloadedBytes).coerceAtLeast(minimumValue = 0L)
                    val countLabel = if (totalBytes > 0L) {
                        "${AppTraceFormat.bytes(size = downloadedBytes)} / ${AppTraceFormat.bytes(size = totalBytes)}"
                    } else {
                        ""
                    }
                    DetailFetchProgressBar(
                        progress = progress,
                        countLabel = countLabel,
                        downloadedLabel = AppTraceFormat.bytes(size = downloadedBytes),
                        remainingLabel = AppTraceFormat.bytes(size = remainingBytes),
                        palette = palette,
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = true,
                beyondViewportPageCount = 0,
                modifier = Modifier.weight(weight = 1f),
            ) { pagerPage ->
                val page = enabledTabIndices.getOrElse(index = pagerPage) { 0 }

                if (page == 1 || page == 2) {
                    val isRequest = page == 1

                    PayloadTabScreen(
                        label = if (isRequest) "Request" else "Response",
                        headers = if (isRequest) log.requestHeaders else log.responseHeaders,
                        body = if (isRequest) log.requestBody else log.responseBody,
                        error = if (isRequest) null else log.error,
                        searchQuery = effectiveSearchQuery,
                        palette = palette,
                        onIntent = onIntent,
                        onNavigateToTab = { idx ->
                            scope.launch { pagerState.scrollToPage(page = idx) }
                        },
                        isHydratingBody = if (isRequest) isHydratingRequestBody else isHydratingResponseBody,
                        isLoadingBodies = isLoadingBodies,
                        outerScrollState = if (isRequest) requestScrollState else responseScrollState,
                        bodyListState = if (isRequest) requestBodyListState else responseBodyListState,
                        onBodyVisibilityChange = { visible ->
                            if (isRequest) {
                                requestBodyVisible = visible
                            } else {
                                responseBodyVisible = visible
                            }
                        },
                        showBodyScrollbar = true,
                        rawVisibleCharCount = if (isRequest) requestRawVisibleChars else responseRawVisibleChars,
                        onRawPaginationChange = { shown, total ->
                            if (isRequest) {
                                requestRawPagination = shown to total
                            } else {
                                responseRawPagination = shown to total
                            }
                        },
                        activeMatchIndex = activeMatchIndex,
                        matchNavNonce = matchNavNonce,
                        onLoadingChange = { loading ->
                            if (isRequest) {
                                requestPayloadLoading = loading
                            } else {
                                responsePayloadLoading = loading
                            }
                        },
                        onTreeMatchCountChange = { count ->
                            if (isRequest) {
                                requestTreeMatchCount = count
                            } else {
                                responseTreeMatchCount = count
                            }
                        },
                        onTreePaginationChange = { shown, total ->
                            if (isRequest) {
                                requestTreePagination = shown to total
                            } else if (total > 0 || !isLoadingBodies) {
                                responseTreePagination = shown to total
                            }
                        },
                        onTreeFlatteningChange = { flattening ->
                            if (isRequest) {
                                requestTreeFlattening = flattening
                            } else {
                                responseTreeFlattening = flattening
                            }
                        },
                        treeLoadMoreTrigger = if (isRequest) requestTreeLoadMoreTrigger else responseTreeLoadMoreTrigger,
                        treeExpandAllTrigger = if (isRequest) requestTreeExpandAllTrigger else responseTreeExpandAllTrigger,
                        autoPaginate = true,
                        pageLimitsOverride = if (isRequest) requestTreePageLimits else responseTreePageLimits,
                        compactJsonState = if (isRequest) requestCompactState else responseCompactState,
                        isScrolling = isPagerScrolling,
                        onViewModeChange = { isTree ->
                            if (isRequest) {
                                requestIsTreeMode = isTree
                            } else {
                                responseIsTreeMode = isTree
                            }
                        },
                    )
                    return@HorizontalPager
                }

                if (page == 4) {
                    DeeplinksTabContent(
                        deeplinks = detectedDeeplinks,
                        palette = palette,
                        onIntent = onIntent,
                        listState = deeplinksListState,
                        isLoading = isLoadingBodies && (log.responseBody == null),
                        modifier = Modifier.fillMaxSize(),
                    )
                    return@HorizontalPager
                }

                if (page == 5) {
                    ReplayTabContent(
                        log = log,
                        replayLog = replayLog,
                        palette = palette,
                        listState = replayListState,
                        isActiveTab = isReplayTabActive,
                        modifier = Modifier.fillMaxSize(),
                    )
                    return@HorizontalPager
                }

                if (page == 3) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(all = 16.dp),
                    ) {
                        DetailMockTabContent(
                            log = log,
                            endpointPath = endpointPath,
                            existingRule = existingEndpointRule,
                            endpointMocks = endpointMocks,
                            palette = palette,
                            isMockToggleDisabled = isMockTabLocked,
                            fillAvailableHeight = true,
                            outerScrollState = mockScrollState,
                            bodyScrollState = mockBodyScrollState,
                            bodyListState = mockBodyListState,
                            onBodySectionActiveChanged = { active ->
                                mockBodySectionActive = active
                            },
                            onLargeBodyChanged = { isLarge ->
                                mockBodyIsLarge = isLarge
                            },
                            onDraftChanged = { draft -> mockDraft = draft },
                            onEnabledChanged = { enabled ->
                                inlineMockEnabled = enabled
                            },
                            onToggleExisting = { id ->
                                onEvent(
                                    NetworkDetailEvent.ToggleMock(
                                        id = id,
                                        onIntent = onIntent,
                                    ),
                                )
                            },
                            onRequestToggleRule = { rule, wantEnabled ->
                                if (wantEnabled) {
                                    val conflicts = findConflictingActiveMocks(
                                        target = rule,
                                        allRules = endpointMocks,
                                    )
                                    if (conflicts.isNotEmpty()) {
                                        pendingMockConflict = Triple(rule, conflicts, false)
                                    } else {
                                        onEvent(
                                            NetworkDetailEvent.ToggleMock(
                                                id = rule.id,
                                                onIntent = onIntent,
                                            ),
                                        )
                                    }
                                } else {
                                    onEvent(
                                        NetworkDetailEvent.ToggleMock(
                                            id = rule.id,
                                            onIntent = onIntent,
                                        ),
                                    )
                                }
                            },
                            onEditRule = { rule ->
                                onEvent(
                                    NetworkDetailEvent.EditMock(
                                        rule = rule,
                                        onIntent = onIntent,
                                    ),
                                )
                            },
                            onAddAnotherMock = {
                                onEvent(
                                    NetworkDetailEvent.CreateMockFromResponse(
                                        log = log,
                                        onIntent = onIntent,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    return@HorizontalPager
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = overviewListState,
                        contentPadding = PaddingValues(all = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        overviewTabContent(
                            log = log,
                            palette = palette,
                            onIntent = onIntent,
                            canShare = canShare,
                            onOpenShare = { onEvent(NetworkDetailEvent.OpenShareSheet) },
                            classicMode = false,
                        )
                    }
                }
            }
        }
    }

    NetworkDetailBottomSheets(
        log = log,
        replayLog = replayLog,
        showShareSheet = state.showShareSheet,
        pendingMockConflict = pendingMockConflict,
        shareText = shareText,
        palette = palette,
        onDismissShareSheet = { onEvent(NetworkDetailEvent.DismissShareSheet) },
        onDismissConflictSheet = { pendingMockConflict = null },
        onEvent = onEvent,
        onIntent = onIntent,
    )
}

@Preview(
    name = "NetworkDetailContent — AppTrace",
    showBackground = true,
    widthDp = 412,
    heightDp = 760
)
@Composable
private fun NetworkDetailContentAppTracePreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(),
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            shareText = log.toShareText(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(
    name = "NetworkDetailContent — Chucker Classic",
    showBackground = true,
    widthDp = 412,
    heightDp = 760
)
@Composable
private fun NetworkDetailContentChuckerClassicPreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(showSearch = true, searchQuery = "error"),
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            shareText = log.toShareText(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

/**
 * Returns true only while response data is actively loading, parsing, or paginating.
 * Completed requests with no response body (e.g., offline, timeout, or 204) stay unlocked.
 */
internal fun resolveMockTabLocked(
    isLoadingBodies: Boolean,
    responseBody: String?,
    responsePayloadLoading: Boolean,
    responseTreePagination: Pair<Int, Int>,
): Boolean {
    if (isLoadingBodies && responseBody == null) return true
    if (responseBody.isNullOrBlank()) return false
    val isResponsePaginating = responseTreePagination.second < 0 ||
        (responseTreePagination.second > 0 && responseTreePagination.first < responseTreePagination.second)
    return responsePayloadLoading || isResponsePaginating
}

/**
 * Returns true as soon as body hydration or compact JSON streaming begins for either payload,
 * and stays true until both request and response payloads finish loading.
 */
internal fun shouldShowDetailFetchProgressBar(
    isLoadingBodies: Boolean,
    requestBody: String?,
    responseBody: String?,
    requestCompactState: CompactJsonTreeState,
    responseCompactState: CompactJsonTreeState,
): Boolean {
    val reqIncomplete = !requestCompactState.isComplete || (isLoadingBodies && requestBody == null)
    val resIncomplete = !responseCompactState.isComplete || (isLoadingBodies && responseBody == null)
    return reqIncomplete || resIncomplete
}
