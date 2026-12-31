package com.apptrace.core.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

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

@Preview(name = "CommonAutoResizedText — Light", showBackground = true)
@Composable
private fun CommonAutoResizedTextLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Surface(color = palette.background) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                modifier = Modifier.padding(all = 12.dp),
            ) {
                CommonAutoResizedText(
                    text = "GET",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = palette.info,
                    modifier = Modifier.width(width = 80.dp),
                )
                CommonAutoResizedText(
                    text = "DESTROYED",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = palette.error,
                    modifier = Modifier.width(width = 80.dp),
                )
                CommonAutoResizedText(
                    text = "UNAUTHORIZED_ACCESS",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                    modifier = Modifier.width(width = 152.dp),
                )
            }
        }
    }
}

@Preview(name = "CommonAutoResizedText — Dark", showBackground = true)
@Composable
private fun CommonAutoResizedTextDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Surface(color = palette.background) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                modifier = Modifier.padding(all = 12.dp),
            ) {
                CommonAutoResizedText(
                    text = "200 OK",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = palette.success,
                    modifier = Modifier.width(width = 80.dp),
                )
                CommonAutoResizedText(
                    text = "DESTROYED",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = palette.warning,
                    modifier = Modifier.width(width = 80.dp),
                )
                CommonAutoResizedText(
                    text = "UNAUTHORIZED_ACCESS",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                    modifier = Modifier.width(width = 152.dp),
                )
            }
        }
    }
}
