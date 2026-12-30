package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
 * Deep link card rendered inside Simple Request Detail when a custom URI is found.
 */
@Composable
fun SimpleDeepLinkCard(
    deepLink: String,
    palette: AppTracePalette,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 40.dp)
                    .clip(shape = CircleShape)
                    .background(color = palette.primaryTint),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = palette.onPrimaryTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_detail_deep_link_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                Text(
                    text = deepLink,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                onClick = onOpen,
                shape = CircleShape,
                color = palette.primaryTint,
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_action_open),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onPrimaryTint,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Preview(name = "SimpleDeepLinkCard — Light", showBackground = true)
@Composable
private fun SimpleDeepLinkCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleDeepLinkCard(
            deepLink = "shopapp://orders/ord_44291",
            palette = LocalAppTracePalette.current,
            onOpen = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleDeepLinkCard — Dark", showBackground = true)
@Composable
private fun SimpleDeepLinkCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleDeepLinkCard(
            deepLink = "shopapp://orders/ord_44291",
            palette = LocalAppTracePalette.current,
            onOpen = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
