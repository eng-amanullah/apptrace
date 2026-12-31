package com.apptrace.feature.inspector.devicestudio.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.devtools.DeviceStudioVisit
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitStatus
import java.text.DateFormat
import java.util.Date

@Composable
internal fun DeviceStudioVisitCard(
    visit: DeviceStudioVisit?,
    details: List<String>,
    current: Boolean,
    palette: AppTracePalette,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    if (visit == null) {
        Card(colors = CardDefaults.cardColors(containerColor = palette.surfaceContainerLow)) {
            Text(
                text = stringResource(id = R.string.apptrace_studio_waiting_visit),
                color = palette.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(12.dp),
            )
        }
        return
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (current) palette.primaryContainer else palette.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().clickable(enabled = !current, onClick = onToggle),
            ) {
                if (!current) Icon(Icons.Rounded.History, contentDescription = null, tint = palette.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            id = if (current) {
                                R.string.apptrace_studio_visit_live
                            } else {
                                R.string.apptrace_studio_visit_number
                            },
                            visit.visitNumber,
                        ),
                        color = palette.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "${formatTime(visit.startedAtMillis)} · ${formatDuration(visit.durationMillis)}",
                        color = palette.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                    if (visit.summary.isNotEmpty()) {
                        Text(
                            text = visit.summary.entries.joinToString("  ·  ") { "${it.key}: ${it.value}" },
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = current || expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    details.take(if (current) 8 else 200).forEach { line ->
                        Text(text = line, color = palette.onSurfaceVariant, fontSize = 11.sp)
                    }
                    if (!current && details.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.apptrace_studio_no_details),
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(timestampMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(timestampMillis))

@Composable
private fun formatDuration(durationMillis: Long?): String {
    if (durationMillis == null) return stringResource(id = R.string.apptrace_active)
    val seconds = durationMillis / 1_000
    return if (seconds < 60) "${seconds}s" else "${seconds / 60}m ${seconds % 60}s"
}

@Preview(name = "Device Studio Visit Card", showBackground = true)
@Composable
private fun DeviceStudioVisitCardPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeviceStudioVisitCard(
            visit = DeviceStudioVisit(
                visitId = "preview",
                toolKey = "profiler",
                visitNumber = 2,
                startedAtMillis = 1_797_901_700_000L,
                endedAtMillis = 1_797_901_740_000L,
                status = DeviceStudioVisitStatus.COMPLETED,
            ),
            details = listOf("128 frames", "3 janky frames"),
            current = false,
            palette = LocalAppTracePalette.current,
            expanded = true,
            onToggle = {},
        )
    }
}
