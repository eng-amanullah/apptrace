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

/**
 * Top summary header bar for the Deeplinks tab displaying title, total count,
 * and VERIFIED status pill matching Stitch.
 */
@Composable
internal fun DeeplinksHeaderBar(
    count: Int,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = palette.surface),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_deeplink_header_title, count),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_deeplink_header_subtitle),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = palette.success.copy(alpha = 0.14f),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_deeplink_verified),
                    fontSize = 12.sp,
                    lineHeight = 12.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.success,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Preview(name = "DeeplinksHeaderBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun DeeplinksHeaderBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeeplinksHeaderBar(
            count = 4,
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "DeeplinksHeaderBar — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DeeplinksHeaderBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DeeplinksHeaderBar(
            count = 2,
            palette = LocalAppTracePalette.current,
        )
    }
}
