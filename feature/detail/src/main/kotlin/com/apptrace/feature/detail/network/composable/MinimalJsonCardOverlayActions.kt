package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.components.CommonJsonCardOverlayActions
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Floating top-right Format, Expand/Collapse, and Copy icon buttons overlaid inside payload cards.
 * Delegates to [CommonJsonCardOverlayActions] so network and preference JSON cards share one design.
 */
@Composable
internal fun MinimalJsonCardOverlayActions(
    showExpandCollapse: Boolean,
    areAllExpanded: Boolean,
    enabled: Boolean,
    palette: AppTracePalette,
    onToggleExpandCollapse: () -> Unit,
    onCopyAll: () -> Unit,
    modifier: Modifier = Modifier,
    showFormatButton: Boolean = false,
    isFormattable: Boolean = true,
    expandCollapseEnabled: Boolean = enabled,
    copyEnabled: Boolean = enabled,
    onFormat: (() -> Unit)? = null,
) {
    CommonJsonCardOverlayActions(
        showExpandCollapse = showExpandCollapse,
        areAllExpanded = areAllExpanded,
        enabled = enabled,
        palette = palette,
        onToggleExpandCollapse = onToggleExpandCollapse,
        onCopyAll = onCopyAll,
        modifier = modifier,
        showFormatButton = showFormatButton,
        isFormattable = isFormattable,
        expandCollapseEnabled = expandCollapseEnabled,
        copyEnabled = copyEnabled,
        onFormat = onFormat,
    )
}

@Preview(name = "MinimalJsonCardOverlayActions — Light", showBackground = true)
@Composable
private fun MinimalJsonCardOverlayActionsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalJsonCardOverlayActions(
            showExpandCollapse = true,
            areAllExpanded = true,
            enabled = true,
            showFormatButton = true,
            isFormattable = true,
            palette = LocalAppTracePalette.current,
            onToggleExpandCollapse = {},
            onCopyAll = {},
            onFormat = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "MinimalJsonCardOverlayActions — Disabled Format Dark", showBackground = true)
@Composable
private fun MinimalJsonCardOverlayActionsDisabledDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalJsonCardOverlayActions(
            showExpandCollapse = true,
            areAllExpanded = false,
            enabled = false,
            expandCollapseEnabled = false,
            copyEnabled = true,
            palette = LocalAppTracePalette.current,
            onToggleExpandCollapse = {},
            onCopyAll = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
