package com.apptrace.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Wraps [SelectionContainer] to track active long-press text selection, close selection on
 * system Back press, and let child click handlers suppress tap-to-copy while selecting text.
 */
@Composable
fun CommonTrackedSelectionContainer(
    modifier: Modifier = Modifier,
    content: @Composable (isSelectionActive: Boolean, dismissSelection: () -> Unit) -> Unit,
) {
    val baseToolbar = LocalTextToolbar.current
    val focusManager = LocalFocusManager.current
    var isSelectionActive by remember { mutableStateOf(value = false) }
    val trackingToolbar = remember(key1 = baseToolbar) {
        TrackingTextToolbar(delegate = baseToolbar) { active ->
            isSelectionActive = active
        }
    }
    val dismissSelection = remember(key1 = focusManager, key2 = trackingToolbar) {
        {
            focusManager.clearFocus(force = true)
            trackingToolbar.hide()
            isSelectionActive = false
        }
    }

    BackHandler(enabled = isSelectionActive) {
        dismissSelection()
    }

    DisposableEffect(key1 = trackingToolbar) {
        onDispose {
            if (trackingToolbar.isMenuShowing) {
                trackingToolbar.hide()
            }
        }
    }

    CompositionLocalProvider(LocalTextToolbar provides trackingToolbar) {
        SelectionContainer(modifier = modifier) {
            content(isSelectionActive, dismissSelection)
        }
    }
}

@Preview(name = "CommonTrackedSelectionContainer — Light", showBackground = true)
@Composable
private fun CommonTrackedSelectionContainerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonTrackedSelectionContainer(modifier = Modifier.padding(all = 16.dp)) { _, _ ->
            Text(
                text = "Long-press to select text; press Back to dismiss selection.",
                color = LocalAppTracePalette.current.onSurface,
            )
        }
    }
}

@Preview(name = "CommonTrackedSelectionContainer — Dark", showBackground = true)
@Composable
private fun CommonTrackedSelectionContainerDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonTrackedSelectionContainer(modifier = Modifier.padding(all = 16.dp)) { _, _ ->
            Text(
                text = "Long-press to select text; press Back to dismiss selection.",
                color = LocalAppTracePalette.current.onSurface,
            )
        }
    }
}
