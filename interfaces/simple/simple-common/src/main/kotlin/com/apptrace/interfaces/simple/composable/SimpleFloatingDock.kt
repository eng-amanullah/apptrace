package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleConstants

/**
 * Centered 3-icon floating pill dock for navigating Live, Tools, and Settings in Simple mode.
 */
@Composable
fun SimpleFloatingDock(
    selectedTab: Int,
    palette: AppTracePalette,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        Triple(
            SimpleConstants.TAB_LIVE,
            Icons.Rounded.Sensors to Icons.Outlined.Sensors,
            R.string.apptrace_simple_nav_live,
        ),
        Triple(
            SimpleConstants.TAB_TOOLS,
            Icons.Rounded.Handyman to Icons.Outlined.Handyman,
            R.string.apptrace_simple_nav_tools,
        ),
        Triple(
            SimpleConstants.TAB_SETTINGS,
            Icons.Rounded.Tune to Icons.Outlined.Tune,
            R.string.apptrace_simple_nav_settings,
        ),
    )

    val dockContainerColor = if (palette.isDark) {
        palette.surfaceContainerHigh
    } else {
        palette.inverseSurface
    }
    val inactiveIconColor = if (palette.isDark) {
        palette.onSurfaceVariant
    } else {
        palette.inverseOnSurface.copy(alpha = 0.75f)
    }

    Surface(
        shape = CircleShape,
        color = dockContainerColor,
        shadowElevation = if (palette.isDark) 0.dp else 4.dp,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(all = 8.dp),
        ) {
            items.forEach { (tabIndex, icons, descRes) ->
                val isSelected = selectedTab == tabIndex
                val bgColor = if (isSelected) palette.primary else Color.Transparent
                val fgColor = if (isSelected) palette.onPrimary else inactiveIconColor
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(width = 48.dp)
                        .height(height = 44.dp)
                        .clip(shape = CircleShape)
                        .background(color = bgColor)
                        .clickable(role = Role.Tab) { onSelectTab(tabIndex) },
                ) {
                    Icon(
                        imageVector = if (isSelected) icons.first else icons.second,
                        contentDescription = stringResource(id = descRes),
                        tint = fgColor,
                        modifier = Modifier.size(size = 22.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "SimpleFloatingDock — Light", showBackground = true, backgroundColor = 0xFFF8FAF9)
@Composable
private fun SimpleFloatingDockLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleFloatingDock(
            selectedTab = SimpleConstants.TAB_LIVE,
            palette = LocalAppTracePalette.current,
            onSelectTab = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "SimpleFloatingDock — Dark", showBackground = true, backgroundColor = 0xFF111414)
@Composable
private fun SimpleFloatingDockDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleFloatingDock(
            selectedTab = SimpleConstants.TAB_TOOLS,
            palette = LocalAppTracePalette.current,
            onSelectTab = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
