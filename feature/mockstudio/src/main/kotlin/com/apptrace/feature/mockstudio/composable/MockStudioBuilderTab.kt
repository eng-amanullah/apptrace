package com.apptrace.feature.mockstudio.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Web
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
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.mockstudio.contract.MockStudioEvent
import com.apptrace.feature.mockstudio.contract.MockStudioState
import com.apptrace.feature.mockstudio.model.MockSiteComponentType

/**
 * Mobile-friendly visual builder supporting all 13 component types, reorder,
 * duplicate, delete, and undo/redo history.
 */
@Composable
fun MockStudioBuilderTab(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val page = state.selectedPage
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = page?.title ?: stringResource(id = R.string.apptrace_mock_studio_builder),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Row {
                IconButton(enabled = state.canUndo, onClick = { onEvent(MockStudioEvent.UndoBuilder) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(id = R.string.apptrace_mock_studio_undo),
                        tint = if (state.canUndo) palette.primary else palette.disabledContentColor,
                    )
                }
                IconButton(enabled = state.canRedo, onClick = { onEvent(MockStudioEvent.RedoBuilder) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(id = R.string.apptrace_mock_studio_redo),
                        tint = if (state.canRedo) palette.primary else palette.disabledContentColor,
                    )
                }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(
                items = MockSiteComponentType.entries,
                key = { index, item -> "${item.name}_$index" },
            ) { _, compType ->
                CommonOutlinedButton(
                    text = "+ ${compType.displayLabel}",
                    enabled = page != null,
                    palette = palette,
                    onClick = { onEvent(MockStudioEvent.AddComponent(compType)) },
                )
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (page == null) {
                item(key = "ms_builder_empty") {
                    CommonEmptyState(
                        icon = Icons.Rounded.Web,
                        title = stringResource(id = R.string.apptrace_mock_studio_empty_title),
                        subtitle = stringResource(id = R.string.apptrace_mock_studio_no_pages),
                        palette = palette,
                    )
                }
            } else {
                itemsIndexed(
                    items = page.components,
                    key = { index, comp -> "${comp.id}_$index" },
                ) { _, comp ->
                    CommonCard(palette = palette) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.padding(all = 10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                CommonBadge(
                                    text = comp.type.displayLabel,
                                    contentColor = palette.primary,
                                    containerColor = palette.surfaceContainerLow,
                                    borderColor = palette.primary.copy(alpha = 0.25f),
                                    fontSize = 9.sp,
                                )
                                Row {
                                    IconButton(onClick = { onEvent(MockStudioEvent.MoveComponent(comp.id, -1)) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = palette.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onEvent(MockStudioEvent.MoveComponent(comp.id, 1)) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = palette.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onEvent(MockStudioEvent.DuplicateComponent(comp.id)) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onEvent(MockStudioEvent.RemoveComponent(comp.id)) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = palette.error)
                                    }
                                }
                            }
                            Text(text = comp.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                            if (comp.body.isNotBlank()) {
                                Text(text = comp.body, fontSize = 11.sp, color = palette.onSurfaceVariant)
                            }
                            if (comp.apiEndpoint.isNotBlank()) {
                                Text(
                                    text = "${comp.apiMethod} ${comp.apiEndpoint}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.info,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "MockStudioBuilderTab — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun MockStudioBuilderTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockStudioBuilderTab(
            state = MockStudioState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "MockStudioBuilderTab — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun MockStudioBuilderTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockStudioBuilderTab(
            state = MockStudioState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
