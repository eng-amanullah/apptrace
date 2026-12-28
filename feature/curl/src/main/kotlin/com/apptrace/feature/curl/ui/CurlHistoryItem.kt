package com.apptrace.feature.curl.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.StoredCurlRequest

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CurlHistoryItem(
    item: StoredCurlRequest,
    palette: AppTracePalette,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        color = if (isSelected) {
            palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
        } else {
            palette.surface
        },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(12.dp),
        ) {
            Text(
                text = item.command,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = palette.onSurface,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "CurlHistoryItem — Compact Light", showBackground = true, widthDp = 390)
@Composable
private fun CurlHistoryItemPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlHistoryItem(
            item = StoredCurlRequest(
                id = 1,
                command = "curl -X POST https://api.example.com/users -H 'Authorization: Bearer token' -d '{\"name\":\"Ada\"}'",
                state = "executed",
                updatedAtMillis = 0,
            ),
            palette = LocalAppTracePalette.current,
            onClick = {},
            onLongClick = {},
        )
    }
}
