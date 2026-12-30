package com.apptrace.core.ui.island.composable

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.island.AppTraceIslandManager
import com.apptrace.core.ui.island.model.AppTraceCutoutPosition
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.island.model.IslandPresentation
import com.apptrace.core.ui.island.state.IslandStateHolder
import com.apptrace.core.ui.island.util.IslandColors
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.delay

/**
 * Dynamic Island overlay capsule anchored around the device's camera cutout (or below the
 * StatusBar). Morphs smoothly with spring physics across Compact, Live Peek, and Expanded states.
 */
@Composable
fun DynamicIslandOverlayComposable(
    onInspectClick: (AppTraceIslandEvent) -> Unit = {},
    onHideClick: () -> Unit = {},
) {
    val state by IslandStateHolder.state.collectAsState()
    if (!state.isVisible) return

    var presentation by remember { mutableStateOf(value = IslandPresentation.COMPACT) }
    val activeEvent = state.activeEvent

    LaunchedEffect(key1 = state.peekSequence) {
        if (state.peekSequence > 0 && activeEvent != null && presentation != IslandPresentation.EXPANDED) {
            presentation = IslandPresentation.PEEK
            delay(timeMillis = state.autoCollapseDelayMs.coerceAtLeast(1_500L))
            if (presentation == IslandPresentation.PEEK) {
                presentation = IslandPresentation.COMPACT
            }
        }
    }

    val cornerRadius by animateDpAsState(
        targetValue = if (presentation == IslandPresentation.EXPANDED) 24.dp else 17.dp,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "island_corner_radius",
    )
    val targetBorderColor = when {
        presentation == IslandPresentation.PEEK && activeEvent != null -> {
            IslandColors.accentFor(activeEvent.category).copy(alpha = 0.65f)
        }
        else -> IslandColors.Border
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        label = "island_border_color",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(size = cornerRadius),
        color = IslandColors.Background,
        border = BorderStroke(
            width = if (presentation == IslandPresentation.PEEK) 1.25.dp else 1.dp,
            color = borderColor,
        ),
        shadowElevation = 14.dp,
        modifier = Modifier
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                presentation = when (presentation) {
                    IslandPresentation.COMPACT,
                    IslandPresentation.PEEK,
                    -> IslandPresentation.EXPANDED

                    IslandPresentation.EXPANDED -> IslandPresentation.COMPACT
                }
            },
    ) {
        when (presentation) {
            IslandPresentation.EXPANDED -> AppTraceIslandExpandedCard(
                event = activeEvent,
                apiCount = state.apiCount,
                crashCount = state.crashCount,
                eventCount = state.eventCount,
                isPaused = state.isPaused,
                hostAppName = state.hostAppName,
                cutoutHeightDp = state.cutoutHeightDp,
                isOverCutout = state.isOverCutout,
                onInspectClick = {
                    presentation = IslandPresentation.COMPACT
                    if (activeEvent != null) {
                        onInspectClick(activeEvent)
                    } else {
                        onHideClick()
                    }
                },
                onTogglePauseClick = { AppTraceIslandManager.togglePaused() },
                onCollapseClick = { presentation = IslandPresentation.COMPACT },
                modifier = Modifier.width(width = 348.dp),
            )

            IslandPresentation.PEEK -> if (activeEvent != null) {
                AppTraceIslandLivePeekPill(event = activeEvent)
            } else {
                AppTraceIslandCompactIndicator(
                    apiCount = state.apiCount,
                    crashCount = state.crashCount,
                    eventCount = state.eventCount,
                    isPaused = state.isPaused,
                    cutoutWidthDp = state.cutoutWidthDp,
                    cutoutPosition = state.cutoutPosition,
                    isOverCutout = state.isOverCutout,
                )
            }

            IslandPresentation.COMPACT -> AppTraceIslandCompactIndicator(
                apiCount = state.apiCount,
                crashCount = state.crashCount,
                eventCount = state.eventCount,
                isPaused = state.isPaused,
                cutoutWidthDp = state.cutoutWidthDp,
                cutoutPosition = state.cutoutPosition,
                isOverCutout = state.isOverCutout,
            )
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
                apiCount = 14,
                crashCount = 2,
                eventCount = 8,
                isOverCutout = false,
                cutoutWidthDp = 22,
                cutoutPosition = AppTraceCutoutPosition.CENTER_PUNCH_HOLE,
                activeEvent = AppTraceIslandEvent(
                    id = "1",
                    category = AppTraceIslandCategory.HTTP_SUCCESS,
                    priority = AppTraceIslandEventPriority.NORMAL,
                    title = "POST /v1/eligibility",
                    subtitle = "HTTP 200 · 114 ms",
                    statusCode = 200,
                    durationMs = 114L,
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
                apiCount = 14,
                crashCount = 2,
                eventCount = 8,
                isOverCutout = false,
                cutoutWidthDp = 22,
                cutoutPosition = AppTraceCutoutPosition.CENTER_PUNCH_HOLE,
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
