package com.apptrace.feature.mockstudio.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.mockstudio.contract.MockStudioEvent
import com.apptrace.feature.mockstudio.contract.MockStudioState
import com.apptrace.feature.mockstudio.contract.MockStudioTab
import com.apptrace.feature.mockstudio.model.MockSiteProject
import com.apptrace.feature.mockstudio.model.MockSiteSourceType

/**
 * Mock Website Studio home tab listing saved local mock website projects.
 */
@Composable
fun MockStudioProjectsTab(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "ms_projects_cta") {
            CommonButton(
                text = stringResource(id = R.string.apptrace_mock_studio_create),
                icon = Icons.Rounded.Add,
                palette = palette,
                onClick = { onEvent(MockStudioEvent.SelectTab(MockStudioTab.CREATE)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.projects.isEmpty()) {
            item(key = "ms_projects_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Web,
                    title = stringResource(id = R.string.apptrace_mock_studio_empty_title),
                    subtitle = stringResource(id = R.string.apptrace_mock_studio_empty_subtitle),
                    palette = palette,
                )
            }
        } else {
            itemsIndexed(
                items = state.projects,
                key = { index, project -> "${project.id}_$index" },
            ) { _, project ->
                CommonCard(
                    title = project.name,
                    palette = palette,
                    trailing = {
                        CommonBadge(
                            text = project.sourceType.name,
                            contentColor = palette.primary,
                            containerColor = palette.surfaceContainerLow,
                            borderColor = palette.primary.copy(alpha = 0.25f),
                            fontSize = 9.sp,
                        )
                    },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Text(
                            text = "Entry: ${project.entryFile} · Pages: ${project.pages.size} · Scenarios: ${project.scenarios.size}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonOutlinedButton(
                                text = stringResource(id = R.string.apptrace_mock_studio_launch_preview),
                                icon = Icons.Rounded.PlayArrow,
                                palette = palette,
                                onClick = {
                                    onEvent(MockStudioEvent.SelectProject(project.id))
                                    onEvent(MockStudioEvent.SelectTab(MockStudioTab.PREVIEW))
                                },
                                modifier = Modifier.weight(weight = 1f),
                            )
                            IconButton(onClick = { onEvent(MockStudioEvent.DuplicateProject(project.id)) }) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(id = R.string.apptrace_mock_studio_duplicate),
                                    tint = palette.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onEvent(MockStudioEvent.DeleteProject(project.id)) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(id = R.string.apptrace_mock_studio_delete),
                                    tint = palette.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "MockStudioProjectsTab — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun MockStudioProjectsTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockStudioProjectsTab(
            state = MockStudioState(
                projects = listOf(MockSiteProject("s1", "Demo Login Flow", MockSiteSourceType.VISUAL_BUILDER)),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "MockStudioProjectsTab — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun MockStudioProjectsTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockStudioProjectsTab(
            state = MockStudioState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
