package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleConstants

/**
 * 3-tab top navigation pill bar matching the Stitch AppTrace Simple "Top Navigation View".
 */
@Composable
fun SimpleTopNavBar(
    selectedTab: Int,
    palette: AppTracePalette,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        Triple(SimpleConstants.TAB_LIVE, R.string.apptrace_simple_live_title, Icons.Rounded.Sensors),
        Triple(SimpleConstants.TAB_TOOLS, R.string.apptrace_simple_tools_title, Icons.Rounded.Handyman),
        Triple(SimpleConstants.TAB_SETTINGS, R.string.apptrace_simple_settings_title, Icons.Rounded.Tune),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(shape = CircleShape)
            .background(color = palette.surfaceContainerLow)
            .padding(all = 4.dp),
    ) {
        tabs.forEach { (tabIndex, labelRes, icon) ->
            val selected = selectedTab == tabIndex
            val contentColor = if (selected) palette.onPrimary else palette.onSurfaceVariant
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(weight = 1f)
                    .clip(shape = CircleShape)
                    .background(color = if (selected) palette.primary else Color.Transparent)
                    .clickable { onSelectTab(tabIndex) }
                    .padding(vertical = 8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(size = 18.dp),
                )
                Spacer(modifier = Modifier.width(width = 4.dp))
                Text(
                    text = stringResource(id = labelRes),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview(name = "SimpleTopNavBar — Light", showBackground = true)
@Composable
private fun SimpleTopNavBarLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleTopNavBar(
            selectedTab = SimpleConstants.TAB_LIVE,
            palette = LocalAppTracePalette.current,
            onSelectTab = {},
            modifier = Modifier.padding(vertical = 12.dp),
        )
    }
}

@Preview(name = "SimpleTopNavBar — Dark", showBackground = true)
@Composable
private fun SimpleTopNavBarDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleTopNavBar(
            selectedTab = SimpleConstants.TAB_TOOLS,
            palette = LocalAppTracePalette.current,
            onSelectTab = {},
            modifier = Modifier.padding(vertical = 12.dp),
        )
    }
}
