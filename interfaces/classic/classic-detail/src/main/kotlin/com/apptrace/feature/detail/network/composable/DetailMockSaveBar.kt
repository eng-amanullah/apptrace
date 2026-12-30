package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Sticky bottom bar shown when creating an inline mock rule from the Network Detail Mock tab.
 */
@Composable
internal fun DetailMockSaveBar(
    enabled: Boolean,
    palette: AppTracePalette,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAlreadySaved: Boolean = false,
    onUnsaveClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(insets = WindowInsets.navigationBars.union(insets = WindowInsets.ime))
            .background(color = palette.surface),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (isAlreadySaved && onUnsaveClick != null) {
                OutlinedButton(
                    onClick = onUnsaveClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(size = 8.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (enabled) palette.error else palette.error.copy(alpha = 0.4f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.error,
                        containerColor = palette.error.copy(alpha = 0.08f),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(size = 16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_unsave_rule),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                CommonButton(
                    text = stringResource(id = R.string.apptrace_save_rule),
                    palette = palette,
                    enabled = enabled,
                    onClick = onSaveClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(name = "DetailMockSaveBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun DetailMockSaveBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DetailMockSaveBar(
            enabled = true,
            palette = LocalAppTracePalette.current,
            onSaveClick = {},
        )
    }
}

@Preview(name = "DetailMockSaveBar — Dark (Disabled)", showBackground = true, widthDp = 390)
@Composable
private fun DetailMockSaveBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DetailMockSaveBar(
            enabled = false,
            palette = LocalAppTracePalette.current,
            onSaveClick = {},
        )
    }
}

@Preview(name = "DetailMockSaveBar — Unsave Light", showBackground = true, widthDp = 390)
@Composable
private fun DetailMockSaveBarUnsaveLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DetailMockSaveBar(
            enabled = true,
            palette = LocalAppTracePalette.current,
            onSaveClick = {},
            isAlreadySaved = true,
            onUnsaveClick = {},
        )
    }
}

@Preview(name = "DetailMockSaveBar — Unsave Dark", showBackground = true, widthDp = 390)
@Composable
private fun DetailMockSaveBarUnsaveDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DetailMockSaveBar(
            enabled = true,
            palette = LocalAppTracePalette.current,
            onSaveClick = {},
            isAlreadySaved = true,
            onUnsaveClick = {},
        )
    }
}
