package com.apptrace.logcat.ui

import android.os.Process
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.logcat.utils.LogcatBuffer
import com.apptrace.logcat.utils.LogcatParser

/**
 * Stateful Logcat viewer screen that binds [LogcatBuffer] to the host process PID,
 * handles the Device Studio top-bar clear action, and forwards entries to [LogcatContent].
 */
@Composable
fun LogcatScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchQuery: String = "",
    clearTrigger: Int = 0,
) {
    val context = LocalContext.current
    val packageName = remember(key1 = context) { context.packageName }
    val pid = remember { Process.myPid() }
    val entries by LogcatBuffer.entries.collectAsState()
    var activeLevel by remember { mutableStateOf(value = LogcatParser.LEVELS.firstOrNull() ?: LogcatParser.LEVELS[0]) }
    var pendingClearIds by remember { mutableStateOf(value = emptySet<Long>()) }
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LaunchedEffect(key1 = clearTrigger) {
        if (clearTrigger > 0) {
            val targetIds = entries
                .filter { entry ->
                    LogcatParser.matchesLevel(
                        entryLevel = entry.level,
                        tabLevel = activeLevel,
                    )
                }
                .mapTo(mutableSetOf()) { it.id }
            if (targetIds.isNotEmpty()) {
                pendingClearIds = targetIds
                showClearConfirm = true
            }
        }
    }

    LaunchedEffect(key1 = pid) {
        LogcatBuffer.start(pid = pid)
    }

    LogcatContent(
        entries = entries,
        palette = palette,
        packageName = packageName,
        pid = pid,
        searchQuery = searchQuery,
        onActiveLevelChanged = { activeLevel = it },
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        val clearMessage = if (activeLevel.equals(other = "ALL", ignoreCase = true)) {
            stringResource(id = R.string.apptrace_studio_logcat_clear_message, pendingClearIds.size)
        } else {
            stringResource(
                id = R.string.apptrace_studio_logcat_clear_level_message,
                pendingClearIds.size,
                activeLevel,
            )
        }
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_logcat_clear_title),
            message = clearMessage,
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                if (activeLevel.equals(other = "ALL", ignoreCase = true)) {
                    LogcatBuffer.clear()
                } else {
                    LogcatBuffer.removeEntries(ids = pendingClearIds)
                }
                pendingClearIds = emptySet()
            },
            onDismissRequest = {
                showClearConfirm = false
                pendingClearIds = emptySet()
            },
        )
    }
}

@Preview(name = "LogcatScreen — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LogcatScreenLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LogcatContent(
            entries = emptyList(),
            palette = LocalAppTracePalette.current,
            packageName = "com.apptrace.sample",
            pid = 1234,
            onIntent = {},
        )
    }
}

@Preview(name = "LogcatScreen — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LogcatScreenDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LogcatContent(
            entries = emptyList(),
            palette = LocalAppTracePalette.current,
            packageName = "com.apptrace.sample",
            pid = 1234,
            onIntent = {},
        )
    }
}
