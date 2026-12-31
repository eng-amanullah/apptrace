package com.apptrace.feature.mockstudio.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.mockstudio.contract.MockStudioEvent
import com.apptrace.feature.mockstudio.contract.MockStudioState

/**
 * Create Website tab offering all 3 creation methods:
 * Visual Builder, Safe ZIP Bundle Import, and Public URL Snapshot Import.
 */
@Composable
fun MockStudioCreateTab(
    state: MockStudioState,
    palette: AppTracePalette,
    onEvent: (MockStudioEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(state = rememberScrollState())
            .padding(all = 12.dp),
    ) {
        CommonTextField(
            value = state.siteNameInput,
            onValueChange = { onEvent(MockStudioEvent.UpdateSiteName(it)) },
            label = stringResource(id = R.string.apptrace_mock_studio_project_name),
            placeholder = stringResource(id = R.string.apptrace_mock_studio_project_name_hint),
            palette = palette,
        )

        CommonCard(title = stringResource(id = R.string.apptrace_mock_studio_method_builder), palette = palette) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.padding(all = 12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_mock_studio_method_builder_desc),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                CommonButton(
                    text = stringResource(id = R.string.apptrace_mock_studio_create_blank),
                    icon = Icons.Rounded.Add,
                    palette = palette,
                    onClick = { onEvent(MockStudioEvent.CreateVisualProject) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        CommonCard(title = stringResource(id = R.string.apptrace_mock_studio_method_zip), palette = palette) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.padding(all = 12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_mock_studio_method_zip_desc),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                CommonTextField(
                    value = state.importZipPathInput,
                    onValueChange = { onEvent(MockStudioEvent.UpdateImportZipPath(it)) },
                    placeholder = stringResource(id = R.string.apptrace_mock_studio_zip_path_hint),
                    palette = palette,
                )
                CommonOutlinedButton(
                    text = stringResource(
                        id = if (state.isImporting) R.string.apptrace_mock_studio_importing else R.string.apptrace_mock_studio_zip_pick,
                    ),
                    icon = Icons.Rounded.FolderZip,
                    enabled = !state.isImporting,
                    palette = palette,
                    onClick = { onEvent(MockStudioEvent.ImportFromZipPath) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        CommonCard(title = stringResource(id = R.string.apptrace_mock_studio_method_url), palette = palette) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.padding(all = 12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_mock_studio_method_url_desc),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                CommonTextField(
                    value = state.importUrlInput,
                    onValueChange = { onEvent(MockStudioEvent.UpdateImportUrl(it)) },
                    placeholder = stringResource(id = R.string.apptrace_mock_studio_url_hint),
                    palette = palette,
                )
                CommonOutlinedButton(
                    text = stringResource(
                        id = if (state.isImporting) R.string.apptrace_mock_studio_importing else R.string.apptrace_mock_studio_import_action,
                    ),
                    icon = Icons.Rounded.CloudDownload,
                    enabled = !state.isImporting,
                    palette = palette,
                    onClick = { onEvent(MockStudioEvent.ImportFromUrl) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        state.lastImportReport?.let { report ->
            CommonCard(title = stringResource(id = R.string.apptrace_mock_studio_import_report), palette = palette) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = "Status: ${if (report.succeeded) "OK" else "FAILED"} · Files: ${report.importedFiles.size} · Skipped: ${report.skippedFiles.size}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (report.succeeded) palette.success else palette.error,
                    )
                    report.errorMessage?.let { err ->
                        Text(text = err, fontSize = 11.sp, color = palette.error)
                    }
                    report.spaHints.forEach { hint ->
                        Text(text = "SPA: $hint", fontSize = 11.sp, color = palette.warning)
                    }
                    report.missingReferences.take(5).forEach { miss ->
                        Text(text = "Missing: $miss", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = palette.onSurfaceVariant)
                    }
                    report.limitations.forEach { lim ->
                        Text(text = "• $lim", fontSize = 11.sp, color = palette.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Preview(name = "MockStudioCreateTab — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun MockStudioCreateTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockStudioCreateTab(
            state = MockStudioState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "MockStudioCreateTab — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun MockStudioCreateTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockStudioCreateTab(
            state = MockStudioState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
