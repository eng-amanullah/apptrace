package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Full-width pill segmented switcher used in AppTrace Simple screens
 * (Request/Response tabs, Network speed presets, and Interface selector).
 */
@Composable
fun <T> SimpleSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    palette: AppTracePalette,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    usePrimaryActive: Boolean = true,
) {
    val activeBg = when {
        usePrimaryActive -> palette.primary
        palette.isDark -> palette.surfaceContainerHigh
        else -> palette.surfaceContainerLowest
    }
    val activeFg = if (usePrimaryActive) palette.onPrimary else palette.onSurface

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape = CircleShape)
            .background(color = palette.surfaceContainerLow)
            .padding(all = 4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(weight = 1f)
                    .clip(shape = CircleShape)
                    .background(color = if (isSelected) activeBg else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp, horizontal = 8.dp),
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isSelected) activeFg else palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(name = "SimpleSegmentedControl — Light", showBackground = true, backgroundColor = 0xFFF8FAF9, widthDp = 350)
@Composable
private fun SimpleSegmentedControlLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleSegmentedControl(
            options = listOf("a" to "Normal", "b" to "Slow 3G", "c" to "Offline"),
            selected = "a",
            palette = LocalAppTracePalette.current,
            onSelect = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "SimpleSegmentedControl — Dark", showBackground = true, backgroundColor = 0xFF111414, widthDp = 350)
@Composable
private fun SimpleSegmentedControlDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleSegmentedControl(
            options = listOf("res" to "Response", "req" to "Request"),
            selected = "res",
            palette = LocalAppTracePalette.current,
            onSelect = {},
            usePrimaryActive = false,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
