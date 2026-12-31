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
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Segmented `Tree | Text` toggle shown in the JSON payload toolbar to switch between
 * syntax-highlighted Tree view and formatted collapsible JSON Text view.
 */
@Composable
internal fun MinimalJsonModeToggle(
    isTreeMode: Boolean,
    palette: AppTracePalette,
    onModeSelected: (isTree: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (palette.isDark) palette.surfaceContainer else palette.surfaceContainerLow
    val tabShape = RoundedCornerShape(size = 6.dp)

    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(all = 2.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(shape = tabShape)
                    .background(color = if (isTreeMode) palette.primary else Color.Transparent)
                    .semantics { selected = isTreeMode }
                    .clickable(role = Role.Tab) { onModeSelected(true) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_json_mode_tree),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isTreeMode) palette.onPrimary else palette.onSurfaceVariant,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(shape = tabShape)
                    .background(color = if (!isTreeMode) palette.primary else Color.Transparent)
                    .semantics { selected = !isTreeMode }
                    .clickable(role = Role.Tab) { onModeSelected(false) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_json_mode_text),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!isTreeMode) palette.onPrimary else palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(name = "MinimalJsonModeToggle — Tree Light", showBackground = true)
@Composable
private fun MinimalJsonModeToggleLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalJsonModeToggle(
            isTreeMode = true,
            palette = LocalAppTracePalette.current,
            onModeSelected = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "MinimalJsonModeToggle — Text Dark", showBackground = true)
@Composable
private fun MinimalJsonModeToggleDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalJsonModeToggle(
            isTreeMode = false,
            palette = LocalAppTracePalette.current,
            onModeSelected = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
