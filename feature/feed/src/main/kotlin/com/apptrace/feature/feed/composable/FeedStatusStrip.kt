package com.apptrace.feature.feed.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonStripIconButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact status strip below the Activity Feed filter bar showing the unseen count
 * and icon-only quick actions for density, grouping, inline preview expansion, and filtering.
 */
@Composable
internal fun FeedStatusStrip(
    unseenCount: Int,
    anyExpanded: Boolean,
    showExpandAll: Boolean,
    isCompact: Boolean,
    isGrouped: Boolean,
    onlyUnseen: Boolean,
    palette: AppTracePalette,
    onToggleExpandAll: () -> Unit,
    onToggleCompact: () -> Unit,
    onToggleGrouped: () -> Unit,
    onToggleUnseenOnly: () -> Unit,
    modifier: Modifier = Modifier,
    hasEntries: Boolean = true,
    canGroup: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = palette.surfaceContainerLow),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(weight = 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(size = 8.dp)
                        .clip(shape = CircleShape)
                        .background(color = palette.primary),
                )
                Text(
                    modifier = Modifier
                        .fillMaxWidth(),
                    text = stringResource(id = R.string.apptrace_feed_unseen_count, unseenCount),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceVariant,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 2.dp),
            ) {
                CommonStripIconButton(
                    icon = if (anyExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                    contentDescription = stringResource(
                        id = if (anyExpanded) {
                            R.string.apptrace_feed_collapse_all
                        } else {
                            R.string.apptrace_feed_expand_all
                        },
                    ),
                    active = false,
                    enabled = isGrouped && showExpandAll,
                    palette = palette,
                    onClick = onToggleExpandAll,
                )
                CommonStripIconButton(
                    icon = if (isCompact) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewHeadline,
                    contentDescription = stringResource(id = R.string.apptrace_feed_toggle_compact),
                    active = isCompact,
                    enabled = hasEntries,
                    palette = palette,
                    onClick = onToggleCompact,
                )
                CommonStripIconButton(
                    icon = Icons.Rounded.Layers,
                    contentDescription = stringResource(id = R.string.apptrace_feed_toggle_grouped),
                    active = isGrouped && canGroup,
                    enabled = canGroup,
                    palette = palette,
                    onClick = onToggleGrouped,
                )
                CommonStripIconButton(
                    icon = Icons.Rounded.MarkChatUnread,
                    contentDescription = stringResource(id = R.string.apptrace_feed_unseen_only),
                    active = onlyUnseen,
                    enabled = unseenCount > 0,
                    palette = palette,
                    onClick = onToggleUnseenOnly,
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )
    }
}

@Preview(name = "FeedStatusStrip — Light", showBackground = true, widthDp = 390)
@Composable
private fun FeedStatusStripLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FeedStatusStrip(
            unseenCount = 3,
            anyExpanded = true,
            showExpandAll = true,
            isCompact = false,
            isGrouped = false,
            onlyUnseen = false,
            palette = LocalAppTracePalette.current,
            onToggleExpandAll = {},
            onToggleCompact = {},
            onToggleGrouped = {},
            onToggleUnseenOnly = {},
        )
    }
}

@Preview(name = "FeedStatusStrip — Active Filters Dark", showBackground = true, widthDp = 390)
@Composable
private fun FeedStatusStripDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        FeedStatusStrip(
            unseenCount = 1,
            anyExpanded = false,
            showExpandAll = false,
            isCompact = true,
            isGrouped = true,
            onlyUnseen = true,
            palette = LocalAppTracePalette.current,
            onToggleExpandAll = {},
            onToggleCompact = {},
            onToggleGrouped = {},
            onToggleUnseenOnly = {},
        )
    }
}
