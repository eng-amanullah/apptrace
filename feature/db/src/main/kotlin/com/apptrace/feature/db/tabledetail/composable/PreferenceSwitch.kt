package com.apptrace.feature.db.tabledetail.composable

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact 36x20dp inline toggle switch used for Boolean rows in the Preferences view.
 */
@Composable
internal fun PreferenceSwitch(
    checked: Boolean,
    palette: AppTracePalette,
    onCheckedChange: (checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.primary else palette.outlineVariant,
        label = "pref_switch_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 16.dp else 0.dp,
        label = "pref_switch_thumb",
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .size(width = 36.dp, height = 20.dp)
            .clip(shape = CircleShape)
            .background(color = trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(all = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(size = 16.dp)
                .clip(shape = CircleShape)
                .background(color = palette.surface),
        )
    }
}

@Preview(name = "PreferenceSwitch — Checked Light", showBackground = true)
@Composable
private fun PreferenceSwitchCheckedLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PreferenceSwitch(
            checked = true,
            palette = LocalAppTracePalette.current,
            onCheckedChange = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "PreferenceSwitch — Unchecked Dark", showBackground = true)
@Composable
private fun PreferenceSwitchUncheckedDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PreferenceSwitch(
            checked = false,
            palette = LocalAppTracePalette.current,
            onCheckedChange = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
