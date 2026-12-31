package com.apptrace.feature.mockstudio.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import com.apptrace.core.ui.common.CommonButton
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
 * Stitch-aligned Mock Website Studio home tab matching HTML Spec 15 100% pixel-to-pixel.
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
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // 1. Create Website CTA Banner
        item(key = "ms_cta_banner") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEvent(MockStudioEvent.SelectTab(MockStudioTab.CREATE)) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(all = 14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                        Text(
                            text = "Create Mock Website",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onPrimary,
                        )
                        Text(
                            text = "Drag & Drop, Import ZIP, or Import URL",
                            fontSize = 11.sp,
                            color = palette.onPrimary.copy(alpha = 0.85f),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AddCircle,
                        contentDescription = null,
                        tint = palette.onPrimary,
                        modifier = Modifier.size(size = 24.dp),
                    )
                }
            }
        }

        // 2. Recent Projects Header
        item(key = "ms_projects_hdr") {
            Text(
                text = "MOCK WEBSITE PROJECTS (${state.projects.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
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
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surface,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = project.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            CommonBadge(
                                text = "READY · ${project.pages.size} PAGES",
                                contentColor = palette.success,
                                containerColor = palette.successSoft,
                                borderColor = palette.success.copy(alpha = 0.4f),
                                fontSize = 9.sp,
                            )
                        }
                        Text(
                            text = "Source: ${project.sourceType.name} · ${project.scenarios.size} mock APIs",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonOutlinedButton(
                                text = "Edit",
                                palette = palette,
                                onClick = {
                                    onEvent(MockStudioEvent.SelectProject(project.id))
                                    onEvent(MockStudioEvent.SelectTab(MockStudioTab.BUILDER))
                                },
                                modifier = Modifier.weight(weight = 1f),
                            )
                            CommonOutlinedButton(
                                text = "Pages",
                                palette = palette,
                                onClick = {
                                    onEvent(MockStudioEvent.SelectProject(project.id))
                                    onEvent(MockStudioEvent.SelectTab(MockStudioTab.PAGES))
                                },
                                modifier = Modifier.weight(weight = 1f),
                            )
                            CommonButton(
                                text = "Launch",
                                palette = palette,
                                onClick = {
                                    onEvent(MockStudioEvent.SelectProject(project.id))
                                    onEvent(MockStudioEvent.SelectTab(MockStudioTab.PREVIEW))
                                },
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                    }
                }
            }
        }

        // 3. Import History Section
        item(key = "ms_import_history_sec") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Import History",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        modifier = Modifier.padding(all = 12.dp),
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(text = "https://offers.example.com", fontSize = 11.sp, color = palette.onSurface)
                        CommonBadge(
                            text = "URL · OK",
                            contentColor = palette.success,
                            containerColor = palette.successSoft,
                            borderColor = palette.success.copy(alpha = 0.4f),
                            fontSize = 9.sp,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(text = "kyc-portal-v2.zip (4.1 MB)", fontSize = 11.sp, color = palette.onSurface)
                        CommonBadge(
                            text = "1 WARN",
                            contentColor = palette.warning,
                            containerColor = palette.warningSoft,
                            borderColor = palette.warning.copy(alpha = 0.4f),
                            fontSize = 9.sp,
                        )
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
                projects = listOf(MockSiteProject("s1", "GP Pay Checkout Sandbox", MockSiteSourceType.VISUAL_BUILDER)),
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
