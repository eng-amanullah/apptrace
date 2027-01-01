package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/** Standard height for single-line AppTrace input fields (matching Mock HTTP status & delay). */
val DEFAULT_INPUT_HEIGHT: Dp = 36.dp

/** Standard corner radius for AppTrace input fields. */
val DEFAULT_INPUT_CORNER_RADIUS: Dp = 8.dp

/**
 * Standard compact monospace input field used across all AppTrace screens and forms.
 * Update height, border, shape, or typography here to update every input field app-wide.
 */
@Composable
fun CommonTextField(
    value: String,
    onValueChange: (value: String) -> Unit,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardType: KeyboardType = KeyboardType.Text,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    containerColor: Color = palette.surface,
    borderColor: Color = palette.outlineVariant,
    focusedBorderColor: Color = palette.primary,
    textColor: Color = palette.onSurface,
    placeholderColor: Color = palette.onSurfaceVariant.copy(alpha = 0.6f),
    cursorColor: Color = palette.primary,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    textFieldModifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val hasLabel = !label.isNullOrBlank()
    val surfaceModifier = (if (hasLabel) Modifier.fillMaxWidth() else modifier).let { base ->
        if (singleLine) {
            base.height(height = DEFAULT_INPUT_HEIGHT)
        } else {
            base.heightIn(min = DEFAULT_INPUT_HEIGHT)
        }
    }

    val inputSurface: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(size = DEFAULT_INPUT_CORNER_RADIUS),
            color = containerColor,
            border = BorderStroke(
                width = 1.dp,
                color = if (isFocused) focusedBorderColor else borderColor,
            ),
            modifier = surfaceModifier,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = if (singleLine) 0.dp else 8.dp),
            ) {
                leadingIcon?.invoke()
                Box(
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    if (value.isEmpty() && !placeholder.isNullOrEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = placeholderColor,
                            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        minLines = if (singleLine) 1 else minLines,
                        maxLines = if (singleLine) 1 else maxLines,
                        readOnly = readOnly,
                        enabled = enabled,
                        interactionSource = interactionSource,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = textColor,
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        cursorBrush = SolidColor(value = cursorColor),
                        onTextLayout = onTextLayout,
                        modifier = textFieldModifier.fillMaxWidth(),
                    )
                }
                trailingIcon?.invoke()
            }
        }
    }

    if (hasLabel) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = modifier,
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) focusedBorderColor else palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            inputSurface()
        }
    } else {
        inputSurface()
    }
}

@Preview(name = "CommonTextField — Light", showBackground = true, widthDp = 360)
@Composable
private fun CommonTextFieldLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonTextField(
                    value = "200",
                    onValueChange = {},
                    label = "HTTP Status",
                    placeholder = "200",
                    keyboardType = KeyboardType.Number,
                    palette = LocalAppTracePalette.current,
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonTextField(
                    value = "",
                    onValueChange = {},
                    label = "Delay (ms)",
                    placeholder = "0",
                    keyboardType = KeyboardType.Number,
                    palette = LocalAppTracePalette.current,
                    modifier = Modifier.weight(weight = 1f),
                )
            }
            CommonTextField(
                value = "curl -X GET https://api.example.com/v1/items",
                onValueChange = {},
                label = "cURL Command",
                singleLine = false,
                minLines = 3,
                palette = LocalAppTracePalette.current,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "CommonTextField — Dark", showBackground = true, widthDp = 360)
@Composable
private fun CommonTextFieldDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            CommonTextField(
                value = "/api/v1/items",
                onValueChange = {},
                label = "Endpoint",
                placeholder = "/api/...",
                palette = LocalAppTracePalette.current,
                modifier = Modifier.fillMaxWidth(),
            )
            CommonTextField(
                value = "",
                onValueChange = {},
                placeholder = "Header-Name",
                palette = LocalAppTracePalette.current,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
