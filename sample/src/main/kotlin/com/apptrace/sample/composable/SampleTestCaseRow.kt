package com.apptrace.sample.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Standard test case row component rendered inside Sample App category cards.
 */
@Composable
fun SampleTestCaseRow(
    badge: String,
    badgeFg: Color,
    badgeBg: Color,
    title: String,
    subtitle: String,
    palette: AppTracePalette,
    actionLabel: String = "Run",
    onRun: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
            modifier = Modifier.weight(weight = 1f, fill = false),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            ) {
                CommonBadge(
                    text = badge,
                    contentColor = badgeFg,
                    containerColor = badgeBg,
                    borderColor = badgeFg.copy(alpha = 0.35f),
                    fontSize = 9.sp,
                )
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CommonOutlinedButton(
            text = actionLabel,
            palette = palette,
            onClick = onRun,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Preview(name = "SampleTestCaseRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun SampleTestCaseRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        SampleTestCaseRow(
            badge = "GET 200",
            badgeFg = palette.success,
            badgeBg = palette.successSoft,
            title = "JSON Payload (Tree/Raw/Table)",
            subtitle = "/api/v2/users/profile • 9.4 kB",
            palette = palette,
            onRun = {},
        )
    }
}

@Preview(name = "SampleTestCaseRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun SampleTestCaseRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        SampleTestCaseRow(
            badge = "FATAL",
            badgeFg = palette.error,
            badgeBg = palette.errorSoft,
            title = "Uncaught NullPointerException",
            subtitle = "Captures stack trace + thread dump",
            actionLabel = "Trigger",
            palette = palette,
            onRun = {},
        )
    }
}
