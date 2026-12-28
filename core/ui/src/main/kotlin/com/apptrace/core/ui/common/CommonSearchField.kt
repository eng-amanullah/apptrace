package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable search text field with leading search icon, trailing clear button,
 * and optional [autoFocus] to immediately focus and open the soft keyboard.
 */
@Composable
fun CommonSearchField(
    value: String,
    onValueChange: (value: String) -> Unit,
    placeholder: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val fieldBackground = if (palette.isDark) palette.surface else palette.primary
    val fieldForeground = if (palette.isDark) palette.onSurface else palette.onPrimary
    val fieldHint = if (palette.isDark) palette.onSurfaceVariant else palette.onPrimary.copy(alpha = 0.8f)

    if (autoFocus) {
        LaunchedEffect(key1 = Unit) {
            kotlinx.coroutines.yield()
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = {
            Text(
                placeholder,
                fontSize = 13.sp,
                color = fieldHint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = fieldHint
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.apptrace_action_clear_search),
                        tint = fieldHint
                    )
                }
            }
        },
        shape = RoundedCornerShape(size = 12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldBackground,
            unfocusedContainerColor = fieldBackground,
            focusedBorderColor = fieldForeground,
            unfocusedBorderColor = fieldForeground.copy(alpha = 0.65f),
            focusedTextColor = fieldForeground,
            unfocusedTextColor = fieldForeground,
        ),
        modifier = if (autoFocus) {
            modifier.focusRequester(focusRequester = focusRequester)
        } else {
            modifier
        },
    )
}

@Preview(name = "CommonSearchField — Light", showBackground = true, widthDp = 360)
@Composable
private fun CommonSearchFieldLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonSearchField(
            value = "users",
            onValueChange = {},
            placeholder = "Search requests…",
            palette = LocalAppTracePalette.current,
            modifier = Modifier
                .background(color = if (LocalAppTracePalette.current.isDark) {
                    LocalAppTracePalette.current.surface
                } else {
                    LocalAppTracePalette.current.primary
                })
                .padding(all = 16.dp)
        )
    }
}

@Preview(name = "CommonSearchField — Empty Dark", showBackground = true, widthDp = 360)
@Composable
private fun CommonSearchFieldDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonSearchField(
            value = "",
            onValueChange = {},
            placeholder = "Search requests…",
            palette = LocalAppTracePalette.current,
            modifier = Modifier
                .background(color = if (LocalAppTracePalette.current.isDark) {
                    LocalAppTracePalette.current.surface
                } else {
                    LocalAppTracePalette.current.primary
                })
                .padding(all = 16.dp)
        )
    }
}
