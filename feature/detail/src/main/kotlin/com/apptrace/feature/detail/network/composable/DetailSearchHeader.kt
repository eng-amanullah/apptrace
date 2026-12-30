package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
 * Top search result indicator row displaying active match index, total match count, and Previous/Next match navigation buttons.
 */
@Composable
internal fun DetailSearchHeader(
    searchQuery: String,
    trimmedQuery: String,
    matchCount: Int?,
    resolvedMatchCount: Int,
    activeMatchIndex: Int,
    palette: AppTracePalette,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (searchQuery.isBlank()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = palette.surface),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(
                text = when {
                    (matchCount == null) || (searchQuery.trim() != trimmedQuery) -> stringResource(
                        id = R.string.apptrace_searching_ellipsis,
                    )
                    resolvedMatchCount > 0 -> stringResource(
                        id = R.string.apptrace_matches_progress,
                        activeMatchIndex.coerceAtMost(maximumValue = resolvedMatchCount - 1) + 1,
                        resolvedMatchCount,
                    )
                    else -> stringResource(id = R.string.apptrace_matches_zero)
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (resolvedMatchCount > 0) palette.primary else palette.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
            ) {
                IconButton(
                    onClick = onPreviousMatch,
                    enabled = resolvedMatchCount > 0,
                    modifier = Modifier.size(size = 32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(id = R.string.apptrace_previous_match),
                        tint = if (resolvedMatchCount > 0) palette.onSurface else palette.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
                IconButton(
                    onClick = onNextMatch,
                    enabled = resolvedMatchCount > 0,
                    modifier = Modifier.size(size = 32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(id = R.string.apptrace_next_match),
                        tint = if (resolvedMatchCount > 0) palette.onSurface else palette.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Preview(name = "DetailSearchHeader — Light", showBackground = true, widthDp = 390)
@Composable
private fun DetailSearchHeaderLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DetailSearchHeader(
            searchQuery = "auth",
            trimmedQuery = "auth",
            matchCount = 12,
            resolvedMatchCount = 12,
            activeMatchIndex = 2,
            palette = LocalAppTracePalette.current,
            onPreviousMatch = {},
            onNextMatch = {},
        )
    }
}

@Preview(name = "DetailSearchHeader — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DetailSearchHeaderDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DetailSearchHeader(
            searchQuery = "token",
            trimmedQuery = "token",
            matchCount = 0,
            resolvedMatchCount = 0,
            activeMatchIndex = 0,
            palette = LocalAppTracePalette.current,
            onPreviousMatch = {},
            onNextMatch = {},
        )
    }
}
