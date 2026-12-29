package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
 * Top summary header bar for the Deeplinks tab displaying title, total count, and VERIFIED status badge.
 */
@Composable
internal fun DeeplinksHeaderBar(
    count: Int,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Text(
                    text = "Response Deep Links ($count)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
                Text(
                    text = "Auto-extracted from 200 OK JSON response",
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.success.copy(alpha = 0.15f),
            ) {
                Text(
                    text = "VERIFIED",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.success,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = dividerColor)
    }
}

@Preview(name = "DeeplinksHeaderBar — Light", showBackground = true, widthDp = 360)
@Composable
private fun DeeplinksHeaderBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeeplinksHeaderBar(
            count = 4,
            palette = LocalAppTracePalette.current,
        )
    }
}
