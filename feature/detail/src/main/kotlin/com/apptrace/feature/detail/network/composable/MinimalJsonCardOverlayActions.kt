package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Floating top-right Format, Expand/Collapse, and Copy icon buttons overlaid inside payload cards.
 * Controls enabled states independently for Expand/Collapse vs Copy.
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
    val buttonColor = if (palette.isDark) palette.surfaceContainerHigh else palette.surfaceContainer
    val buttonShape = RoundedCornerShape(size = 8.dp)
    val activeTint = palette.primary
    val disabledTint = palette.onSurfaceVariant.copy(alpha = 0.35f)

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (showFormatButton && onFormat != null) {
            val formatEnabled = copyEnabled && isFormattable
            Surface(
                shape = buttonShape,
                color = buttonColor,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .clip(shape = buttonShape)
                    .clickable(enabled = formatEnabled, role = Role.Button, onClick = onFormat),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(all = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = stringResource(id = R.string.apptrace_format),
                        tint = if (formatEnabled) activeTint else disabledTint,
                        modifier = Modifier.size(size = 16.dp),
                    )
                }
            }
        }
        if (showExpandCollapse) {
            Surface(
                shape = buttonShape,
                color = buttonColor,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .clip(shape = buttonShape)
                    .clickable(
                        enabled = expandCollapseEnabled,
                        role = Role.Button,
                        onClick = onToggleExpandCollapse
                    ),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(all = 6.dp),
                ) {
                    Icon(
                        imageVector = if (areAllExpanded) {
                            Icons.Rounded.UnfoldLess
                        } else {
                            Icons.Rounded.UnfoldMore
                        },
                        contentDescription = stringResource(
                            id = if (areAllExpanded) {
                                R.string.apptrace_payload_collapse_all
                            } else {
                                R.string.apptrace_payload_expand_all
                            },
                        ),
                        tint = if (expandCollapseEnabled) activeTint else disabledTint,
                        modifier = Modifier.size(size = 16.dp),
                    )
                }
            }
        }
        Surface(
            shape = buttonShape,
            color = buttonColor,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
            modifier = Modifier
                .clip(shape = buttonShape)
                .clickable(enabled = copyEnabled, role = Role.Button, onClick = onCopyAll),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(all = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_payload_copy),
                    tint = if (copyEnabled) activeTint else disabledTint,
                    modifier = Modifier.size(size = 16.dp),
                )
            }
        }
    }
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
