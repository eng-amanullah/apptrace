package com.apptrace.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * Stitch-aligned top JSON Viewer Header matching the HTML Spec screenshot 100% pixel-for-pixel.
 * Displays "Body · JSON" on the left and a 3-pill toggle group ("Tree", "Raw", "Table") on the right.
 */
@Composable
fun CommonJsonViewerHeader(
    selectedMode: CommonJsonViewerMode,
    palette: AppTracePalette,
    onModeSelect: (CommonJsonViewerMode) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Body · JSON",
    isJsonParsable: Boolean = true,
    hasRawText: Boolean = true,
    middleLabel: String = stringResource(id = R.string.apptrace_json_mode_raw),
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = palette.surfaceContainerLow,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(all = 2.dp),
            ) {
                CommonJsonViewerMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val isEnabled = when (mode) {
                        CommonJsonViewerMode.TREE -> isJsonParsable
                        CommonJsonViewerMode.TABLE -> isJsonParsable
                        CommonJsonViewerMode.RAW -> hasRawText
                    }
                    val label = when (mode) {
                        CommonJsonViewerMode.TREE -> stringResource(id = R.string.apptrace_json_mode_tree)
                        CommonJsonViewerMode.RAW -> middleLabel
                        CommonJsonViewerMode.TABLE -> stringResource(id = R.string.apptrace_json_mode_table)
                    }
                    val textColor = when {
                        !isEnabled -> palette.disabledContentColor
                        isSelected -> palette.onPrimary
                        else -> palette.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(percent = 50),
                        color = if (isSelected && isEnabled) palette.primary else palette.surfaceContainerLow,
                        modifier = Modifier.clickable(enabled = isEnabled) { onModeSelect(mode) },
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected && isEnabled) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "CommonJsonViewerHeader — Light", showBackground = true, widthDp = 390)
@Composable
private fun CommonJsonViewerHeaderLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonJsonViewerHeader(
            selectedMode = CommonJsonViewerMode.TABLE,
            palette = LocalAppTracePalette.current,
            onModeSelect = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "CommonJsonViewerHeader — Dark", showBackground = true, widthDp = 390)
@Composable
private fun CommonJsonViewerHeaderDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonJsonViewerHeader(
            selectedMode = CommonJsonViewerMode.TABLE,
            palette = LocalAppTracePalette.current,
            onModeSelect = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
