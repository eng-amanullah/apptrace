package com.apptrace.feature.detail.network.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.ItemPosition
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.contract.NetworkDetailState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.buildNetworkShareText
import com.apptrace.feature.inspector.utils.rememberHydratedNetworkLog
import com.apptrace.feature.inspector.utils.rememberRedactedNetworkLog

/**
 * Stateful Route for the Network Detail screen.
 * Owns [NetworkDetailViewModel], collects state, and delegates pure UI rendering to [NetworkDetailContent].
 */
@Composable
fun NetworkDetailScreen(
    log: NetworkLog,
    mockRules: List<MockRule>,
    initialTabIndex: Int = 0,
    redactSensitiveHeaders: Boolean = false,
    redactedHeaders: Set<String> = AppTraceConstants.DEFAULT_REDACTED_HEADERS,
    palette: AppTracePalette,
    itemPosition: ItemPosition = ItemPosition.CENTER,
    loadBodies: (suspend (NetworkLog) -> NetworkLog)? = null,
    onIntent: (intent: InspectorIntent) -> Unit,
    viewModel: NetworkDetailViewModel = viewModel(),
) {
    var initialized by rememberSaveable(key = log.id) { mutableStateOf(value = false) }
    LaunchedEffect(key1 = log.id) {
        if (!initialized) {
            initialized = true
            viewModel.resetUiState()
        }
    }
    val collectedState by viewModel.state.collectAsState()
    val state = if (initialized) collectedState else NetworkDetailState()
    val hydrated = rememberHydratedNetworkLog(log = log, loadBodies = loadBodies)
    val resolvedLog = rememberRedactedNetworkLog(
        log = hydrated.log,
        redactSensitiveHeaders = redactSensitiveHeaders,
        redactedHeaders = redactedHeaders,
    )
    val endpointPath = remember(key1 = resolvedLog.path) {
        viewModel.endpointPathFor(log = resolvedLog)
    }
    val endpointMocks = remember(
        key1 = mockRules,
        key2 = resolvedLog.method,
        key3 = resolvedLog.url,
    ) {
        viewModel.mocksForEndpoint(log = resolvedLog, allRules = mockRules)
    }

    // Only build the full share text (which can be multi-MB) when the share sheet is opened.
    @Suppress("ProduceStateDoesNotAssignValue")
    val shareText by produceState(
        initialValue = "",
        keys = arrayOf<Any?>(
            state.showShareSheet,
            resolvedLog.id,
            resolvedLog.responseBody?.length,
            redactSensitiveHeaders,
        ),
    ) {
        if (!state.showShareSheet) {
            value = ""
            return@produceState
        }
        value = buildNetworkShareText(log = resolvedLog)
    }

    NetworkDetailContent(
        log = resolvedLog,
        replayLog = hydrated.log,
        state = state,
        initialTabIndex = initialTabIndex,
        endpointPath = endpointPath,
        endpointMocks = endpointMocks,
        allMockRules = mockRules,
        shareText = shareText,
        isLoadingBodies = hydrated.isLoadingBodies,
        palette = palette,
        itemPosition = itemPosition,
        onTabChanged = { index ->
            onIntent(InspectorIntent.SelectNetworkDetailTab(logId = resolvedLog.id, tabIndex = index))
        },
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
