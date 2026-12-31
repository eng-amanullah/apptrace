package com.apptrace.sample.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * 4-column KPI telemetry summary grid (`Cases`, `Passed`, `Errors`, `Inspect`).
 */
@Composable
fun SampleKpiGrid(
    totalCount: Int,
    passedCount: Int,
    errorCount: Int,
    palette: AppTracePalette,
    onInspectClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(intrinsicSize = IntrinsicSize.Max),
    ) {
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = palette.surface,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
            modifier = Modifier
                .weight(weight = 1f)
                .fillMaxHeight(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(all = 8.dp),
            ) {
                Text(text = "$totalCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.onSurface)
                Text(text = "Cases", fontSize = 10.sp, color = palette.onSurfaceVariant)
            }
        }
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = palette.surface,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
            modifier = Modifier
                .weight(weight = 1f)
                .fillMaxHeight(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(all = 8.dp),
            ) {
                Text(text = "$passedCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.success)
                Text(text = "Passed", fontSize = 10.sp, color = palette.onSurfaceVariant)
            }
        }
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = palette.surface,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
            modifier = Modifier
                .weight(weight = 1f)
                .fillMaxHeight(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(all = 8.dp),
            ) {
                Text(text = "$errorCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.error)
                Text(text = "Errors", fontSize = 10.sp, color = palette.onSurfaceVariant)
            }
        }
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = palette.primaryTint,
            border = BorderStroke(width = 1.dp, color = palette.primary.copy(alpha = 0.3f)),
            modifier = Modifier
                .weight(weight = 1f)
                .fillMaxHeight()
                .clickable { onInspectClick() },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(all = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(size = 16.dp),
                )
                Text(text = "Inspect", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.primary)
            }
        }
    }
}

@Preview(name = "SampleKpiGrid — Light", showBackground = true, widthDp = 390)
@Composable
private fun SampleKpiGridLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SampleKpiGrid(
            totalCount = 25,
            passedCount = 12,
            errorCount = 2,
            palette = LocalAppTracePalette.current,
            onInspectClick = {},
        )
    }
}

@Preview(name = "SampleKpiGrid — Dark", showBackground = true, widthDp = 390)
@Composable
private fun SampleKpiGridDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SampleKpiGrid(
            totalCount = 25,
            passedCount = 12,
            errorCount = 2,
            palette = LocalAppTracePalette.current,
            onInspectClick = {},
        )
    }
}
