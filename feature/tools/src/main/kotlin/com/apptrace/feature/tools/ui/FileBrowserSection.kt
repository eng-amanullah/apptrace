package com.apptrace.feature.tools.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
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
 * Displays Material icons and enabled/disabled tinting based on whether folders or files
 * contain content, plus a trailing inside chevron on directories.
 */
@Composable
internal fun FileBrowserSection(
    palette: AppTracePalette,
    refreshKey: Int = 0,
) {
    val context = LocalContext.current
    var rootIsCache by remember { mutableStateOf(value = true) }
    var refreshTick by remember { mutableIntStateOf(value = 0) }
    val rootDir = remember(key1 = context, key2 = rootIsCache) {
        if (rootIsCache) context.cacheDir else context.filesDir
    }
    val cacheHasEntries = remember(key1 = context, key2 = refreshTick, key3 = refreshKey) {
        AppFileBrowser.hasEntries(dir = context.cacheDir)
    }
    val filesHasEntries = remember(key1 = context, key2 = refreshTick, key3 = refreshKey) {
        AppFileBrowser.hasEntries(dir = context.filesDir)
    }
    var currentDir by remember(key1 = rootDir) { mutableStateOf(value = rootDir) }
    var previewTitle by remember { mutableStateOf<String?>(value = null) }
    var previewBody by remember { mutableStateOf<String?>(value = null) }
    var pendingDelete by remember { mutableStateOf<AppFileEntry?>(value = null) }
    val entries = remember(key1 = currentDir, key2 = refreshTick, key3 = refreshKey) {
        currentDir?.let(AppFileBrowser::listEntries).orEmpty()
    }
    val disabledIconColor = palette.onSurfaceVariant.copy(alpha = 0.38f)

    ToolsSectionCard(
        title = stringResource(id = R.string.apptrace_tools_files_section),
        palette = palette,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    rootIsCache = true
                    previewTitle = null
                    previewBody = null
                },
            ) {
                Icon(
                    imageVector = if (cacheHasEntries) Icons.Rounded.FolderOpen else Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = when {
                        !cacheHasEntries -> disabledIconColor
                        rootIsCache -> palette.primary
                        else -> palette.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(size = 16.dp),
                )
                Text(
                    text = AppTraceConstants.LABEL_CACHE_DIR,
                    fontSize = 12.sp,
                    fontWeight = if (rootIsCache) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        rootIsCache && cacheHasEntries -> palette.primary
                        !cacheHasEntries -> disabledIconColor
                        else -> palette.onSurfaceVariant
                    },
                )
            }
            TextButton(
                onClick = {
                    rootIsCache = false
                    previewTitle = null
                    previewBody = null
                },
            ) {
                Icon(
                    imageVector = if (filesHasEntries) Icons.Rounded.FolderOpen else Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = when {
                        !filesHasEntries -> disabledIconColor
                        !rootIsCache -> palette.primary
                        else -> palette.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(size = 16.dp),
                )
                Text(
                    text = AppTraceConstants.LABEL_FILES_DIR,
                    fontSize = 12.sp,
                    fontWeight = if (!rootIsCache) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        !rootIsCache && filesHasEntries -> palette.primary
                        !filesHasEntries -> disabledIconColor
                        else -> palette.onSurfaceVariant
                    },
                )
            }
            if ((currentDir != null) && (rootDir != null) && (currentDir?.absolutePath != rootDir.absolutePath)) {
                TextButton(
                    onClick = {
                        currentDir?.parentFile?.let { currentDir = it }
                        previewTitle = null
                        previewBody = null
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
            val visibleEntries = entries.take(n = 25)
            visibleEntries.forEachIndexed { index, entry ->
                val hasContent = if (entry.isDirectory) entry.hasChildren else entry.sizeBytes > 0L
                val itemIconTint = if (hasContent) palette.primary else disabledIconColor
                val titleColor = if (hasContent) palette.onSurface else palette.onSurfaceVariant
                val subtitleText = if (entry.isDirectory) {
                    when {
                        entry.childCount == 0 -> stringResource(id = R.string.apptrace_tools_files_folder_empty)
                        entry.childCount == 1 -> stringResource(id = R.string.apptrace_tools_files_item_count_one)
                        else -> stringResource(
                            id = R.string.apptrace_tools_files_item_count_many,
                            entry.childCount,
                        )
                    }
                } else {
                    AppFileBrowser.formatSize(bytes = entry.sizeBytes)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !entry.isDirectory || entry.hasChildren) {
                            val target = File(entry.absolutePath)
                            if (entry.isDirectory) {
                                currentDir = target
                                previewTitle = null
                                previewBody = null
                            } else {
                                previewTitle = entry.name
                                previewBody = AppFileBrowser.readPreview(file = target)
                            }
                        }
                        .padding(vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = when {
                            entry.isDirectory && entry.hasChildren -> Icons.Rounded.FolderOpen
                            entry.isDirectory -> Icons.Rounded.Folder
                            else -> Icons.Rounded.Description
                        },
                        contentDescription = null,
                        tint = itemIconTint,
                        modifier = Modifier.size(size = 20.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Text(
                            text = entry.name,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (hasContent) FontWeight.Medium else FontWeight.Normal,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitleText,
                            fontSize = 11.sp,
                            color = if (hasContent) palette.onSurfaceVariant else disabledIconColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (entry.isDirectory) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = if (entry.hasChildren) palette.primary else disabledIconColor,
                            modifier = Modifier.size(size = 18.dp),
                        )
                    }
                    IconButton(
                        onClick = { pendingDelete = entry },
                        modifier = Modifier.size(size = 32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(id = R.string.apptrace_action_delete),
                            tint = palette.error,
                            modifier = Modifier.size(size = 18.dp),
                        )
                    }
                }
                if (index < visibleEntries.lastIndex) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.4f),
                    )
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
                if (AppFileBrowser.deleteEntry(file = File(entry.absolutePath))) {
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

@Preview(name = "FileBrowserSection — Light", showBackground = true, widthDp = 390)
@Composable
private fun FileBrowserSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FileBrowserSection(palette = LocalAppTracePalette.current)
    }
}

@Preview(name = "FileBrowserSection — Dark", showBackground = true, widthDp = 390)
@Composable
private fun FileBrowserSectionDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        FileBrowserSection(palette = LocalAppTracePalette.current)
    }
}
