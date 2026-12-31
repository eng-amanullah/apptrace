package com.apptrace.sample.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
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
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Sticky Bottom Navigation Bar for the Sample App with AppTrace summary & Inspector launcher button.
 */
@Composable
fun SampleBottomBar(
    palette: AppTracePalette,
    onOpenInspector: () -> Unit,
    modifier: Modifier = Modifier,
    capturedCount: Int = 12,
) {
    Surface(
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(insets = WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(weight = 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.primary,
                ) {
                    Box(modifier = Modifier.padding(all = 6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = palette.onPrimary,
                            modifier = Modifier.size(size = 18.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = "App Trace Inspector Hub",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "$capturedCount captured events • Live shade summary",
                        fontSize = 11.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
            CommonButton(
                text = "Open Inspector",
                palette = palette,
                onClick = onOpenInspector,
            )
        }
    }
}

@Preview(name = "SampleBottomBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun SampleBottomBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SampleBottomBar(
            palette = LocalAppTracePalette.current,
            onOpenInspector = {},
        )
    }
}

@Preview(name = "SampleBottomBar — Dark", showBackground = true, widthDp = 390)
@Composable
private fun SampleBottomBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SampleBottomBar(
            palette = LocalAppTracePalette.current,
            onOpenInspector = {},
        )
    }
}
