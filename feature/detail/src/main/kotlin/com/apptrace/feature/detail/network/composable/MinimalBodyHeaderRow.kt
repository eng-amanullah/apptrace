package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Summary toolbar shown above a Request or Response payload body with byte size /
 * key count metadata, an optional selection hint, bordered Expand/Collapse all chip,
 * and labeled Copy / Copy all button matching Stitch.
 */
@Composable
internal fun MinimalBodyHeaderRow(
    summaryMeta: String,
    showSelectHint: Boolean,
    showCopyAction: Boolean,
    copyEnabled: Boolean,
    palette: AppTracePalette,
    onCopyAll: () -> Unit,
    modifier: Modifier = Modifier,
    showExpandCollapseAction: Boolean = false,
    areAllExpanded: Boolean = false,
    onToggleExpandCollapse: () -> Unit = {},
) {
    val actionTint = if (copyEnabled) {
        palette.primary
    } else {
        palette.onSurfaceVariant.copy(alpha = 0.4f)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = summaryMeta,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = palette.onSurface,
            )
            if (showSelectHint) {
                Text(
                    text = stringResource(id = R.string.apptrace_payload_select_hint),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showExpandCollapseAction) {
                IconButton(
                    enabled = copyEnabled,
                    onClick = onToggleExpandCollapse
                ) {
                    Icon(
                        imageVector = if (areAllExpanded) {
                            Icons.Rounded.UnfoldLess
                        } else {
                            Icons.Rounded.UnfoldMore
                        },
                        contentDescription = null,
                        tint = actionTint,
                        modifier = Modifier.size(size = 16.dp),
                    )
                }
            }

            if (showCopyAction) {
                IconButton(
                    enabled = copyEnabled,
                    onClick = onCopyAll
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = actionTint,
                        modifier = Modifier.size(size = 16.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "MinimalBodyHeaderRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun MinimalBodyHeaderRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalBodyHeaderRow(
            summaryMeta = "284 kB • 42 objects",
            showSelectHint = true,
            showCopyAction = true,
            copyEnabled = true,
            showExpandCollapseAction = true,
            areAllExpanded = true,
            palette = LocalAppTracePalette.current,
            onCopyAll = {},
        )
    }
}

@Preview(name = "MinimalBodyHeaderRow — Parsing Dark", showBackground = true, widthDp = 390)
@Composable
private fun MinimalBodyHeaderRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalBodyHeaderRow(
            summaryMeta = "48.2 KB • Parsing…",
            showSelectHint = true,
            showCopyAction = true,
            copyEnabled = false,
            showExpandCollapseAction = true,
            areAllExpanded = false,
            palette = LocalAppTracePalette.current,
            onCopyAll = {},
        )
    }
}
