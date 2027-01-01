package com.apptrace.feature.tools.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.common.CommonWarningBottomSheet
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.tools.devtools.AppFileBrowser
import com.apptrace.feature.tools.devtools.BackgroundJobsRegistry
import com.apptrace.feature.tools.devtools.BugSnapshotBuilder
import com.apptrace.feature.tools.devtools.DeviceEnvSnapshot
import com.apptrace.feature.tools.devtools.DeviceInfoCollector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * On-device developer toolkit tab inside Device Studio:
 * - Device & Build Environment snapshot with one-tap report copy
 * - Deeplink / URI launcher with recent history
 * - Quick App Info & Clear Cache actions
 * - Adaptive multi-column grid layout on tablet/desktop displays (`maxWidth >= 640.dp`).
 */
@Composable
fun DeviceToolsScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot = remember(key1 = context) { DeviceInfoCollector.collect(context) }
    var deeplinkInput by remember { mutableStateOf(value = "") }
    var cacheRefreshVersion by remember { mutableIntStateOf(value = 0) }
    var isClearingCache by remember { mutableStateOf(value = false) }
    var showClearCacheConfirm by remember { mutableStateOf(value = false) }
    var showRestartConfirm by remember { mutableStateOf(value = false) }
    val recentLinks = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()

    val deviceReportLabel = stringResource(id = R.string.apptrace_tools_device_report_label)
    val bugSnapshotSubject = stringResource(id = R.string.apptrace_tools_bug_snapshot_subject)

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_studio_tab_tools),
        palette = palette,
        showTopBar = false,
        showScrollJumpControls = false,
        listState = listState,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background),
        ) {
            val isTablet = maxWidth >= 640.dp

            if (isTablet) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 16.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        DeviceInfoCard(
                            snapshot = snapshot,
                            deviceReportLabel = deviceReportLabel,
                            palette = palette,
                            onIntent = onIntent,
                        )
                        DeeplinkCard(
                            deeplinkInput = deeplinkInput,
                            onValueChange = { deeplinkInput = it },
                            recentLinks = recentLinks,
                            palette = palette,
                        )
                        QuickActionsCard(
                            palette = palette,
                            isClearingCache = isClearingCache,
                            snapshot = snapshot,
                            bugSnapshotSubject = bugSnapshotSubject,
                            onShowClearCache = { showClearCacheConfirm = true },
                            onShowRestart = { showRestartConfirm = true },
                            onIntent = onIntent,
                        )
                        FileBrowserSection(palette = palette, refreshKey = cacheRefreshVersion)
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        FeatureFlagsSection(palette = palette)
                        LayoutInspectorSection(palette = palette, onIntent = onIntent)
                        BackgroundJobsSection(palette = palette)
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "device_info_card") {
                        DeviceInfoCard(
                            snapshot = snapshot,
                            deviceReportLabel = deviceReportLabel,
                            palette = palette,
                            onIntent = onIntent,
                        )
                    }

                    item(key = "deeplink_card") {
                        DeeplinkCard(
                            deeplinkInput = deeplinkInput,
                            onValueChange = { deeplinkInput = it },
                            recentLinks = recentLinks,
                            palette = palette,
                        )
                    }

                    item(key = "app_actions_card") {
                        QuickActionsCard(
                            palette = palette,
                            isClearingCache = isClearingCache,
                            snapshot = snapshot,
                            bugSnapshotSubject = bugSnapshotSubject,
                            onShowClearCache = { showClearCacheConfirm = true },
                            onShowRestart = { showRestartConfirm = true },
                            onIntent = onIntent,
                        )
                    }

                    item(key = "file_browser_card") {
                        FileBrowserSection(palette = palette, refreshKey = cacheRefreshVersion)
                    }

                    item(key = "feature_flags_card") {
                        FeatureFlagsSection(palette = palette)
                    }

                    item(key = "layout_inspector_card") {
                        LayoutInspectorSection(palette = palette, onIntent = onIntent)
                    }

                    item(key = "background_jobs_card") {
                        BackgroundJobsSection(palette = palette)
                    }
                }
            }
        }
    }

    if (showClearCacheConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_tools_clear_cache_title),
            message = stringResource(id = R.string.apptrace_tools_clear_cache_message),
            confirmLabel = stringResource(id = R.string.apptrace_tools_clear_cache),
            palette = palette,
            onConfirm = {
                showClearCacheConfirm = false
                isClearingCache = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        AppFileBrowser.clearCacheDirectories(
                            directories = listOfNotNull(
                                context.cacheDir,
                                context.codeCacheDir,
                                context.externalCacheDir,
                            ),
                        )
                    }
                    cacheRefreshVersion++
                    isClearingCache = false
                    val message = when {
                        result.failedCount > 0 -> context.getString(
                            R.string.apptrace_tools_clear_cache_partial,
                            result.deletedCount,
                            result.failedCount,
                        )
                        result.deletedCount == 0 -> context.getString(
                            R.string.apptrace_tools_clear_cache_empty,
                        )
                        else -> context.getString(
                            R.string.apptrace_tools_clear_cache_done,
                            result.deletedCount,
                        )
                    }
                    AppTraceMessageBus.show(text = message)
                }
            },
            onDismissRequest = { showClearCacheConfirm = false },
        )
    }

    if (showRestartConfirm) {
        CommonWarningBottomSheet(
            title = stringResource(id = R.string.apptrace_tools_restart_title),
            message = stringResource(id = R.string.apptrace_tools_restart_message),
            palette = palette,
            primaryLabel = stringResource(id = R.string.apptrace_tools_restart_confirm),
            onPrimaryClick = {
                showRestartConfirm = false
                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    context.startActivity(launch)
                    Runtime.getRuntime().exit(0)
                }
            },
            secondaryLabel = stringResource(id = R.string.apptrace_cancel),
            onDismissRequest = { showRestartConfirm = false },
        )
    }
}

@Composable
private fun DeviceInfoCard(
    snapshot: DeviceEnvSnapshot,
    deviceReportLabel: String,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(all = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_tools_device_info_section),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                    letterSpacing = 0.6.sp,
                )
                TextButton(
                    onClick = {
                        onIntent(
                            InspectorIntent.CopyText(
                                label = deviceReportLabel,
                                text = snapshot.toReportText(),
                            ),
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_leaks_copy_report),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 8.dp),
            )
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                    snapshot.entries.forEach { (label, value) ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp),
                            )
                            Text(
                                text = value,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeeplinkCard(
    deeplinkInput: String,
    onValueChange: (String) -> Unit,
    recentLinks: List<String>,
    palette: AppTracePalette,
) {
    val context = LocalContext.current
    val normalizedDeeplink = remember(key1 = deeplinkInput) {
        DeviceInfoCollector.normalizeDeeplink(deeplinkInput)
    }

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier.padding(all = 14.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_tools_deeplink_section),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
                letterSpacing = 0.6.sp,
            )
            CommonTextField(
                value = deeplinkInput,
                onValueChange = onValueChange,
                placeholder = stringResource(id = R.string.apptrace_tools_deeplink_placeholder),
                palette = palette,
                modifier = Modifier.fillMaxWidth(),
            )
            CommonButton(
                text = stringResource(id = R.string.apptrace_tools_deeplink_launch),
                palette = palette,
                enabled = normalizedDeeplink != null,
                onClick = {
                    val normalized = normalizedDeeplink ?: return@CommonButton
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, normalized.toUri()).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.onFailure { err ->
                        AppTraceMessageBus.show(
                            text = context.getString(
                                R.string.apptrace_tools_deeplink_error,
                                err.message.orEmpty(),
                            ),
                            isLong = true,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (recentLinks.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(state = rememberScrollState()),
                ) {
                    recentLinks.forEach { link ->
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = palette.surface,
                            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                            modifier = Modifier.clickable { onValueChange(link) },
                        ) {
                            Text(
                                text = link,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsCard(
    palette: AppTracePalette,
    isClearingCache: Boolean,
    snapshot: DeviceEnvSnapshot,
    bugSnapshotSubject: String,
    onShowClearCache: () -> Unit,
    onShowRestart: () -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 14.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_tools_quick_actions_section),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
                letterSpacing = 0.6.sp,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonButton(
                    text = stringResource(id = R.string.apptrace_tools_app_info),
                    palette = palette,
                    containerColor = palette.surfaceContainer,
                    contentColor = palette.onSurface,
                    onClick = {
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonButton(
                    text = stringResource(
                        id = if (isClearingCache) {
                            R.string.apptrace_tools_clearing_cache
                        } else {
                            R.string.apptrace_tools_clear_cache
                        },
                    ),
                    palette = palette,
                    enabled = !isClearingCache,
                    containerColor = palette.errorSoft,
                    contentColor = palette.error,
                    onClick = onShowClearCache,
                    modifier = Modifier.weight(weight = 1f),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonButton(
                    text = stringResource(id = R.string.apptrace_tools_bug_snapshot),
                    palette = palette,
                    onClick = {
                        val md = BugSnapshotBuilder.buildMarkdown(
                            deviceSnapshot = snapshot,
                            logs = BugSnapshotBuilder.logsProvider(),
                            events = BugSnapshotBuilder.eventsProvider(),
                            jobs = BackgroundJobsRegistry.jobs.value,
                        )
                        onIntent(
                            InspectorIntent.ShareFile(
                                subject = bugSnapshotSubject,
                                fileName = "apptrace-bug-snapshot.md",
                                mimeType = AppTraceConstants.MIME_MARKDOWN,
                                content = md,
                            ),
                        )
                    },
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonButton(
                    text = stringResource(id = R.string.apptrace_tools_restart_app),
                    palette = palette,
                    containerColor = palette.warningSoft,
                    contentColor = palette.warning,
                    onClick = onShowRestart,
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }
    }
}

@Preview(name = "Phone — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Preview(name = "Tablet — Light", showBackground = true, widthDp = 840, heightDp = 760)
@Composable
private fun DeviceToolsScreenLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeviceToolsScreen(palette = LocalAppTracePalette.current, onIntent = {})
    }
}

@Preview(name = "Phone — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Preview(name = "Tablet — Dark", showBackground = true, widthDp = 840, heightDp = 760)
@Composable
private fun DeviceToolsScreenDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DeviceToolsScreen(palette = LocalAppTracePalette.current, onIntent = {})
    }
}
