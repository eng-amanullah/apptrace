package com.apptrace.core.ui.island.composable

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.island.state.IslandStateHolder
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * WindowManager Compose overlay UI using [animateContentSize] for smooth, flicker-free morphing.
 */
@Composable
fun DynamicIslandOverlayComposable(
    palette: AppTracePalette = LocalAppTracePalette.current,
    onInspectClick: (AppTraceIslandEvent) -> Unit = {},
) {
    val state by IslandStateHolder.state.collectAsState()
    if (!state.isVisible) return

    var expanded by remember { mutableStateOf(value = false) }
    val activeEvent = state.activeEvent
    val category = activeEvent?.category ?: AppTraceIslandCategory.HTTP_SUCCESS
    val badgeColor = when (category) {
        AppTraceIslandCategory.CRASH, AppTraceIslandCategory.ANR, AppTraceIslandCategory.HTTP_ERROR -> palette.error
        AppTraceIslandCategory.MOCK -> palette.warning
        AppTraceIslandCategory.PERFORMANCE -> palette.info
        else -> palette.primary
    }

    Surface(
        shape = RoundedCornerShape(size = 24.dp),
        color = palette.surface,
        shadowElevation = 8.dp,
        modifier = Modifier
            .animateContentSize()
            .clip(shape = RoundedCornerShape(size = 24.dp))
            .clickable { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            // Compact Header Row with Cutout Spacer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.widthIn(min = 190.dp, max = if (expanded) 340.dp else 240.dp),
            ) {
                if (state.isLeftCutout) {
                    Spacer(modifier = Modifier.width(width = state.cutoutWidthDp.dp))
                }

                Box(
                    modifier = Modifier
                        .size(size = 8.dp)
                        .clip(shape = CircleShape)
                        .background(color = badgeColor),
                )

                Text(
                    text = activeEvent?.title?.take(n = 20) ?: "AppTrace Live",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f),
                )

                if (!state.isLeftCutout && state.cutoutWidthDp > 0) {
                    Spacer(modifier = Modifier.width(width = state.cutoutWidthDp.dp))
                }

                if (state.activeEventCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(size = 10.dp),
                        color = palette.primary.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = "×${state.activeEventCount}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Expanded content shown when tapped
            if (expanded && activeEvent != null) {
                AppTraceIslandExpandedCard(
                    event = activeEvent,
                    palette = palette,
                    onInspectClick = { onInspectClick(activeEvent) },
                    onDismissClick = { expanded = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
            }
        }
    }
}

@Preview(name = "DynamicIslandOverlayComposable — Compact Light", showBackground = true)
@Composable
private fun DynamicIslandOverlayComposableCompactLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        IslandStateHolder.update {
            it.copy(
                isVisible = true,
                activeEventCount = 2,
                activeEvent = AppTraceIslandEvent(
                    id = "1",
                    category = AppTraceIslandCategory.HTTP_ERROR,
                    priority = AppTraceIslandEventPriority.HIGH,
                    title = "POST /api/v1/auth",
                    subtitle = "HTTP 500 · 142 ms",
                ),
            )
        }
        DynamicIslandOverlayComposable()
    }
}

@Preview(name = "DynamicIslandOverlayComposable — Compact Dark", showBackground = true)
@Composable
private fun DynamicIslandOverlayComposableCompactDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        IslandStateHolder.update {
            it.copy(
                isVisible = true,
                activeEventCount = 1,
                activeEvent = AppTraceIslandEvent(
                    id = "2",
                    category = AppTraceIslandCategory.CRASH,
                    priority = AppTraceIslandEventPriority.CRITICAL,
                    title = "NullPointerException",
                    subtitle = "CheckoutActivity.kt:142",
                ),
            )
        }
        DynamicIslandOverlayComposable()
    }
}
