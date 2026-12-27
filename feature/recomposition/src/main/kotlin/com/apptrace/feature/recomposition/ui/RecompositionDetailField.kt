package com.apptrace.feature.recomposition.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
internal fun RecompositionDetailField(
    label: String,
    value: String,
    palette: AppTracePalette,
) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurfaceVariant,
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = palette.onSurface,
        )
    }
}

@Preview(name = "RecompositionDetailField — Light", showBackground = true, widthDp = 390)
@Composable
private fun RecompositionDetailFieldLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionDetailField(
            label = "Recompositions",
            value = "48×",
            palette = LocalAppTracePalette.current,
        )
    }
}
