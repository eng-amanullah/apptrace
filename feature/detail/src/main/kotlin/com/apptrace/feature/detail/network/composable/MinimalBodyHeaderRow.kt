package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.components.CommonJsonViewerMode
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Toolbar shown above a Request or Response payload card with size/count metadata,
 * long-press hint, and optional segmented `Tree | Text/HTML/XML/Raw | Table` mode toggle.
 */
@Composable
internal fun MinimalBodyHeaderRow(
    summaryMeta: String,
    showSelectHint: Boolean,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    showJsonModeToggle: Boolean = false,
    selectedMode: CommonJsonViewerMode = CommonJsonViewerMode.TREE,
    isJsonParsable: Boolean = true,
    hasText: Boolean = true,
    middleLabel: String = "Text",
    onJsonModeChange: (CommonJsonViewerMode) -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = summaryMeta,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = palette.onSurface,
            )
            if (showSelectHint) {
                Text(
                    text = stringResource(id = R.string.apptrace_payload_select_hint),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        }

        if (showJsonModeToggle) {
            MinimalJsonModeToggle(
                selectedMode = selectedMode,
                palette = palette,
                isJsonParsable = isJsonParsable,
                hasText = hasText,
                middleLabel = middleLabel,
                onModeSelected = onJsonModeChange,
            )
        }
    }
}

@Preview(name = "MinimalBodyHeaderRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun MinimalBodyHeaderRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalBodyHeaderRow(
            summaryMeta = "284 kB • 42 objects",
            showSelectHint = true,
            showJsonModeToggle = true,
            selectedMode = CommonJsonViewerMode.TABLE,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

@Preview(name = "MinimalBodyHeaderRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun MinimalBodyHeaderRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalBodyHeaderRow(
            summaryMeta = "10.00 MB • Parsing…",
            showSelectHint = true,
            showJsonModeToggle = true,
            selectedMode = CommonJsonViewerMode.TABLE,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}
