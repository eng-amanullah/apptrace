package com.apptrace.core.ui.island.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Expanded card view for the AppTrace Dynamic Island displaying category badge,
 * event title, subtitle, duration/status, and "Inspect in AppTrace" action button.
 */
@Composable
internal fun AppTraceIslandExpandedCard(
    event: AppTraceIslandEvent,
    palette: AppTracePalette,
    onInspectClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = event.category
    val badgeBg = when (category) {
        AppTraceIslandCategory.CRASH, AppTraceIslandCategory.ANR, AppTraceIslandCategory.HTTP_ERROR -> palette.error.copy(alpha = 0.15f)
        AppTraceIslandCategory.MOCK -> palette.warning.copy(alpha = 0.15f)
        AppTraceIslandCategory.PERFORMANCE -> palette.info.copy(alpha = 0.15f)
        else -> palette.primary.copy(alpha = 0.15f)
    }
    val badgeFg = when (category) {
        AppTraceIslandCategory.CRASH, AppTraceIslandCategory.ANR, AppTraceIslandCategory.HTTP_ERROR -> palette.error
        AppTraceIslandCategory.MOCK -> palette.warning
        AppTraceIslandCategory.PERFORMANCE -> palette.info
        else -> palette.primary
    }

    Surface(
        shape = RoundedCornerShape(size = 16.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(size = 6.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = category.name,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                IconButton(
                    onClick = onDismissClick,
                    modifier = Modifier.size(size = 28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 18.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                Text(
                    text = event.title,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = event.subtitle,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onInspectClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(size = 16.dp),
                )
                Text(
                    text = "Inspect in AppTrace",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Preview(name = "AppTraceIslandExpandedCard — Light", showBackground = true, widthDp = 340)
@Composable
private fun AppTraceIslandExpandedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        AppTraceIslandExpandedCard(
            event = AppTraceIslandEvent(
                id = "1",
                category = AppTraceIslandCategory.HTTP_ERROR,
                priority = AppTraceIslandEventPriority.HIGH,
                title = "POST /api/v1/auth/login",
                subtitle = "HTTP 500 Internal Server Error · 184 ms",
            ),
            palette = LocalAppTracePalette.current,
            onInspectClick = {},
            onDismissClick = {},
        )
    }
}

@Preview(name = "AppTraceIslandExpandedCard — Dark", showBackground = true, widthDp = 340)
@Composable
private fun AppTraceIslandExpandedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        AppTraceIslandExpandedCard(
            event = AppTraceIslandEvent(
                id = "2",
                category = AppTraceIslandCategory.CRASH,
                priority = AppTraceIslandEventPriority.CRITICAL,
                title = "NullPointerException",
                subtitle = "CheckoutActivity.kt:142 in performCheckout()",
            ),
            palette = LocalAppTracePalette.current,
            onInspectClick = {},
            onDismissClick = {},
        )
    }
}
