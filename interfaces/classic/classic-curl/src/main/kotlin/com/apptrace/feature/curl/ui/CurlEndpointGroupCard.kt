package com.apptrace.feature.curl.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.CurlEndpointGroup
import com.apptrace.feature.curl.data.StoredCurlRequest
import java.net.URI

/**
 * Collapsible endpoint group card for saved cURL commands styled to match the Stitch Saved cURL card.
 */
@Composable
internal fun CurlEndpointGroupCard(
    group: CurlEndpointGroup,
    palette: AppTracePalette,
    selectedIds: Set<Long>,
    expandedItemId: Long? = null,
    onItemClick: (StoredCurlRequest) -> Unit,
    onItemLongClick: (StoredCurlRequest) -> Unit,
    isExpanded: Boolean? = null,
    onToggleExpanded: (() -> Unit)? = null,
    onLoad: ((StoredCurlRequest) -> Unit)? = null,
    onDelete: ((StoredCurlRequest) -> Unit)? = null,
    onCopy: ((String) -> Unit)? = null,
) {
    var localExpanded by rememberSaveable(group.key) { mutableStateOf(false) }
    val expanded = isExpanded ?: localExpanded
    val toggleExpanded: () -> Unit = onToggleExpanded ?: { localExpanded = !localExpanded }
    val (method, urlPart) = remember(key1 = group.endpointLabel) {
        val parts = group.endpointLabel.split(" ", limit = 2)
        if (parts.size == 2) parts[0] to parts[1] else "cURL" to group.endpointLabel
    }
    val (host, path) = remember(key1 = urlPart) {
        runCatching {
            val uri = URI(urlPart)
            uri.host.orEmpty() to (uri.path?.ifBlank { "/" } ?: urlPart)
        }.getOrDefault("" to urlPart)
    }
    val isGet = method.equals(other = "GET", ignoreCase = true)
    val methodBg = if (isGet) palette.successSoft else palette.primary.copy(alpha = 0.15f)
    val methodFg = if (isGet) palette.success else palette.primary
    val count = group.requests.size
    val subtitleText = listOfNotNull(
        host.ifEmpty { null },
        "$count saved cURL ${if (count == 1) "request" else "requests"}",
    ).joinToString(separator = " • ")

    Surface(
        color = palette.surfaceContainerLow,
        shape = RoundedCornerShape(size = 12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) palette.primary.copy(alpha = 0.5f) else palette.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = toggleExpanded)
                    .padding(all = 12.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(size = 6.dp),
                            color = methodBg,
                        ) {
                            Text(
                                text = method,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                color = methodFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = path,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = subtitleText,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                ) {
                    Text(
                        text = count.toString(),
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.onSurfaceVariant,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(
                            id = if (expanded) {
                                R.string.apptrace_studio_collapse
                            } else {
                                R.string.apptrace_studio_expand
                            },
                        ),
                        tint = if (expanded) palette.primary else palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            }
            if (expanded) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
                ) {
                    group.requests.forEach { item ->
                        CurlHistoryItem(
                            item = item,
                            palette = palette,
                            isSelected = item.id in selectedIds,
                            isExpanded = item.id == expandedItemId,
                            onClick = { onItemClick(item) },
                            onLongClick = { onItemLongClick(item) },
                            onLoad = onLoad,
                            onDelete = onDelete,
                            onCopy = onCopy,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "CurlEndpointGroupCard — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun CurlEndpointGroupCardPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlEndpointGroupCard(
            group = CurlEndpointGroup(
                key = "GET https://api.example.com/users",
                endpointLabel = "GET https://api.example.com/users",
                requests = listOf(
                    StoredCurlRequest(1, "curl https://api.example.com/users", "saved", 2),
                    StoredCurlRequest(2, "curl 'https://api.example.com/users?page=2'", "executed", 1),
                ),
            ),
            palette = LocalAppTracePalette.current,
            selectedIds = emptySet(),
            onItemClick = {},
            onItemLongClick = {},
        )
    }
}

@Preview(name = "CurlEndpointGroupCard — Collapsed Dark", showBackground = true, widthDp = 390)
@Composable
private fun CurlEndpointGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CurlEndpointGroupCard(
            group = CurlEndpointGroup(
                key = "GET https://api.example.com/users",
                endpointLabel = "GET https://api.example.com/users",
                requests = listOf(
                    StoredCurlRequest(1, "curl https://api.example.com/users", "saved", 2),
                    StoredCurlRequest(2, "curl 'https://api.example.com/users?page=2'", "executed", 1),
                ),
            ),
            palette = LocalAppTracePalette.current,
            selectedIds = emptySet(),
            onItemClick = {},
            onItemLongClick = {},
        )
    }
}
