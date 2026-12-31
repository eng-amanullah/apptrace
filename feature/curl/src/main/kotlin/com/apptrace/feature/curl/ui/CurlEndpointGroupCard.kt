package com.apptrace.feature.curl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.network.CurlParser
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonFeedStyleGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.CurlEndpointGroup
import com.apptrace.feature.curl.data.StoredCurlRequest
import java.net.URI
import java.util.Locale

/**
 * Edge-to-edge expandable endpoint group for saved cURL commands styled identically to Activity Feed's group card.
 */
@Composable
internal fun CurlEndpointGroupCard(
    group: CurlEndpointGroup,
    palette: AppTracePalette,
    selectedIds: Set<Long>,
    onItemClick: (StoredCurlRequest) -> Unit,
    onItemLongClick: (StoredCurlRequest) -> Unit,
    modifier: Modifier = Modifier,
    isItemExpanded: (Long) -> Boolean = { false },
    isExpanded: Boolean? = null,
    onToggleExpanded: (() -> Unit)? = null,
    onLoad: ((StoredCurlRequest) -> Unit)? = null,
    onDelete: ((StoredCurlRequest) -> Unit)? = null,
    onCopy: ((String) -> Unit)? = null,
) {
    var localExpanded by rememberSaveable(group.key) { mutableStateOf(value = false) }
    val expanded = isExpanded ?: localExpanded
    val toggleExpanded: () -> Unit = onToggleExpanded ?: { localExpanded = !localExpanded }
    val parsedRequests = remember(key1 = group.requests) {
        group.requests.mapNotNull { CurlParser.parse(raw = it.command) }
    }
    val methods = remember(key1 = parsedRequests) {
        parsedRequests.map { it.method.uppercase(Locale.US) }.distinct()
    }
    val host = remember(key1 = parsedRequests) {
        parsedRequests
            .mapNotNull { runCatching { URI(it.url).host }.getOrNull()?.takeIf(String::isNotBlank) }
            .distinct()
            .singleOrNull()
    }
    val isAllGet = methods.isNotEmpty() && methods.all { it == "GET" }
    val accentColor = if (isAllGet) palette.success else palette.primary
    val count = group.requests.size
    val methodsSummary = methods.joinToString(separator = " · ").ifBlank { null }
    val subtitleText = listOfNotNull(
        host,
        methodsSummary,
        stringResource(
            id = if (count == 1) {
                R.string.apptrace_curl_group_subtitle_single
            } else {
                R.string.apptrace_curl_group_subtitle_multi
            },
            count,
        ),
    ).joinToString(separator = " • ")
    val latestTimestamp = group.requests.maxOfOrNull { it.updatedAtMillis }?.takeIf { it > 0L }
    val statsLabel = latestTimestamp?.let { ts ->
        val (ageValue, ageUnit) = remember(key1 = ts) {
            formatCurlRelativeAge(
                timestampMillis = ts,
                nowMillis = System.currentTimeMillis(),
            )
        }
        val ageText = when (ageUnit) {
            CurlAgeUnit.SECONDS -> stringResource(id = R.string.apptrace_simple_time_ago_sec, ageValue)
            CurlAgeUnit.MINUTES -> stringResource(id = R.string.apptrace_simple_time_ago_min, ageValue)
            CurlAgeUnit.HOURS -> stringResource(id = R.string.apptrace_simple_time_ago_hour, ageValue)
            CurlAgeUnit.DAYS -> stringResource(id = R.string.apptrace_simple_time_ago_day, ageValue)
        }
        stringResource(id = R.string.apptrace_feed_group_latest, ageText)
    }

    CommonFeedStyleGroupCard(
        title = group.endpointLabel,
        subtitle = subtitleText,
        statsLabel = statsLabel,
        countLabel = stringResource(id = R.string.apptrace_curl_group_saved, count),
        accentColor = accentColor,
        headerBackground = palette.surfaceContainerLow,
        borderColor = palette.outlineVariant,
        isExpanded = expanded,
        onToggleExpanded = toggleExpanded,
        palette = palette,
        modifier = modifier,
    ) {
        group.requests.forEachIndexed { index, item ->
            CurlHistoryItem(
                item = item,
                palette = palette,
                isSelected = item.id in selectedIds,
                isExpanded = isItemExpanded(item.id),
                showBottomDivider = index < group.requests.lastIndex,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                onLoad = onLoad,
                onDelete = onDelete,
                onCopy = onCopy,
            )
        }
    }
}

@Preview(name = "CurlEndpointGroupCard — Expanded Light", showBackground = true, widthDp = 390)
@Composable
private fun CurlEndpointGroupCardPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlEndpointGroupCard(
            group = CurlEndpointGroup(
                key = "/users",
                endpointLabel = "/users",
                requests = listOf(
                    StoredCurlRequest(1, "curl https://api.example.com/users", "saved", System.currentTimeMillis() - 60_000L),
                    StoredCurlRequest(2, "curl -X POST 'https://api.example.com/users?page=2'", "executed", System.currentTimeMillis() - 120_000L),
                ),
            ),
            palette = LocalAppTracePalette.current,
            selectedIds = emptySet(),
            isExpanded = true,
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
                key = "/orders",
                endpointLabel = "/orders",
                requests = listOf(
                    StoredCurlRequest(1, "curl -X POST https://api.example.com/orders", "saved", System.currentTimeMillis() - 300_000L),
                    StoredCurlRequest(2, "curl -X POST https://api.example.com/orders -d '{}'", "executed", System.currentTimeMillis() - 600_000L),
                ),
            ),
            palette = LocalAppTracePalette.current,
            selectedIds = emptySet(),
            isExpanded = false,
            onItemClick = {},
            onItemLongClick = {},
        )
    }
}
