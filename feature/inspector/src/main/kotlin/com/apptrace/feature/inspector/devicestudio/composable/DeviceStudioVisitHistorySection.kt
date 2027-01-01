package com.apptrace.feature.inspector.devicestudio.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.devtools.DeviceStudioVisit
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitStatus
import java.util.Locale

/**
 * Compact Session Status Bar rendered at the top of Device Studio tools.
 * Displays active session status cleanly without blocking tool viewports,
 * and opens [DeviceStudioVisitHistorySheet] when past history is requested.
 */
@Composable
fun DeviceStudioSessionBar(
    palette: AppTracePalette,
    liveVisit: DeviceStudioVisit?,
    historyCount: Int,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = palette.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(size = 8.dp)
                        .clip(shape = CircleShape)
                        .background(color = if (liveVisit != null) Color(0xFF22C55E) else palette.onSurfaceVariant),
                )
                Text(
                    text = if (liveVisit != null) {
                        stringResource(id = R.string.apptrace_studio_session_live, liveVisit.visitNumber)
                    } else {
                        stringResource(id = R.string.apptrace_studio_session_idle)
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
            }

            Surface(
                shape = RoundedCornerShape(size = 6.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .clip(shape = RoundedCornerShape(size = 6.dp))
                    .clickable(onClick = onOpenHistory),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(size = 14.dp),
                    )
                    Text(
                        text = if (historyCount > 0) {
                            stringResource(id = R.string.apptrace_studio_history_count, historyCount)
                        } else {
                            stringResource(id = R.string.apptrace_studio_history)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }
}

/**
 * Bottom Sheet displaying full active session details and completed visit history.
 */
@Composable
fun DeviceStudioVisitHistorySheet(
    toolKey: String,
    palette: AppTracePalette,
    detailsByVisitId: Map<String, List<String>>,
    onDismissRequest: () -> Unit,
) {
    val visits by DeviceStudioVisitManager.visits.collectAsState()
    val toolVisits = remember(visits, toolKey) { visits.filter { it.toolKey == toolKey } }
    val current = toolVisits.firstOrNull { it.status == DeviceStudioVisitStatus.ACTIVE }
    val completed = toolVisits.filter { it.status == DeviceStudioVisitStatus.COMPLETED }
        .sortedByDescending { it.startedAtMillis }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var showClearConfirm by remember(toolKey) { mutableStateOf(value = false) }

    val toolTitle = when (toolKey) {
        "logcat" -> stringResource(id = R.string.apptrace_studio_tab_logcat)
        "leaks" -> stringResource(id = R.string.apptrace_studio_module_leaks)
        "profiler" -> stringResource(id = R.string.apptrace_studio_tab_profiler)
        "lifecycle" -> stringResource(id = R.string.apptrace_studio_module_lifecycle)
        "recomposition" -> stringResource(id = R.string.apptrace_studio_module_compose)
        else -> toolKey.replaceFirstChar { it.uppercase(Locale.US) }
    }

    CommonBottomSheet(
        title = stringResource(id = R.string.apptrace_studio_history_title, toolTitle),
        subtitle = stringResource(id = R.string.apptrace_studio_history_subtitle, completed.size),
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_studio_active_session),
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
                if (completed.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearConfirm = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_studio_clear_history),
                            color = palette.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            DeviceStudioVisitCard(
                visit = current,
                details = current?.let { detailsByVisitId[it.visitId].orEmpty() }.orEmpty(),
                current = true,
                palette = palette,
                expanded = true,
                onToggle = {},
            )

            Text(
                text = stringResource(id = R.string.apptrace_studio_past_sessions, completed.size),
                color = palette.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp),
            )

            if (completed.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.apptrace_studio_no_past_sessions),
                    color = palette.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                ) {
                    itemsIndexed(
                        items = completed,
                        key = { index, visit -> "${visit.visitId}_$index" },
                    ) { _, visit ->
                        val isExpanded = expanded[visit.visitId] ?: false
                        DeviceStudioVisitCard(
                            visit = visit,
                            details = detailsByVisitId[visit.visitId].orEmpty(),
                            current = false,
                            palette = palette,
                            expanded = isExpanded,
                            onToggle = { expanded[visit.visitId] = !isExpanded },
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_clear_history_title),
            message = stringResource(id = R.string.apptrace_studio_clear_history_message, toolTitle),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear_history),
            onConfirm = {
                showClearConfirm = false
                DeviceStudioVisitManager.clearHistory(toolKey)
            },
            onDismissRequest = { showClearConfirm = false },
        )
    }
}

/**
 * Top-level session section. Renders a compact [DeviceStudioSessionBar] that keeps
 * tool viewports 100% clean and opens [DeviceStudioVisitHistorySheet] on demand.
 */
@Composable
fun DeviceStudioVisitHistorySection(
    toolKey: String,
    palette: AppTracePalette,
    detailsByVisitId: Map<String, List<String>>,
    modifier: Modifier = Modifier,
) {
    val visits by DeviceStudioVisitManager.visits.collectAsState()
    val toolVisits = remember(visits, toolKey) { visits.filter { it.toolKey == toolKey } }
    val current = toolVisits.firstOrNull { it.status == DeviceStudioVisitStatus.ACTIVE }
    val completedCount = remember(toolVisits) {
        toolVisits.count { it.status == DeviceStudioVisitStatus.COMPLETED }
    }
    var showHistorySheet by remember { mutableStateOf(value = false) }

    DeviceStudioSessionBar(
        palette = palette,
        liveVisit = current,
        historyCount = completedCount,
        onOpenHistory = { showHistorySheet = true },
        modifier = modifier,
    )

    if (showHistorySheet) {
        DeviceStudioVisitHistorySheet(
            toolKey = toolKey,
            palette = palette,
            detailsByVisitId = detailsByVisitId,
            onDismissRequest = { showHistorySheet = false },
        )
    }
}

@Preview(name = "Device Studio Session Bar — Light", showBackground = true)
@Composable
private fun DeviceStudioSessionBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeviceStudioSessionBar(
            palette = LocalAppTracePalette.current,
            liveVisit = null,
            historyCount = 3,
            onOpenHistory = {},
        )
    }
}

@Preview(name = "Device Studio Session Bar — Dark", showBackground = true)
@Composable
private fun DeviceStudioSessionBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DeviceStudioSessionBar(
            palette = LocalAppTracePalette.current,
            liveVisit = null,
            historyCount = 3,
            onOpenHistory = {},
        )
    }
}
