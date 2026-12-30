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
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LaunchedEffect(key1 = clearTrigger) {
        if (clearTrigger > 0 && entries.isNotEmpty()) {
            showClearConfirm = true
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
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_logcat_clear_title),
            message = stringResource(id = R.string.apptrace_studio_logcat_clear_message, entries.size),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                LogcatBuffer.clear()
            },
            onDismissRequest = { showClearConfirm = false },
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
