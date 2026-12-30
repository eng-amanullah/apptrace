package com.apptrace.feature.inspector.ui

import com.apptrace.core.common.constants.AppTraceConstants

import androidx.lifecycle.ViewModel
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.contract.InspectorHubEvent
import com.apptrace.feature.inspector.contract.InspectorHubState
import com.apptrace.feature.inspector.mvi.FeedFilter
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel holding hub sheet visibility, clear-feed confirmation, and session export logic
 * for [InspectorHubScreen].
 */
class InspectorHubViewModel : ViewModel() {
    private val _state = MutableStateFlow(value = InspectorHubState())
    val state: StateFlow<InspectorHubState> = _state.asStateFlow()

    fun onEvent(event: InspectorHubEvent) {
        when (event) {
            InspectorHubEvent.OpenExportSheet -> openExportSheet()
            InspectorHubEvent.DismissExportSheet -> dismissExportSheet()
            is InspectorHubEvent.RequestClearFeed -> requestClearFeed(
                confirmBeforeClear = event.confirmBeforeClear,
                filter = event.filter,
                logIds = event.logIds,
                eventIds = event.eventIds,
                onIntent = event.onIntent,
            )
            InspectorHubEvent.DismissClearConfirmSheet -> dismissClearConfirmSheet()
            is InspectorHubEvent.ConfirmClearFeed -> confirmClearFeed(
                dontAskAgain = event.doNotAskAgain,
                filter = event.filter,
                logIds = event.logIds,
                eventIds = event.eventIds,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.TogglePause -> togglePause(
                currentPaused = event.currentPaused,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.SelectTab -> selectTab(
                index = event.index,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.ShareQaSummary -> shareQaSummary(
                logs = event.logs,
                events = event.events,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.ShareSessionTextFile -> shareSessionTextFile(
                logs = event.logs,
                events = event.events,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.ShareHarArchive -> shareHarArchive(
                logs = event.logs,
                onIntent = event.onIntent,
            )
        }
    }

    private fun openExportSheet() {
        _state.update { it.copy(showExportSheet = true) }
    }

    private fun dismissExportSheet() {
        _state.update { it.copy(showExportSheet = false) }
    }

    private fun requestClearFeed(
        confirmBeforeClear: Boolean,
        filter: FeedFilter,
        logIds: Set<String>,
        eventIds: Set<String>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        if (confirmBeforeClear) {
            _state.update { it.copy(showClearConfirmSheet = true) }
        } else {
            buildClearIntent(
                filter = filter,
                logIds = logIds,
                eventIds = eventIds,
            )?.let(onIntent)
        }
    }

    private fun dismissClearConfirmSheet() {
        _state.update { it.copy(showClearConfirmSheet = false) }
    }

    private fun confirmClearFeed(
        dontAskAgain: Boolean,
        filter: FeedFilter,
        logIds: Set<String>,
        eventIds: Set<String>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        if (dontAskAgain) {
            onIntent(InspectorIntent.UpdateSettings { it.copy(confirmBeforeClear = false) })
        }
        buildClearIntent(
            filter = filter,
            logIds = logIds,
            eventIds = eventIds,
        )?.let(onIntent)
        _state.update { it.copy(showClearConfirmSheet = false) }
    }

    private fun buildClearIntent(
        filter: FeedFilter,
        logIds: Set<String>,
        eventIds: Set<String>,
    ): InspectorIntent? = when (filter) {
        FeedFilter.ALL -> InspectorIntent.ClearFeed
        FeedFilter.HTTP -> logIds
            .takeIf { it.isNotEmpty() }
            ?.let { InspectorIntent.DeleteFeedItems(logIds = it, eventIds = emptySet()) }
        FeedFilter.CRASH, FeedFilter.ANR, FeedFilter.EVENT -> eventIds
            .takeIf { it.isNotEmpty() }
            ?.let { InspectorIntent.DeleteFeedItems(logIds = emptySet(), eventIds = it) }
    }

    private fun togglePause(
        currentPaused: Boolean,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        onIntent(InspectorIntent.TogglePause(paused = !currentPaused))
    }

    private fun selectTab(
        index: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        onIntent(InspectorIntent.SelectHubTab(index = index))
    }

    private fun shareQaSummary(
        logs: List<NetworkLog>,
        events: List<TraceEvent>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val summary = HarFormatter.toQaSummary(logs = logs, events = events)
        onIntent(
            InspectorIntent.ShareText(
                subject = AppTraceConstants.EXPORT_SUBJECT_SUMMARY,
                text = summary,
            ),
        )
    }

    private fun shareSessionTextFile(
        logs: List<NetworkLog>,
        events: List<TraceEvent>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val text = buildString {
            appendLine(value = HarFormatter.toQaSummary(logs = logs, events = events))
            appendLine(value = "\n\n=== Captured Requests ===")
            logs.forEach { log ->
                appendLine(value = "\n----------------------------------------")
                appendLine(value = log.toShareText())
            }
        }
        onIntent(
            InspectorIntent.ShareFile(
                subject = AppTraceConstants.EXPORT_SUBJECT_SESSION_LOG,
                fileName = "apptrace_session_${System.currentTimeMillis()}.txt",
                mimeType = AppTraceConstants.MIME_PLAIN_TEXT,
                content = text,
            ),
        )
    }

    private fun shareHarArchive(
        logs: List<NetworkLog>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val har = HarFormatter.toHar(logs = logs)
        onIntent(
            InspectorIntent.ShareFile(
                subject = AppTraceConstants.EXPORT_SUBJECT_HAR,
                fileName = "apptrace_session_${System.currentTimeMillis()}.har",
                mimeType = AppTraceConstants.MIME_JSON,
                content = har,
            ),
        )
    }
}
