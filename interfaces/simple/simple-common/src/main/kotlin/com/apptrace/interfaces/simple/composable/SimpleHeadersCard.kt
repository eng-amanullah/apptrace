package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Collapsible rounded headers card used on the AppTrace Simple Request Detail screen.
 */
@Composable
fun SimpleHeadersCard(
    headers: Map<String, String>,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_detail_headers_count, headers.size),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            if (expanded) {
                SelectionContainer {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        headers.forEach { (key, value) ->
                            Text(
                                text = "$key: $value",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "SimpleHeadersCard — Light", showBackground = true, backgroundColor = 0xFFF8FAF9, widthDp = 390)
@Composable
private fun SimpleHeadersCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleHeadersCard(
            headers = mapOf(
                "content-type" to "application/json",
                "x-request-id" to "req_7190ab",
            ),
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleHeadersCard — Dark", showBackground = true, backgroundColor = 0xFF111414, widthDp = 390)
@Composable
private fun SimpleHeadersCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleHeadersCard(
            headers = mapOf(
                "content-type" to "application/json",
                "cache-control" to "no-store",
            ),
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
