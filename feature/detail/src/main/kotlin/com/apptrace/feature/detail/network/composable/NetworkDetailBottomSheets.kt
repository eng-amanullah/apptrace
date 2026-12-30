package com.apptrace.feature.detail.network.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.format.CurlFormatter
import com.apptrace.core.ui.common.CommonShareSheet
import com.apptrace.core.ui.components.MockConflictBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.contract.NetworkDetailEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData

/**
 * Handles share options sheet (cURL, text, HAR file) and mock conflict resolution bottom sheet.
 */
@Composable
internal fun NetworkDetailBottomSheets(
    log: NetworkLog,
    replayLog: NetworkLog,
    showShareSheet: Boolean,
    pendingMockConflict: Triple<MockRule, List<MockRule>, Boolean>?,
    shareText: String,
    palette: AppTracePalette,
    onDismissShareSheet: () -> Unit,
    onDismissConflictSheet: () -> Unit,
    onEvent: (event: NetworkDetailEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    if (showShareSheet) {
        CommonShareSheet(
            subtitle = "${log.method} ${log.path}",
            palette = palette,
            onDismissRequest = onDismissShareSheet,
            onShareText = {
                onIntent(
                    InspectorIntent.ShareText(
                        subject = "${log.method} ${log.path}",
                        text = shareText,
                    ),
                )
            },
            onShareCurl = {
                onEvent(NetworkDetailEvent.ShareCurl(log = log, onIntent = onIntent))
            },
            onRunCurl = {
                val command = CurlFormatter.format(
                    method = replayLog.method,
                    url = replayLog.url,
                    headers = replayLog.requestHeaders,
                    body = replayLog.requestBody,
                )
                onDismissShareSheet()
                onIntent(InspectorIntent.SelectHubTab(index = 3))
                onIntent(InspectorIntent.SetPendingCurlCommand(command = command))
                onIntent(InspectorIntent.PopRoute)
            },
            onShareFile = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path}",
                        fileName = AppTraceFormat.safeFilename(
                            prefix = log.method,
                            extension = "txt",
                        ),
                        mimeType = AppTraceConstants.MIME_PLAIN_TEXT,
                        content = shareText,
                    ),
                )
            },
            onShareHar = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path} (HAR)",
                        fileName = AppTraceFormat.safeFilename(
                            prefix = log.method,
                            extension = "har",
                        ),
                        mimeType = AppTraceConstants.MIME_JSON,
                        content = HarFormatter.toHar(logs = listOf(log)),
                    ),
                )
            },
        )
    }

    pendingMockConflict?.let { (targetRule, conflicts, isSaveAction) ->
        MockConflictBottomSheet(
            targetRule = targetRule,
            conflictingRules = conflicts,
            palette = palette,
            onSwitchToTarget = {
                conflicts.forEach { active ->
                    onEvent(NetworkDetailEvent.ToggleMock(id = active.id, onIntent = onIntent))
                }
                if (isSaveAction) {
                    onIntent(InspectorIntent.AddMockRule(rule = targetRule))
                } else {
                    onEvent(NetworkDetailEvent.ToggleMock(id = targetRule.id, onIntent = onIntent))
                }
            },
            onDismissRequest = onDismissConflictSheet,
        )
    }
}

@Preview(name = "NetworkDetailBottomSheets — Light", showBackground = true)
@Composable
private fun NetworkDetailBottomSheetsLightPreview() {
    val sampleLog = PreviewSampleData.errorLog
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkDetailBottomSheets(
            log = sampleLog,
            replayLog = sampleLog,
            showShareSheet = false,
            pendingMockConflict = null,
            shareText = sampleLog.toShareText(),
            palette = LocalAppTracePalette.current,
            onDismissShareSheet = {},
            onDismissConflictSheet = {},
            onEvent = {},
            onIntent = {},
        )
    }
}
