package com.apptrace.leaks.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.apptrace.core.ui.common.CommonRowBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.leaks.utils.LeakReport
import java.util.Locale

/**
 * Edge-to-edge flat memory leak row matching the Activity Feed row design:
 * 2dp left error accent bar, fixed-width RETAINED badge, class title, reason/time/heap
 * metadata line, inline trace & fix guidance box, copy action, and optional bottom divider.
 */
@Composable
fun LeakReportRow(
    report: LeakReport,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    showBottomDivider: Boolean = true,
) {
    val rowBackground = palette.errorSoft.copy(alpha = if (palette.isDark) 0.25f else 0.30f)
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
    val accentColor = palette.error

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = rowBackground)
            .drawWithContent {
                drawContent()
                drawRect(
                    color = accentColor,
                    topLeft = Offset.Zero,
                    size = Size(width = 2.dp.toPx(), height = size.height),
                )
            },
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            CommonRowBadge(
                label = stringResource(id = R.string.apptrace_leaks_badge_retained),
                textColor = palette.error,
                backgroundColor = palette.errorSoft,
                borderColor = palette.error.copy(alpha = 0.25f),
                showIndicatorDot = true,
                indicatorDotColor = palette.error,
                modifier = Modifier.padding(top = 2.dp),
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = report.className.substringAfterLast(delimiter = '.'),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Text(
                        text = "${report.heapUsedMb} MB",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.error,
                        maxLines = 1,
                    )
                }

                Text(
                    text = "${report.reason} · ${AppTraceFormat.time(epochMillis = report.detectedAtMillis)}",
                    fontSize = 12.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = palette.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Surface(
                    shape = RoundedCornerShape(size = 6.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = dividerColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "└─ ${report.className}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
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
                                    .padding(top = 1.dp)
                                    .size(size = 13.dp),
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
                                    lineHeight = 15.sp,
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

        if (showBottomDivider) {
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }
    }
}

private fun getFixHintForLeak(report: LeakReport): String {
    val name = report.className.lowercase(Locale.US)
    val reason = report.reason.lowercase(Locale.US)
    val timeLabel = String.format(Locale.US, "%.1fs", report.retainedMillis / 1000.0)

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
        )
    }
}
