package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
 * Segmented 3-pill toggle (`Tree | Text/HTML/XML/Raw | Table`) matching Stitch spec.
 * Disables Tree and Table pills for non-JSON payloads, selecting middle pill (Text/HTML/XML/Raw).
 */
@Composable
internal fun MinimalJsonModeToggle(
    selectedMode: CommonJsonViewerMode,
    palette: AppTracePalette,
    onModeSelected: (CommonJsonViewerMode) -> Unit,
    modifier: Modifier = Modifier,
    isJsonParsable: Boolean = true,
    hasText: Boolean = true,
    middleLabel: String = "Text",
) {
    val containerColor = if (palette.isDark) palette.surfaceContainer else palette.surfaceContainerLow
    val tabShape = RoundedCornerShape(percent = 50)

    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(all = 2.dp),
        ) {
            CommonJsonViewerMode.entries.forEach { mode ->
                val isEnabled = when (mode) {
                    CommonJsonViewerMode.TREE -> isJsonParsable
                    CommonJsonViewerMode.TABLE -> isJsonParsable
                    CommonJsonViewerMode.RAW -> hasText
                }
                val isSelected = if (!isJsonParsable && hasText) {
                    mode == CommonJsonViewerMode.RAW
                } else {
                    mode == selectedMode
                }

                val label = when (mode) {
                    CommonJsonViewerMode.TREE -> stringResource(id = R.string.apptrace_json_mode_tree)
                    CommonJsonViewerMode.RAW -> middleLabel
                    CommonJsonViewerMode.TABLE -> "Table"
                }

                val textColor = when {
                    !isEnabled -> palette.disabledContentColor
                    isSelected -> palette.onPrimary
                    else -> palette.onSurfaceVariant
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(shape = tabShape)
                        .background(color = if (isSelected && isEnabled) palette.primary else Color.Transparent)
                        .semantics { selected = isSelected }
                        .clickable(enabled = isEnabled, role = Role.Tab) { onModeSelected(mode) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.2.sp,
                        fontWeight = if (isSelected && isEnabled) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                    )
                }
            }
        }
    }
}

@Preview(name = "MinimalJsonModeToggle — Table Light", showBackground = true)
@Composable
private fun MinimalJsonModeToggleLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalJsonModeToggle(
            selectedMode = CommonJsonViewerMode.TABLE,
            palette = LocalAppTracePalette.current,
            onModeSelected = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "MinimalJsonModeToggle — HTML Disabled Dark", showBackground = true)
@Composable
private fun MinimalJsonModeToggleHtmlDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalJsonModeToggle(
            selectedMode = CommonJsonViewerMode.RAW,
            palette = LocalAppTracePalette.current,
            isJsonParsable = false,
            hasText = true,
            middleLabel = "HTML",
            onModeSelected = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
