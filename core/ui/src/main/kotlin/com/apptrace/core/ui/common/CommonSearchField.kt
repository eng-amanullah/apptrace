package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.yield

/**
 * Reusable search text field built on [CommonTextField] with leading search icon,
 * trailing clear button, and optional [autoFocus] to immediately focus and open the keyboard.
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
            yield()
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    CommonTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        palette = palette,
        containerColor = fieldBackground,
        borderColor = fieldForeground.copy(alpha = 0.65f),
        focusedBorderColor = fieldForeground,
        textColor = fieldForeground,
        placeholderColor = fieldHint,
        cursorColor = fieldForeground,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = fieldHint,
                modifier = Modifier.size(size = 18.dp),
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(id = R.string.apptrace_action_clear_search),
                    tint = fieldHint,
                    modifier = Modifier
                        .size(size = 20.dp)
                        .clip(shape = CircleShape)
                        .clickable { onValueChange("") }
                        .padding(all = 2.dp),
                )
            }
        } else {
            null
        },
        textFieldModifier = if (autoFocus) {
            Modifier.focusRequester(focusRequester = focusRequester)
        } else {
            Modifier
        },
        modifier = modifier,
    )
}

@Preview(name = "CommonSearchField — Light", showBackground = true, widthDp = 360)
@Composable
private fun CommonSearchFieldLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonSearchField(
            value = "login",
            onValueChange = {},
            placeholder = "Search logs…",
            palette = LocalAppTracePalette.current,
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.primary)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Preview(name = "CommonSearchField — Dark", showBackground = true, widthDp = 360)
@Composable
private fun CommonSearchFieldDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonSearchField(
            value = "",
            onValueChange = {},
            placeholder = "Search logs…",
            palette = LocalAppTracePalette.current,
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
