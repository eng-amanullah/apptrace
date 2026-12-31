package com.apptrace.feature.webview.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSession

/**
 * Selectable summary card displaying one registered or discovered [WebViewSession].
 */
@Composable
fun WebViewSessionCard(
    session: WebViewSession,
    selected: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modeLabel = when (session.mode) {
        WebViewRegistrationMode.MANAGED -> stringResource(id = R.string.apptrace_wv_mode_managed)
        WebViewRegistrationMode.REGISTERED -> stringResource(id = R.string.apptrace_wv_mode_registered)
        WebViewRegistrationMode.DISCOVERED -> stringResource(id = R.string.apptrace_wv_mode_discovered)
        WebViewRegistrationMode.DELEGATED -> stringResource(id = R.string.apptrace_wv_mode_delegated)
        WebViewRegistrationMode.UNATTACHED -> stringResource(id = R.string.apptrace_wv_mode_unattached)
    }
    val statusColor = if (session.isActive) palette.success else palette.onSurfaceVariant
    val statusBg = if (session.isActive) palette.successSoft else palette.surfaceContainer

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = if (selected) palette.primaryTint else palette.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.primary else palette.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = session.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f),
                )
                CommonBadge(
                    text = stringResource(
                        id = if (session.isActive) R.string.apptrace_wv_badge_active else R.string.apptrace_wv_badge_detached,
                    ),
                    contentColor = statusColor,
                    containerColor = statusBg,
                    borderColor = statusColor.copy(alpha = 0.35f),
                    fontSize = 10.sp,
                )
            }
            if (session.currentUrl.isNotBlank()) {
                Text(
                    text = session.currentUrl,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CommonBadge(
                    text = modeLabel,
                    contentColor = palette.primary,
                    containerColor = palette.surfaceContainerLow,
                    borderColor = palette.primary.copy(alpha = 0.25f),
                    fontSize = 10.sp,
                )
                if (session.webViewVersion.isNotBlank()) {
                    Text(
                        text = "v${session.webViewVersion}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(name = "WebViewSessionCard — Light", showBackground = true, widthDp = 360)
@Composable
private fun WebViewSessionCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewSessionCard(
            session = WebViewSession(
                id = "wv_1",
                label = "Checkout WebView",
                mode = WebViewRegistrationMode.MANAGED,
                currentUrl = "https://checkout.example.com/pay",
                webViewVersion = "131.0.6778",
            ),
            selected = true,
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "WebViewSessionCard — Dark", showBackground = true, widthDp = 360)
@Composable
private fun WebViewSessionCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewSessionCard(
            session = WebViewSession(
                id = "wv_2",
                label = "Help Center",
                mode = WebViewRegistrationMode.DISCOVERED,
                currentUrl = "https://docs.example.com",
                isActive = false,
            ),
            selected = false,
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
