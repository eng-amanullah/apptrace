package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Top bar action buttons (Toggle Search, Copy cURL, Share) for Network Detail Screen.
 */
@Composable
internal fun NetworkDetailTopBarActions(
    showSearch: Boolean,
    isTabLocked: Boolean,
    canShare: Boolean,
    headerIconTint: Color,
    onToggleSearch: () -> Unit,
    onCopyCurl: () -> Unit,
    onOpenShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionTint = if (isTabLocked) headerIconTint.copy(alpha = 0.4f) else headerIconTint

    Row(modifier = modifier) {
        IconButton(
            onClick = onToggleSearch,
            enabled = !isTabLocked,
            modifier = Modifier.size(size = 40.dp),
        ) {
            Icon(
                imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = stringResource(id = R.string.apptrace_action_search),
                tint = actionTint,
                modifier = Modifier.size(size = 20.dp),
            )
        }
        IconButton(
            onClick = onCopyCurl,
            enabled = !isTabLocked,
            modifier = Modifier.size(size = 40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(id = R.string.apptrace_action_copy_curl),
                tint = actionTint,
                modifier = Modifier.size(size = 20.dp),
            )
        }
        IconButton(
            onClick = onOpenShare,
            enabled = !isTabLocked && canShare,
            modifier = Modifier.size(size = 40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = stringResource(id = R.string.apptrace_action_share),
                tint = if (!isTabLocked && canShare) headerIconTint else headerIconTint.copy(alpha = 0.4f),
                modifier = Modifier.size(size = 20.dp),
            )
        }
    }
}

@Preview(name = "NetworkDetailTopBarActions — Light", showBackground = true)
@Composable
private fun NetworkDetailTopBarActionsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        NetworkDetailTopBarActions(
            showSearch = false,
            isTabLocked = false,
            canShare = true,
            headerIconTint = palette.onPrimary,
            onToggleSearch = {},
            onCopyCurl = {},
            onOpenShare = {},
        )
    }
}
