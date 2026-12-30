package com.apptrace.core.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Text component that automatically reduces font size when the string overflows
 * available width, down to [minFontSize].
 */
@Composable
fun CommonAutoResizedText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontFamily: FontFamily? = null,
    fontSize: TextUnit = 12.sp,
    minFontSize: TextUnit = 8.sp,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = false,
    style: TextStyle = TextStyle.Default,
) {
    var resizedFontSize by remember(key1 = text, key2 = fontSize) {
        mutableStateOf(value = fontSize)
    }

    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = fontFamily,
        fontSize = resizedFontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap,
        style = style,
        onTextLayout = { result ->
            if ((result.didOverflowWidth) && (resizedFontSize.value > minFontSize.value)) {
                val nextValue = (resizedFontSize.value - 0.5f).coerceAtLeast(minimumValue = minFontSize.value)
                resizedFontSize = nextValue.sp
            }
        },
    )
}
