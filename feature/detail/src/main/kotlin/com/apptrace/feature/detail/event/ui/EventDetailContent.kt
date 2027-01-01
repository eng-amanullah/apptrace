package com.apptrace.feature.detail.event.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import android.os.Build
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.components.CommonMultiModeJsonViewer
import com.apptrace.core.ui.components.parseCommonJsonIfValid
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.detail.event.contract.EventDetailEvent
import com.apptrace.feature.detail.event.contract.EventDetailState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Pure stateless UI for the ANR, Crash, and Event Detail screen matching
 * `AppTrace - ANR & Crash Detail (Minimal)`, HTML 23 (`Stack Trace`), and HTML 24 (`Threads`) 1:1.
 */
@Composable
fun EventDetailContent(
    event: TraceEvent,
    state: EventDetailState,
    initialTabIndex: Int = 0,
    palette: AppTracePalette,
    onTabChanged: (index: Int) -> Unit = {},
    onEvent: (event: EventDetailEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val headerIconTint = palette.headerIconTint
    val isCrashOrAnr = event.type == TraceEventType.CRASH || event.type == TraceEventType.ANR
    val hasStackTrace = !event.stackTrace.isNullOrBlank()
    val showStackTab = isCrashOrAnr || hasStackTrace
    val showThreadsTab = isCrashOrAnr
    val tabKeys = remember(key1 = showStackTab, key2 = showThreadsTab) {
        buildList {
            add("summary")
            if (showStackTab) add("stack")
            if (showThreadsTab) add("threads")
        }
    }
    val summaryLabel = stringResource(id = R.string.apptrace_detail_summary)
    val stackLabel = stringResource(id = R.string.apptrace_detail_stack_trace)
    val threadsLabel = stringResource(id = R.string.apptrace_detail_threads)
    val tabs = tabKeys.map { key ->
        when (key) {
            "stack" -> stackLabel
            "threads" -> threadsLabel
            else -> summaryLabel
        }
    }
    val pagerState = rememberPagerState(
        initialPage = initialTabIndex.coerceIn(minimumValue = 0, maximumValue = (tabs.size - 1).coerceAtLeast(0)),
        pageCount = { tabs.size },
    )
    LaunchedEffect(key1 = pagerState.currentPage) {
        onTabChanged(pagerState.currentPage)
    }
    val context = LocalContext.current
    val typeLabel = when (event.type) {
        TraceEventType.ANR -> stringResource(id = R.string.apptrace_event_type_anr)
        TraceEventType.CRASH -> stringResource(id = R.string.apptrace_event_type_crash)
        TraceEventType.EVENT -> stringResource(id = R.string.apptrace_event_type_event, event.type.badgeLabel)
    }
    val typeColor = when (event.type) {
        TraceEventType.CRASH, TraceEventType.ANR -> palette.error
        TraceEventType.EVENT -> palette.info
    }
    val appVersionLabel = remember(key1 = context) {
        runCatching {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val versionName = packageInfo.versionName.orEmpty().ifBlank { "—" }
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
            "$versionName ($versionCode)"
        }.getOrDefault(defaultValue = "—")
    }
    val deviceOsLabel = remember {
        "${Build.MANUFACTURER.replaceFirstChar { it.uppercaseChar() }} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    }
    val formattedTimestamp = remember(key1 = event.timestampMillis) {
        AppTraceFormat.javaDateTime(epochMillis = event.timestampMillis)
    }
    val heapSummary = remember {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
        val maxMb = rt.maxMemory() / (1024L * 1024L)
        "$usedMb MB / $maxMb MB heap"
    }
    val allStackLines = remember(key1 = event.stackTrace) {
        event.stackTrace
            .orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .toList()
    }
    val appStackLines = remember(key1 = allStackLines) {
        allStackLines.filter { line -> isAppFrame(line = line) }
    }
    val topFrames = remember(key1 = allStackLines, key2 = event.details) {
        when {
            allStackLines.isNotEmpty() -> allStackLines
                .map { line -> line.trim() }
                .filter { line -> line.startsWith(prefix = "at ") }
                .take(n = 2)
                .joinToString(separator = "\n")

            !event.details.isNullOrBlank() -> event.details.orEmpty()
            else -> ""
        }
    }
    val titleText = if (event.blockedMs != null) {
        val msText = NumberFormat.getIntegerInstance(Locale.US).format(event.blockedMs)
        "${event.type.badgeLabel} • ${event.title} ($msText ms)"
    } else {
        "${event.type.badgeLabel} • ${event.title}"
    }

    val rawPayload = remember(key1 = event.details, key2 = event.subtitle, key3 = isCrashOrAnr) {
        when {
            !event.details.isNullOrBlank() -> event.details
            !isCrashOrAnr && event.subtitle.isNotBlank() -> event.subtitle
            else -> null
        }
    }
    val parsedJson = remember(key1 = rawPayload) {
        parseCommonJsonIfValid(raw = rawPayload)
    }
    val eventProperties = remember(key1 = rawPayload, key2 = parsedJson) {
        if (parsedJson == null) parseEventProperties(raw = rawPayload) else emptyList()
    }
    val showSubtitleAsRow = event.subtitle.isNotBlank() &&
        (isCrashOrAnr || (parsedJson == null && eventProperties.isEmpty()) || !event.details.isNullOrBlank())

    var appFramesOnly by rememberSaveable(event.id) { mutableStateOf(value = false) }
    var threadFilter by rememberSaveable(event.id) { mutableIntStateOf(value = 0) }
    var expandedThreadId by rememberSaveable(event.id) { mutableStateOf<Long?>(value = null) }
    val threads = remember(key1 = event.id, key2 = showThreadsTab) {
        if (showThreadsTab) captureThreadsSnapshot() else emptyList()
    }
    val activeExpandedThreadId = expandedThreadId ?: threads.firstOrNull()?.id

    val summaryListState = rememberLazyListState()
    val stackListState = rememberLazyListState()
    val threadsListState = rememberLazyListState()
    val activePageKey = tabKeys.getOrElse(pagerState.currentPage) { "summary" }
    val activeListState = when (activePageKey) {
        "stack" -> stackListState
        "threads" -> threadsListState
        else -> summaryListState
    }
    val displayedStackLines = remember(
        key1 = appFramesOnly,
        key2 = appStackLines,
        key3 = allStackLines,
    ) {
        if (appFramesOnly) appStackLines else allStackLines
    }
    val filteredThreads = remember(key1 = threadFilter, key2 = threads) {
        when (threadFilter) {
            1 -> threads.filter { it.stateLabel == "BLOCKED" }
            2 -> threads.filter { it.stateLabel == "RUNNABLE" }
            else -> threads
        }
    }
    val (activeCopyLabel, activeCopyText) = remember(
        activePageKey,
        event,
        summaryLabel,
        stackLabel,
        threadsLabel,
        displayedStackLines,
        filteredThreads,
    ) {
        resolveEventDetailCopyPayload(
            pageKey = activePageKey,
            event = event,
            summaryLabel = summaryLabel,
            stackLabel = stackLabel,
            threadsLabel = threadsLabel,
            displayedStackLines = displayedStackLines,
            filteredThreads = filteredThreads,
        )
    }
    val canCopyActiveTab = activeCopyText.isNotBlank()

    CommonScaffold(
        title = titleText,
        palette = palette,
        showScrollJumpControls = true,
        listState = activeListState,
        onBackClick = { onEvent(EventDetailEvent.Close(onIntent = onIntent)) },
        actions = {
            IconButton(
                onClick = {
                    onEvent(
                        EventDetailEvent.CopyStackTrace(
                            stackTrace = activeCopyText,
                            label = activeCopyLabel,
                            onIntent = onIntent,
                        ),
                    )
                },
                enabled = canCopyActiveTab,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_action_copy),
                    tint = headerIconTint.copy(alpha = if (canCopyActiveTab) 1f else 0.4f),
                )
            }
            IconButton(
                onClick = { onEvent(EventDetailEvent.Share(event = event, onIntent = onIntent)) },
                enabled = state.canShare,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(id = R.string.apptrace_action_share),
                    tint = headerIconTint.copy(alpha = if (state.canShare) 1f else 0.4f),
                )
            }
        },
        headerBottomContent = {
            if (tabs.size > 1) {
                CommonTabBar(
                    tabs = tabs.map { label -> CommonTabItem(label = label) },
                    selectedIndex = pagerState.currentPage,
                    palette = palette,
                    onTabSelected = { index ->
                        scope.launch { pagerState.scrollToPage(page = index) }
                    },
                )
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) { page ->
            val pageKey = tabKeys.getOrElse(page) { "summary" }
            when (pageKey) {
                // SUMMARY TAB
                "summary" -> {
                    LazyColumn(
                        state = summaryListState,
                        contentPadding = PaddingValues(all = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                            item(key = "event_summary_grid") {
                                Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                                    SummaryGridRow(
                                        label = stringResource(id = R.string.apptrace_event_label_type),
                                        value = typeLabel,
                                        palette = palette,
                                        valueColor = typeColor,
                                        valueBold = true,
                                    )
                                    SummaryGridRow(
                                        label = stringResource(
                                            id = if (isCrashOrAnr) {
                                                R.string.apptrace_event_label_reason
                                            } else {
                                                R.string.apptrace_event_label_event
                                            },
                                        ),
                                        value = event.title,
                                        palette = palette,
                                    )
                                    if (showSubtitleAsRow) {
                                        SummaryGridRow(
                                            label = stringResource(
                                                id = if (isCrashOrAnr) {
                                                    R.string.apptrace_event_label_screen
                                                } else {
                                                    R.string.apptrace_event_label_message
                                                },
                                            ),
                                            value = event.subtitle,
                                            palette = palette,
                                            useMonospace = true,
                                        )
                                    }
                                    if (event.meta.isNotBlank()) {
                                        SummaryGridRow(
                                            label = stringResource(
                                                id = if (isCrashOrAnr) {
                                                    R.string.apptrace_event_label_thread
                                                } else {
                                                    R.string.apptrace_event_label_source
                                                },
                                            ),
                                            value = event.meta,
                                            palette = palette,
                                        )
                                    }
                                    event.blockedMs?.let { blockedMs ->
                                        val formatted = NumberFormat.getIntegerInstance(Locale.US)
                                            .format(blockedMs)
                                        SummaryGridRow(
                                            label = stringResource(id = R.string.apptrace_event_label_blocked_for),
                                            value = "$formatted ms",
                                            palette = palette,
                                            topPadding = 8.dp,
                                        )
                                    }
                                    SummaryGridRow(
                                        label = stringResource(id = R.string.apptrace_event_label_timestamp),
                                        value = formattedTimestamp,
                                        palette = palette,
                                        topPadding = if (event.blockedMs == null) 8.dp else 0.dp,
                                    )
                                    SummaryGridRow(
                                        label = stringResource(id = R.string.apptrace_event_label_app_version),
                                        value = appVersionLabel,
                                        palette = palette,
                                        topPadding = 8.dp,
                                    )
                                    SummaryGridRow(
                                        label = stringResource(id = R.string.apptrace_event_label_device_os),
                                        value = deviceOsLabel,
                                        palette = palette,
                                    )
                                    if (isCrashOrAnr) {
                                        SummaryGridRow(
                                            label = stringResource(id = R.string.apptrace_event_label_memory),
                                            value = heapSummary,
                                            palette = palette,
                                        )
                                    }
                                }
                            }

                            if (parsedJson != null && !rawPayload.isNullOrBlank()) {
                                item(key = "event_json_tree") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = palette.outlineVariant,
                                        )
                                        Text(
                                            text = stringResource(id = R.string.apptrace_event_payload_tree),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                        CommonMultiModeJsonViewer(
                                            jsonText = rawPayload,
                                            stateKey = "event_${event.id}",
                                            palette = palette,
                                            onCopy = { text ->
                                                onIntent(
                                                    InspectorIntent.CopyText(
                                                        label = event.title,
                                                        text = text,
                                                    ),
                                                )
                                            },
                                            onCopyNode = { label, value ->
                                                onIntent(
                                                    InspectorIntent.CopyText(
                                                        label = label,
                                                        text = value,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            } else if (eventProperties.isNotEmpty()) {
                                item(key = "event_properties") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = palette.outlineVariant,
                                        )
                                        Text(
                                            text = stringResource(id = R.string.apptrace_event_properties),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(size = 10.dp),
                                            color = palette.surfaceContainerLow,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = palette.outlineVariant.copy(alpha = 0.7f),
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            SelectionContainer {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                                    modifier = Modifier.padding(all = 12.dp),
                                                ) {
                                                    eventProperties.forEach { (key, value) ->
                                                        SummaryGridRow(
                                                            label = key,
                                                            value = value,
                                                            palette = palette,
                                                            useMonospace = true,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (topFrames.isNotEmpty()) {
                                item(key = "event_top_frame") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = palette.outlineVariant,
                                        )
                                        Text(
                                            text = if (event.type == TraceEventType.EVENT) {
                                                stringResource(id = R.string.apptrace_db_details)
                                            } else {
                                                stringResource(id = R.string.apptrace_event_top_blocking_frame)
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                        Text(
                                            text = topFrames,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = if (event.type == TraceEventType.EVENT) {
                                                palette.onSurfaceVariant
                                            } else {
                                                typeColor
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                }

                // STACK TRACE TAB (HTML 23)
                "stack" -> {
                    val displayedLines = if (appFramesOnly) appStackLines else allStackLines
                    LazyColumn(
                        state = stackListState,
                        contentPadding = PaddingValues(all = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                            item(key = "stack_toolbar") {
                                Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                                            FilterPillButton(
                                                label = stringResource(
                                                    id = R.string.apptrace_event_all_frames_count,
                                                    allStackLines.size,
                                                ),
                                                active = !appFramesOnly,
                                                palette = palette,
                                                onClick = { appFramesOnly = false },
                                            )
                                            FilterPillButton(
                                                label = stringResource(
                                                    id = R.string.apptrace_event_app_only_count,
                                                    appStackLines.size,
                                                ),
                                                active = appFramesOnly,
                                                palette = palette,
                                                onClick = { appFramesOnly = true },
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                onEvent(
                                                    EventDetailEvent.CopyStackTrace(
                                                        stackTrace = displayedLines.joinToString(
                                                            separator = "\n"
                                                        ),
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            },
                                            contentPadding = PaddingValues(
                                                horizontal = 8.dp,
                                                vertical = 4.dp
                                            ),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                tint = palette.primary,
                                                modifier = Modifier
                                                    .padding(end = 4.dp)
                                                    .size(size = 16.dp),
                                            )
                                            Text(
                                                text = stringResource(id = R.string.apptrace_payload_copy),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.primary,
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = palette.outlineVariant.copy(alpha = 0.6f),
                                    )
                                }
                            }

                            item(key = "stack_thread_header") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = event.meta.ifBlank { "\"main\" Runnable" },
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = palette.onSurface,
                                    )
                                    Text(
                                        text = stringResource(
                                            id = when (event.type) {
                                                TraceEventType.ANR -> R.string.apptrace_event_badge_blocked
                                                TraceEventType.CRASH -> R.string.apptrace_event_badge_crash
                                                TraceEventType.EVENT -> R.string.apptrace_event_badge_event
                                            },
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = typeColor,
                                    )
                                }
                            }

                            item(key = "stack_body") {
                                Surface(
                                    shape = RoundedCornerShape(size = 8.dp),
                                    color = palette.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (displayedLines.isEmpty()) {
                                        CommonEmptyState(
                                            icon = Icons.Rounded.BugReport,
                                            title = stringResource(
                                                id = if (appFramesOnly) {
                                                    R.string.apptrace_event_no_app_frames
                                                } else {
                                                    R.string.apptrace_event_no_stack_trace
                                                },
                                            ),
                                            subtitle = stringResource(
                                                id = if (appFramesOnly) {
                                                    R.string.apptrace_event_switch_all_frames
                                                } else {
                                                    R.string.apptrace_event_no_stack_captured
                                                },
                                            ),
                                            palette = palette,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(all = 16.dp),
                                        )
                                    } else {
                                        SelectionContainer {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(all = 12.dp),
                                            ) {
                                                displayedLines.forEach { line ->
                                                    val highlighted = isAppFrame(line = line)
                                                    Text(
                                                        text = line.trim(),
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 12.sp,
                                                        lineHeight = 18.sp,
                                                        fontWeight = if (highlighted) {
                                                            FontWeight.SemiBold
                                                        } else {
                                                            FontWeight.Normal
                                                        },
                                                        color = if (highlighted) {
                                                            typeColor
                                                        } else {
                                                            palette.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!event.details.isNullOrBlank()) {
                                item(key = "stack_lock_info") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = palette.outlineVariant.copy(alpha = 0.6f),
                                        )
                                        Text(
                                            text = stringResource(id = R.string.apptrace_event_waiting_lock_info),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.6.sp,
                                            color = palette.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(size = 8.dp),
                                            color = palette.errorSoft,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = palette.error.copy(alpha = 0.3f),
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = event.details.orEmpty(),
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                color = palette.error,
                                                modifier = Modifier.padding(all = 12.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                }

                // THREADS TAB (HTML 24)
                "threads" -> {
                    val blockedCount = threads.count { it.stateLabel == "BLOCKED" }
                    val runnableCount = threads.count { it.stateLabel == "RUNNABLE" }
                    val waitingCount = threads.count { it.stateLabel == "WAITING" }
                    val filteredThreads = when (threadFilter) {
                        1 -> threads.filter { it.stateLabel == "BLOCKED" }
                        2 -> threads.filter { it.stateLabel == "RUNNABLE" }
                        else -> threads
                    }
                    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

                    LazyColumn(
                        state = threadsListState,
                        contentPadding = PaddingValues(all = 0.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                            item(key = "threads_header") {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.apptrace_event_threads_summary,
                                            threads.size,
                                            blockedCount,
                                            runnableCount,
                                            waitingCount,
                                        ),
                                        fontSize = 12.sp,
                                        color = palette.onSurfaceVariant,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                        modifier = Modifier.horizontalScroll(state = rememberScrollState()),
                                    ) {
                                        FilterPillButton(
                                            label = stringResource(
                                                id = R.string.apptrace_event_threads_all,
                                                threads.size,
                                            ),
                                            active = threadFilter == 0,
                                            palette = palette,
                                            onClick = { threadFilter = 0 },
                                        )
                                        FilterPillButton(
                                            label = stringResource(
                                                id = R.string.apptrace_event_threads_blocked,
                                                blockedCount,
                                            ),
                                            active = threadFilter == 1,
                                            palette = palette,
                                            onClick = { threadFilter = 1 },
                                        )
                                        FilterPillButton(
                                            label = stringResource(
                                                id = R.string.apptrace_event_threads_runnable,
                                                runnableCount,
                                            ),
                                            active = threadFilter == 2,
                                            palette = palette,
                                            onClick = { threadFilter = 2 },
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = dividerColor)
                            }

                            itemsIndexed(
                                items = filteredThreads,
                                key = { _, thread -> "thread_${thread.id}" },
                            ) { _, thread ->
                                val isExpanded = thread.id == activeExpandedThreadId
                                val statusColor = when (thread.stateLabel) {
                                    "BLOCKED" -> palette.error
                                    "RUNNABLE" -> palette.success
                                    else -> palette.onSurfaceVariant
                                }
                                val titleColor = if (thread.stateLabel == "BLOCKED") {
                                    palette.error
                                } else {
                                    palette.onSurface
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = if (isExpanded) {
                                                palette.surfaceContainerLow.copy(alpha = 0.6f)
                                            } else {
                                                palette.surface
                                            },
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedThreadId =
                                                    if (isExpanded) -1L else thread.id
                                            }
                                            .padding(
                                                horizontal = 16.dp,
                                                vertical = 12.dp
                                            ),
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                                            modifier = Modifier
                                                .weight(weight = 1f)
                                                .padding(end = 12.dp),
                                        ) {
                                            Text(
                                                text = "${thread.name} (tid=${thread.id}, prio=${thread.priority})",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = titleColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (thread.topFrame.isNotEmpty()) {
                                                Text(
                                                    text = thread.topFrame,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    color = palette.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Text(
                                            text = thread.stateLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusColor,
                                        )
                                    }

                                    if (isExpanded && thread.frames.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(size = 8.dp),
                                            color = palette.surface,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = dividerColor
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = 16.dp,
                                                    end = 16.dp,
                                                    bottom = 12.dp
                                                ),
                                        ) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(all = 8.dp),
                                            ) {
                                                thread.frames.forEach { frame ->
                                                    val isApp = isAppFrame(line = frame)
                                                    Text(
                                                        text = frame,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 12.sp,
                                                        color = if (isApp) {
                                                            palette.error
                                                        } else {
                                                            palette.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = dividerColor)
                            }
                        }
                }
            }
        }
    }
}

@Preview(
    name = "EventDetailContent — Crash Light",
    showBackground = true,
    widthDp = 412,
    heightDp = 760,
)
@Composable
private fun EventDetailContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        EventDetailContent(
            event = PreviewSampleData.crashEvent,
            state = EventDetailState(
                shareText = PreviewSampleData.crashEvent.toShareText(),
                canShare = true,
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(
    name = "EventDetailContent — Crash Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 760,
)
@Composable
private fun EventDetailContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        EventDetailContent(
            event = PreviewSampleData.crashEvent,
            state = EventDetailState(
                shareText = PreviewSampleData.crashEvent.toShareText(),
                canShare = true,
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

/**
 * Resolves the clipboard label and text strictly for the currently selected Event Detail tab.
 */
internal fun resolveEventDetailCopyPayload(
    pageKey: String,
    event: TraceEvent,
    summaryLabel: String,
    stackLabel: String,
    threadsLabel: String,
    displayedStackLines: List<String>,
    filteredThreads: List<ThreadSnapshot>,
): Pair<String, String> = when (pageKey) {
    "stack" -> stackLabel to displayedStackLines.joinToString(separator = "\n")
    "threads" -> threadsLabel to formatThreadsForCopy(threads = filteredThreads)
    else -> summaryLabel to event.copy(stackTrace = null).toShareText()
}
