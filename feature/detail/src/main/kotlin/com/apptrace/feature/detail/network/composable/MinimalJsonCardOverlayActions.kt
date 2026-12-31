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
 * Floating top-right Expand/Collapse and Copy icon buttons overlaid inside JSON Tree and Text cards.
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
) {
    val buttonColor = if (palette.isDark) palette.surfaceContainerHigh else palette.surfaceContainer
    val buttonShape = RoundedCornerShape(size = 8.dp)
    val iconTint = if (enabled) {
        palette.primary
    } else {
        palette.onSurfaceVariant.copy(alpha = 0.4f)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (showExpandCollapse) {
            Surface(
                shape = buttonShape,
                color = buttonColor,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .clip(shape = buttonShape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onToggleExpandCollapse),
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
                        tint = iconTint,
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
                .clickable(enabled = enabled, role = Role.Button, onClick = onCopyAll),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(all = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_payload_copy),
                    tint = iconTint,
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
            palette = LocalAppTracePalette.current,
            onToggleExpandCollapse = {},
            onCopyAll = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "MinimalJsonCardOverlayActions — Dark", showBackground = true)
@Composable
private fun MinimalJsonCardOverlayActionsDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalJsonCardOverlayActions(
            showExpandCollapse = true,
            areAllExpanded = false,
            enabled = true,
            palette = LocalAppTracePalette.current,
            onToggleExpandCollapse = {},
            onCopyAll = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
