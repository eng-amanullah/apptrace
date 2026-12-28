package com.apptrace.feature.curl.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.CurlEndpointGroup
import com.apptrace.feature.curl.data.StoredCurlRequest

@Composable
internal fun CurlEndpointGroupCard(
    group: CurlEndpointGroup,
    palette: AppTracePalette,
    selectedIds: Set<Long>,
    onItemClick: (StoredCurlRequest) -> Unit,
    onItemLongClick: (StoredCurlRequest) -> Unit,
) {
    var expanded by rememberSaveable(group.key) { mutableStateOf(false) }
    Surface(
        color = palette.surfaceContainerLow,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().animateContentSize().padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = group.endpointLabel, color = palette.onSurface, fontSize = 12.sp)
                    Text(
                        text = "${group.requests.size} saved cURL request(s)",
                        color = palette.onSurfaceVariant,
                        fontSize = 10.sp,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse endpoint" else "Expand endpoint",
                    tint = palette.onSurfaceVariant,
                )
            }
            if (expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    group.requests.forEach { item ->
                        CurlHistoryItem(
                            item = item,
                            palette = palette,
                            isSelected = item.id in selectedIds,
                            onClick = { onItemClick(item) },
                            onLongClick = { onItemLongClick(item) },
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
