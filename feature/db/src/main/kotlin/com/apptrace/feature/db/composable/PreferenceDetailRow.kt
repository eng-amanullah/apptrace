package com.apptrace.feature.db.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Expandable preference entry row matching the Preferences Expanded View:
 * action bar ordered identically to Local DB (LEFT: Edit/Save, CENTER: Copy & Details, RIGHT: Delete).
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
        val jsonState = rememberAsyncJsonState(raw = prefValue)
        val isJson = jsonState.parsed != null
        var draftValue by remember(prefKey, prefValue) { mutableStateOf(value = prefValue) }
        var isEditing by remember(prefKey) { mutableStateOf(value = false) }
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        val containerColor = if (palette.isDark) {
            palette.surfaceContainerLow
        } else {
            palette.surfaceContainerLow.copy(alpha = 0.6f)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(color = containerColor)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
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
                modifier = Modifier.fillMaxWidth(),
            )

            // Action Bar: LEFT: Edit/Save | CENTER: Copy & Details | RIGHT: Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                // LEFT: EDIT / SAVE
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = if (isEditing) palette.primary else palette.surfaceContainerHigh,
                    border = if (isEditing) null else BorderStroke(width = 1.dp, color = palette.outlineVariant),
                    modifier = Modifier.clickable {
                        if (!isEditing) {
                            isEditing = true
                            runCatching { focusRequester.requestFocus() }
                            keyboardController?.show()
                        } else {
                            onSave(draftValue)
                            isEditing = false
                            keyboardController?.hide()
                        }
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
                            tint = if (isEditing) palette.onPrimary else palette.primary,
                            modifier = Modifier.size(size = 14.dp),
                        )
                        Text(
                            text = stringResource(
                                id = if (isEditing) R.string.apptrace_storage_pref_save else R.string.apptrace_action_edit,
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isEditing) palette.onPrimary else palette.primary,
                        )
                    }
                }

                // CENTER: COPY (& DETAILS)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.clickable { onCopy() },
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
                    if (isJson || prefValue.length > 200) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.clickable { onOpenDetails() },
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.clickable { onDelete() },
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
