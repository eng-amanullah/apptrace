package com.apptrace.core.ui.common.scrollbar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Shared floating card pill with Jump-to-Top and Jump-to-Bottom icon buttons matching Stitch.
 */
@Composable
internal fun CommonScrollJumpPill(
    canScrollUp: Boolean,
    canScrollDown: Boolean,
    onJumpTop: () -> Unit,
    onJumpBottom: () -> Unit,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val buttonShape = RoundedCornerShape(size = 16.dp)
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerHigh.copy(alpha = 0.95f),
        shadowElevation = 4.dp,
        border = BorderStroke(
            width = 1.dp,
            color = palette.outlineVariant,
        ),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(all = 4.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 32.dp)
                    .clip(shape = buttonShape)
                    .clickable(enabled = canScrollUp, onClick = onJumpTop),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardDoubleArrowUp,
                    contentDescription = stringResource(id = R.string.apptrace_studio_logcat_jump_top),
                    tint = palette.primary.copy(alpha = if (canScrollUp) 1f else 0.35f),
                    modifier = Modifier.size(size = 18.dp),
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant,
                modifier = Modifier
                    .width(width = 20.dp)
                    .padding(vertical = 2.dp),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 32.dp)
                    .clip(shape = buttonShape)
                    .clickable(enabled = canScrollDown, onClick = onJumpBottom),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardDoubleArrowDown,
                    contentDescription = stringResource(id = R.string.apptrace_studio_logcat_jump_bottom),
                    tint = palette.primary.copy(alpha = if (canScrollDown) 1f else 0.35f),
                    modifier = Modifier.size(size = 18.dp),
                )
            }
        }
    }
}

@Preview(name = "CommonScrollJumpPill — Light", showBackground = true)
@Composable
private fun CommonScrollJumpPillLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Box(modifier = Modifier.padding(all = 8.dp)) {
            CommonScrollJumpPill(
                canScrollUp = false,
                canScrollDown = true,
                onJumpTop = {},
                onJumpBottom = {},
                palette = LocalAppTracePalette.current,
            )
        }
    }
}

@Preview(name = "CommonScrollJumpPill — Dark", showBackground = true)
@Composable
private fun CommonScrollJumpPillDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Box(modifier = Modifier.padding(all = 8.dp)) {
            CommonScrollJumpPill(
                canScrollUp = true,
                canScrollDown = true,
                onJumpTop = {},
                onJumpBottom = {},
                palette = LocalAppTracePalette.current,
            )
        }
    }
}
