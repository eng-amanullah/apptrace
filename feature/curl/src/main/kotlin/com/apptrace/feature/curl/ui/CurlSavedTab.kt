package com.apptrace.feature.curl.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonSelectionBar
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.CurlEndpointGroup
import com.apptrace.feature.curl.data.StoredCurlRequest
import com.apptrace.feature.curl.data.groupCurlRequestsByEndpoint

@Composable
internal fun CurlSavedTab(
    history: List<StoredCurlRequest>,
    groupByEndpoint: Boolean,
    palette: AppTracePalette,
    onOpen: (StoredCurlRequest) -> Unit,
    onDeleteSelected: (Set<Long>) -> Unit,
    onLoad: ((StoredCurlRequest) -> Unit)? = null,
    onCopy: ((String) -> Unit)? = null,
) {
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val allIds = remember(history) { history.map(StoredCurlRequest::id).toSet() }
    val allSelected = allIds.isNotEmpty() && selectedIds.containsAll(allIds)

    LaunchedEffect(allIds) {
        selectedIds = selectedIds.intersect(allIds)
    }
    BackHandler(enabled = selectedIds.isNotEmpty()) {
        selectedIds = emptySet()
    }

    if (history.isEmpty()) {
        CommonEmptyState(
            icon = Icons.Rounded.Code,
            title = "No saved cURL requests",
            subtitle = "Send a cURL request to keep it here for later.",
            palette = palette,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            if (selectedIds.isNotEmpty()) {
                CommonSelectionBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    palette = palette,
                    onToggleSelectAll = {
                        selectedIds = if (allSelected) emptySet() else allIds
                    },
                    onDeleteClick = { showDeleteConfirm = true },
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
            ) {
                val onItemClick: (StoredCurlRequest) -> Unit = { item ->
                    if (selectedIds.isNotEmpty()) {
                        selectedIds = selectedIds.toggle(item.id)
                    }
                }
                val onItemLongClick: (StoredCurlRequest) -> Unit = { item ->
                    selectedIds = selectedIds.toggle(item.id)
                }

                if (groupByEndpoint) {
                    items(
                        items = groupCurlRequestsByEndpoint(history),
                        key = CurlEndpointGroup::key,
                    ) { group ->
                        CurlEndpointGroupCard(
                            group = group,
                            palette = palette,
                            selectedIds = selectedIds,
                            onItemClick = onItemClick,
                            onItemLongClick = onItemLongClick,
                        )
                    }
                } else {
                    items(items = history, key = StoredCurlRequest::id) { item ->
                        CurlHistoryItem(
                            item = item,
                            palette = palette,
                            isSelected = item.id in selectedIds,
                            onClick = { onItemClick(item) },
                            onLongClick = { onItemLongClick(item) },
                            onLoad = onLoad,
                            onDelete = { target -> onDeleteSelected(setOf(target.id)) },
                            onCopy = onCopy,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        val selectedCount = selectedIds.size
        DeleteConfirmBottomSheet(
            title = "Delete $selectedCount saved cURL ${if (selectedCount == 1) "request" else "requests"}?",
            message = "The selected saved commands will be permanently removed.",
            palette = palette,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteSelected(selectedIds)
                selectedIds = emptySet()
            },
            onDismissRequest = { showDeleteConfirm = false },
        )
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> =
    if (id in this) this - id else this + id

@Preview(name = "CurlSavedTab — Empty Light", showBackground = true, widthDp = 390, heightDp = 620)
@Composable
private fun CurlSavedTabEmptyPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlSavedTab(
            history = emptyList(),
            groupByEndpoint = false,
            palette = LocalAppTracePalette.current,
            onOpen = {},
            onDeleteSelected = {},
        )
    }
}

@Preview(name = "CurlSavedTab — Light", showBackground = true, widthDp = 390, heightDp = 620)
@Composable
private fun CurlSavedTabPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlSavedTab(
            history = listOf(
                StoredCurlRequest(1, "curl https://api.example.com/users", "saved", 2),
                StoredCurlRequest(2, "curl -X POST https://api.example.com/users", "executed", 1),
            ),
            groupByEndpoint = true,
            palette = LocalAppTracePalette.current,
            onOpen = {},
            onDeleteSelected = {},
        )
    }
}
