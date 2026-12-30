package com.apptrace.interfaces.simple.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.interfaces.simple.theme.SimplePalette

/**
 * Centered rounded empty state card used for Empty Request / Empty Response panels.
 */
@Composable
fun SimpleEmptyDetailCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String?,
    palette: AppTracePalette,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 56.dp)
                    .clip(shape = CircleShape)
                    .background(color = palette.surfaceContainerLow),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 26.dp),
                )
            }
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = palette.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (ctaLabel != null) {
                Surface(
                    onClick = onCtaClick,
                    shape = CircleShape,
                    color = palette.primaryTint,
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Text(
                        text = ctaLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onPrimaryTint,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "SimpleEmptyDetailCard — Light", showBackground = true)
@Composable
private fun SimpleEmptyDetailCardLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleEmptyDetailCard(
            icon = Icons.Rounded.Inbox,
            title = "No response body",
            subtitle = "The server returned no body for this call. You can override it with a local mock JSON.",
            ctaLabel = "Override with mock JSON",
            palette = LocalAppTracePalette.current,
            onCtaClick = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "SimpleEmptyDetailCard — Dark", showBackground = true)
@Composable
private fun SimpleEmptyDetailCardDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleEmptyDetailCard(
            icon = Icons.Rounded.Inbox,
            title = "No response body",
            subtitle = "The server returned no body for this call. You can override it with a local mock JSON.",
            ctaLabel = "Override with mock JSON",
            palette = LocalAppTracePalette.current,
            onCtaClick = {},
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
