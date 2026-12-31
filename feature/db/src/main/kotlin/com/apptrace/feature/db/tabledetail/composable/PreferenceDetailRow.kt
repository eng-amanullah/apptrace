package com.apptrace.feature.db.tabledetail.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.components.CommonCompactJsonTableList
import com.apptrace.core.ui.components.CommonCompactJsonTextList
import com.apptrace.core.ui.components.CommonCompactJsonTreeList
import com.apptrace.core.ui.components.CommonJsonCardOverlayActions
import com.apptrace.core.ui.components.CommonJsonViewerHeader
import com.apptrace.core.ui.components.CommonJsonViewerMode
import com.apptrace.core.ui.components.CompactJsonTreeParser
import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Expandable preference entry row matching the Preferences Expanded View:
 * displays JSON values with Tree, Text, and Table views and floating overlay Expand/Copy actions,
 * and plain values with an editable text field.
 */
@Composable
internal fun PreferenceDetailRow(
    prefKey: String,
    prefValue: String,
    valueType: String,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onCopy: () -> Unit,
    onOpenDetails: () -> Unit,
    onSave: (newValue: String) -> Unit = {},
    onDelete: () -> Unit = {},
    onToggleBoolean: (newValue: Boolean) -> Unit = {},
) {
    if (expanded) {
        val isSmallValue = prefValue.length <= AppTraceConstants.ASYNC_JSON_SYNC_THRESHOLD_CHARS

        @Suppress("ProduceStateDoesNotAssignValue")
        val compactState by produceState(
            initialValue = CompactJsonTreeState(isLoading = prefValue.isNotBlank()),
            key1 = prefValue,
        ) {
            value = if (isSmallValue) {
                CompactJsonTreeParser.parseStreaming(
                    raw = prefValue,
                    yieldMillis = 0L,
                )
            } else {
                withContext(context = Dispatchers.Default) {
                    CompactJsonTreeParser.parseStreaming(
                        raw = prefValue,
                        yieldMillis = AppTraceConstants.COMPACT_JSON_CHUNK_YIELD_MS,
                    ) { partial ->
                        value = partial
                    }
                }
            }
        }
        val compactIndex = compactState.index
        val isJson = compactIndex != null
        var selectedMode by rememberSaveable(prefKey, prefValue.length) {
            mutableStateOf(value = CommonJsonViewerMode.TREE)
        }
        var defaultCollapsed by rememberSaveable(prefKey, prefValue.length) {
            mutableStateOf(value = false)
        }
        val collapsedOverrides = remember(prefKey, prefValue.length) {
            mutableStateMapOf<Int, Boolean>()
        }
        val overridesSnapshot by remember(compactIndex, collapsedOverrides) {
            derivedStateOf { collapsedOverrides.toMap() }
        }
        val areAllExpanded = remember(compactIndex, defaultCollapsed, overridesSnapshot) {
            compactIndex?.areAllContainersExpanded(
                defaultCollapsed = defaultCollapsed,
                overrides = overridesSnapshot,
            ) ?: false
        }

        var draftValue by remember(prefKey, prefValue) { mutableStateOf(value = prefValue) }
        var isEditing by remember(prefKey) { mutableStateOf(value = false) }
        val showJsonCard = compactIndex != null && !isEditing
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        LaunchedEffect(key1 = isEditing) {
            if (isEditing) {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        val containerColor = if (palette.isDark) {
            palette.surfaceContainerLow
        } else {
            palette.surfaceContainerLow.copy(alpha = 0.6f)
        }

        val rootSummary = if (compactIndex != null && compactIndex.nodeCount > 0) {
            val isRootObj = compactIndex.isObject(index = 0)
            val rootCount = compactIndex.childCount(index = 0)
            val isRootObjArray = !isRootObj && compactIndex.isObjectArray(index = 0)
            when {
                isRootObj && rootCount == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
                isRootObj -> stringResource(id = R.string.apptrace_db_keys_count, rootCount)
                isRootObjArray && rootCount == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
                isRootObjArray -> stringResource(id = R.string.apptrace_json_objects_count, rootCount)
                rootCount == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
                else -> stringResource(id = R.string.apptrace_db_items_count, rootCount)
            }
        } else {
            null
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(color = containerColor),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(weight = 1f)) {
                    Text(
                        text = prefKey,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isJson) {
                            stringResource(id = R.string.apptrace_db_pref_json_meta, valueType, prefValue.length)
                        } else {
                            stringResource(id = R.string.apptrace_db_pref_meta, valueType, prefValue.length)
                        },
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            if (compactIndex != null && !isEditing) {
                CommonJsonViewerHeader(
                    selectedMode = selectedMode,
                    palette = palette,
                    onModeSelect = { mode -> selectedMode = mode },
                    title = rootSummary ?: valueType,
                    middleLabel = stringResource(id = R.string.apptrace_json_mode_text),
                    isJsonParsable = true,
                    hasRawText = prefValue.isNotBlank(),
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    val cardModifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                    when (selectedMode) {
                        CommonJsonViewerMode.TREE -> {
                            CommonCompactJsonTreeList(
                                index = compactIndex,
                                defaultCollapsed = defaultCollapsed,
                                collapsedOverrides = collapsedOverrides,
                                searchQuery = "",
                                palette = palette,
                                isStreaming = !compactState.isComplete,
                                useMaxHeightCap = false,
                                modifier = cardModifier,
                            )
                        }
                        CommonJsonViewerMode.RAW -> {
                            CommonCompactJsonTextList(
                                index = compactIndex,
                                defaultCollapsed = defaultCollapsed,
                                collapsedOverrides = collapsedOverrides,
                                searchQuery = "",
                                palette = palette,
                                isStreaming = !compactState.isComplete,
                                useMaxHeightCap = false,
                                modifier = cardModifier,
                            )
                        }
                        CommonJsonViewerMode.TABLE -> {
                            CommonCompactJsonTableList(
                                index = compactIndex,
                                defaultCollapsed = defaultCollapsed,
                                collapsedOverrides = collapsedOverrides,
                                palette = palette,
                                onCopy = { onCopy() },
                                modifier = cardModifier,
                            )
                        }
                    }

                    CommonJsonCardOverlayActions(
                        showExpandCollapse = true,
                        areAllExpanded = areAllExpanded,
                        enabled = true,
                        palette = palette,
                        onToggleExpandCollapse = {
                            defaultCollapsed = areAllExpanded
                            collapsedOverrides.clear()
                        },
                        onCopyAll = onCopy,
                        modifier = Modifier
                            .align(alignment = Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp),
                    )
                }
            } else {
                CommonTextField(
                    value = draftValue,
                    onValueChange = { updated -> draftValue = updated },
                    placeholder = stringResource(id = R.string.apptrace_db_empty_value),
                    singleLine = false,
                    minLines = 4,
                    maxLines = 8,
                    readOnly = !isEditing,
                    containerColor = if (palette.isDark) palette.surfaceContainer else palette.surface,
                    borderColor = palette.outlineVariant,
                    focusedBorderColor = palette.primary,
                    palette = palette,
                    textFieldModifier = Modifier.focusRequester(focusRequester),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }

            // Action Bar: LEFT: Edit/Save | CENTER: Copy & Details | RIGHT: Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // LEFT: EDIT / SAVE
                TextButton(
                    onClick = {
                        if (isEditing) {
                            onSave(draftValue)
                            keyboardController?.hide()
                        }
                        isEditing = !isEditing
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = if (isEditing) Icons.Rounded.Save else Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(size = 14.dp),
                        )
                        Text(
                            text = stringResource(
                                id = if (isEditing) R.string.apptrace_storage_pref_save else R.string.apptrace_action_edit,
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                        )
                    }
                }

                // CENTER: COPY (& DETAILS)
                if (!showJsonCard) {
                    TextButton(
                        onClick = onCopy,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(size = 16.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_action_copy),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                    }
                }

                if (!isJson || prefValue.length > 200) {
                    TextButton(
                        onClick = onOpenDetails,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(size = 16.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_db_details),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                    }
                }

                // RIGHT: DELETE
                TextButton(
                    modifier = Modifier.padding(end = 8.dp),
                    onClick = onDelete,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = palette.error,
                            modifier = Modifier.size(size = 16.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.apptrace_action_delete),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.error,
                        )
                    }
                }
            }
        }
    } else {
        val isBoolean = valueType == "Boolean"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(weight = 1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = prefKey,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = valueType,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            if (isBoolean) {
                PreferenceSwitch(
                    checked = prefValue.equalsIgnoreCase("true"),
                    palette = palette,
                    onCheckedChange = onToggleBoolean,
                )
            } else {
                Text(
                    text = if (valueType == "String") "\"$prefValue\"" else prefValue,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (valueType == "String") palette.primary else palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = if (valueType != "String") {
                        LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    } else {
                        LocalTextStyle.current
                    },
                    modifier = Modifier.widthIn(max = 180.dp),
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Preview(name = "PreferenceDetailRow — Collapsed", showBackground = true, widthDp = 390)
@Composable
private fun PreferenceDetailRowCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PreferenceDetailRow(
            prefKey = "is_migrated",
            prefValue = "true",
            valueType = "Boolean",
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
            onOpenDetails = {},
        )
    }
}

@Preview(name = "PreferenceDetailRow — Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun PreferenceDetailRowExpandedDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PreferenceDetailRow(
            prefKey = "cached_auth_jwt",
            prefValue = "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJCRDIwMDA4Mzc2In0.k9vX2mP8qL4wN7rT1yZ6",
            valueType = "String",
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
            onOpenDetails = {},
        )
    }
}
