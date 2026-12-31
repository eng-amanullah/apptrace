package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.model.WebViewSupportLevel

/**
 * Honest capability badge displaying `REAL`, `MOCKED`, `SIMULATED`, or `UNSUPPORTED`.
 */
@Composable
fun WebViewStatusBadge(
    level: WebViewSupportLevel,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val labelRes = when (level) {
        WebViewSupportLevel.REAL -> R.string.apptrace_wv_badge_real
        WebViewSupportLevel.MOCKED -> R.string.apptrace_wv_badge_mocked
        WebViewSupportLevel.SIMULATED -> R.string.apptrace_wv_badge_simulated
        WebViewSupportLevel.UNSUPPORTED -> R.string.apptrace_wv_badge_unsupported
    }
    val fg = when (level) {
        WebViewSupportLevel.REAL -> palette.success
        WebViewSupportLevel.MOCKED -> palette.info
        WebViewSupportLevel.SIMULATED -> palette.warning
        WebViewSupportLevel.UNSUPPORTED -> palette.error
    }
    val bg = when (level) {
        WebViewSupportLevel.REAL -> palette.successSoft
        WebViewSupportLevel.MOCKED -> palette.infoSoft
        WebViewSupportLevel.SIMULATED -> palette.warningSoft
        WebViewSupportLevel.UNSUPPORTED -> palette.errorSoft
    }
    CommonBadge(
        text = stringResource(id = labelRes),
        contentColor = fg,
        containerColor = bg,
        borderColor = fg.copy(alpha = 0.4f),
        fontSize = 10.sp,
        modifier = modifier,
    )
}

@Preview(name = "WebViewStatusBadge — Light", showBackground = true)
@Composable
private fun WebViewStatusBadgeLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewStatusBadge(
            level = WebViewSupportLevel.REAL,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 6.dp),
        )
    }
}

@Preview(name = "WebViewStatusBadge — Dark", showBackground = true)
@Composable
private fun WebViewStatusBadgeDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewStatusBadge(
            level = WebViewSupportLevel.UNSUPPORTED,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 6.dp),
        )
    }
}
