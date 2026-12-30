package com.apptrace.feature.tools.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.AppFileBrowser
import com.apptrace.feature.tools.devtools.AppFileEntry
import java.io.File

/**
 * Device Tools section for browsing, previewing, and deleting host app internal files.
 */
@Composable
internal fun FileBrowserSection(palette: AppTracePalette, refreshKey: Int = 0) {
    val context = LocalContext.current
    var rootIsCache by remember { mutableStateOf(value = true) }
    var refreshTick by remember { mutableIntStateOf(value = 0) }
    val rootDir = remember(key1 = context, key2 = rootIsCache) {
        if (rootIsCache) context.cacheDir else context.filesDir
    }
    var currentDir by remember(key1 = rootDir) { mutableStateOf(value = rootDir) }
    var previewTitle by remember { mutableStateOf<String?>(value = null) }
    var previewBody by remember { mutableStateOf<String?>(value = null) }
    var pendingDelete by remember { mutableStateOf<AppFileEntry?>(value = null) }
    val entries = remember(key1 = currentDir, key2 = refreshTick, key3 = refreshKey) {
        currentDir?.let(AppFileBrowser::listEntries).orEmpty()
    }

    ToolsSectionCard(
        title = stringResource(id = R.string.apptrace_tools_files_section),
        palette = palette,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { rootIsCache = true; previewTitle = null }) {
                Text(
                    text = AppTraceConstants.LABEL_CACHE_DIR,
                    fontSize = 12.sp,
                    fontWeight = if (rootIsCache) FontWeight.Bold else FontWeight.Normal,
                    color = if (rootIsCache) palette.primary else palette.onSurfaceVariant,
                )
            }
            TextButton(onClick = { rootIsCache = false; previewTitle = null }) {
                Text(
                    text = AppTraceConstants.LABEL_FILES_DIR,
                    fontSize = 12.sp,
                    fontWeight = if (!rootIsCache) FontWeight.Bold else FontWeight.Normal,
                    color = if (!rootIsCache) palette.primary else palette.onSurfaceVariant,
                )
            }
            if ((currentDir != null) && (rootDir != null) && (currentDir?.absolutePath != rootDir.absolutePath)) {
                TextButton(
                    onClick = {
                        currentDir?.parentFile?.let { currentDir = it }
                        previewTitle = null
                    },
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_tools_files_up),
                        fontSize = 12.sp,
                        color = palette.primary,
                    )
                }
            }
        }
        if (entries.isEmpty()) {
            Text(
                text = stringResource(id = R.string.apptrace_tools_files_empty),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        } else {
            entries.take(25).forEach { entry ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val target = File(entry.absolutePath)
                            if (entry.isDirectory) {
                                currentDir = target
                                previewTitle = null
                            } else {
                                previewTitle = entry.name
                                previewBody = AppFileBrowser.readPreview(target)
                            }
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = (if (entry.isDirectory) "📁 " else "📄 ") + entry.name,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurface,
                        )
                        if (!entry.isDirectory) {
                            Text(
                                text = AppFileBrowser.formatSize(entry.sizeBytes),
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(
                        onClick = { pendingDelete = entry },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_action_delete),
                            fontSize = 11.sp,
                            color = palette.error,
                        )
                    }
                }
            }
        }
        if ((previewTitle != null) && (previewBody != null)) {
            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f))
            Text(
                text = stringResource(id = R.string.apptrace_tools_files_preview, previewTitle.orEmpty()),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
            )
            SelectionContainer {
                Text(
                    text = previewBody.orEmpty(),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurface,
                )
            }
        }
    }

    pendingDelete?.let { entry ->
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_tools_files_delete_title, entry.name),
            message = stringResource(
                id = if (entry.isDirectory) {
                    R.string.apptrace_tools_files_delete_dir_message
                } else {
                    R.string.apptrace_tools_files_delete_file_message
                },
            ),
            palette = palette,
            onConfirm = {
                pendingDelete = null
                if (AppFileBrowser.deleteEntry(File(entry.absolutePath))) {
                    AppTraceMessageBus.show(
                        text = context.getString(R.string.apptrace_tools_files_deleted, entry.name),
                    )
                    refreshTick++
                    if (previewTitle == entry.name) {
                        previewTitle = null
                        previewBody = null
                    }
                }
            },
            onDismissRequest = { pendingDelete = null },
        )
    }
}

@Preview(name = "FileBrowserSection — Light", showBackground = true)
@Composable
private fun FileBrowserSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FileBrowserSection(palette = LocalAppTracePalette.current)
    }
}
