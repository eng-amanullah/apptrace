package com.apptrace.feature.inspector.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitStatus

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
    val completed = toolVisits.filter { it.status == DeviceStudioVisitStatus.COMPLETED }
        .sortedByDescending { it.startedAtMillis }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var showClearConfirm by remember(toolKey) { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text = "CURRENT VISIT", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        DeviceStudioVisitCard(
            visit = current,
            details = current?.let { detailsByVisitId[it.visitId].orEmpty() }.orEmpty(),
            current = true,
            palette = palette,
            expanded = true,
            onToggle = {},
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            Text(
                text = "PREVIOUS VISITS (${completed.size})",
                color = palette.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (completed.isNotEmpty()) {
                TextButton(onClick = { showClearConfirm = true }) {
                    Text(text = "Clear history", color = palette.primary, fontSize = 11.sp)
                }
            }
        }
        if (completed.isEmpty()) {
            Text(
                text = "No previous visits",
                color = palette.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        } else {
            completed.forEach { visit ->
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
    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = "Clear previous visits?",
            message = "Completed visit history for this tool will be removed. The active visit will continue.",
            palette = palette,
            confirmLabel = "Clear history",
            onConfirm = {
                showClearConfirm = false
                DeviceStudioVisitManager.clearHistory(toolKey)
            },
            onDismissRequest = { showClearConfirm = false },
        )
    }
}

@Preview(name = "Device Studio Visit History", showBackground = true)
@Composable
private fun DeviceStudioVisitHistoryPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeviceStudioVisitHistorySection(
            toolKey = "profiler",
            palette = LocalAppTracePalette.current,
            detailsByVisitId = emptyMap(),
        )
    }
}
