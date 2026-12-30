package com.apptrace.feature.feed.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact monospace inline preview drawer rendered inside expandable feed rows
 * (cache headers, crash stack preview, or analytics event properties).
 */
@Composable
internal fun FeedInlinePreviewBox(
    lines: List<String>,
    backgroundColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    if (lines.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(size = 6.dp),
        color = backgroundColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            lines.forEach { line ->
                Text(
                    text = line,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = textColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(name = "FeedInlinePreviewBox — Light", showBackground = true, widthDp = 360)
@Composable
private fun FeedInlinePreviewBoxLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette: AppTracePalette = LocalAppTracePalette.current
        FeedInlinePreviewBox(
            lines = listOf(
                "Cache-Control: public, max-age=300",
                "Age: 42s · ETag: \"w/94f2a\"",
            ),
            backgroundColor = palette.surfaceContainerLow,
            borderColor = palette.outlineVariant.copy(alpha = 0.6f),
            textColor = palette.onSurfaceVariant,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "FeedInlinePreviewBox — Error Dark", showBackground = true, widthDp = 360)
@Composable
private fun FeedInlinePreviewBoxDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        FeedInlinePreviewBox(
            lines = listOf(
                "at CheckoutViewModel.submitOrder(CheckoutViewModel.kt:142)",
                "at PaymentSheetKt.invoke(PaymentSheet.kt:88)",
            ),
            backgroundColor = palette.errorSoft,
            borderColor = palette.error.copy(alpha = 0.3f),
            textColor = palette.error,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
