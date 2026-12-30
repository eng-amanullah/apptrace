package com.apptrace.leaks.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.leaks.utils.LeakReport

/**
 * Bordered memory leak report card matching Stitch `24. Memory Leaks`, displaying the
 * class name, RETAINED pill badge, reference metadata, fix guidance, and copy action.
 */
@Composable
fun LeakReportRow(
    report: LeakReport,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 8.dp),
                ) {
                    Text(
                        text = report.className.substringAfterLast(delimiter = '.'),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${report.reason} · ${AppTraceFormat.time(epochMillis = report.detectedAtMillis)} · ${report.heapUsedMb} MB",
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(size = 6.dp),
                    color = palette.errorSoft,
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_leaks_badge_retained),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.error,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Reference trace & actionable fix box
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(all = 10.dp),
                ) {
                    Text(
                        text = "└─ ${report.className}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(size = 14.dp),
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_leaks_fix_title),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.warning,
                            )
                            Text(
                                text = getFixHintForLeak(report),
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(size = 14.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_leaks_copy_report),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }
}

private fun getFixHintForLeak(report: LeakReport): String {
    val name = report.className.lowercase(java.util.Locale.US)
    val reason = report.reason.lowercase(java.util.Locale.US)
    val timeLabel = String.format(java.util.Locale.US, "%.1fs", report.retainedMillis / 1000.0)

    return when {
        name.endsWith("activity") || reason.contains("activity") ->
            "Activity retained for $timeLabel after destruction. Clear static Context references, unregister listeners in onDestroy(), and cancel lingering CoroutineScopes."

        name.endsWith("fragment") || reason.contains("fragment") ->
            "Fragment retained for $timeLabel after view destruction. Nullify view bindings (_binding = null) in onDestroyView() and detach ViewModel listeners."

        name.contains("dialog") || name.contains("window") || reason.contains("window") ->
            "Window/Dialog retained for $timeLabel. Dismiss dialogs before host Activity finishes (dismiss() in onStop/onPause) to avoid WindowLeaked exceptions."

        name.contains("adapter") || name.contains("holder") || name.contains("recycler") ->
            "Adapter/ViewHolder retained for $timeLabel. Avoid holding strong Context or Activity references inside adapter view holders."

        name.contains("view") || name.contains("binding") ->
            "View/Binding retained for $timeLabel. Ensure custom views do not register static listeners or capture outer Activity references in lambdas."

        reason.contains("watchdog") || reason.contains("coroutine") ->
            "Async scope/job retained for $timeLabel. Cancel job or scope in ViewModel/Presenter onCleared() to prevent memory leaks."

        else ->
            "Object '${report.className.substringAfterLast('.')}' retained for $timeLabel on heap (${report.heapUsedMb} MB used). Unregister callbacks and clear references when destroyed."
    }
}

private val previewLeak = LeakReport(
    id = 1L,
    className = "com.example.app.ui.CheckoutActivity",
    reason = "Activity destroyed",
    retainedMillis = 6_420L,
    detectedAtMillis = 1_797_901_700_000L,
    heapUsedMb = 148L,
)

@Preview(name = "LeakReportRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun LeakReportRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LeakReportRow(
            report = previewLeak,
            palette = LocalAppTracePalette.current,
            onCopy = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "LeakReportRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun LeakReportRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LeakReportRow(
            report = previewLeak,
            palette = LocalAppTracePalette.current,
            onCopy = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
