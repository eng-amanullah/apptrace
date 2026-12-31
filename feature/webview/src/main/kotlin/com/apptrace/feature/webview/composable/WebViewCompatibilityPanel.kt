package com.apptrace.feature.webview.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewCompatibilityReport
import com.apptrace.feature.webview.model.WebViewFeatureStatus

/**
 * Compatibility Report panel displaying active WebView provider, API level,
 * `WebViewFeature` flags, and OEM/MIUI notes.
 */
@Composable
fun WebViewCompatibilityPanel(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = state.compatibilityReport
    LazyColumn(
        contentPadding = PaddingValues(all = 12.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "wv_compat_refresh") {
            CommonButton(
                text = stringResource(id = R.string.apptrace_wv_compat_refresh),
                icon = Icons.Rounded.Refresh,
                palette = palette,
                onClick = { onEvent(WebViewToolkitEvent.RefreshCompatibility) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (report != null) {
            item(key = "wv_compat_pkg") {
                CommonCard(title = stringResource(id = R.string.apptrace_wv_compat_package), palette = palette) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Text(text = "${report.webViewPackage} (${report.webViewVersion})", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = palette.onSurface)
                        Text(text = "${report.manufacturer} ${report.model} · API ${report.androidApiLevel}", fontSize = 11.sp, color = palette.onSurfaceVariant)
                    }
                }
            }
            item(key = "wv_compat_oem") {
                CommonCard(title = stringResource(id = R.string.apptrace_wv_compat_oem_notes), palette = palette) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        report.oemNotes.forEach { note ->
                            Text(text = "• $note", fontSize = 12.sp, color = palette.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "wv_compat_feats_hdr") {
                WebViewSectionHeader(
                    title = stringResource(id = R.string.apptrace_wv_compat_features),
                    palette = palette,
                )
            }
            itemsIndexed(
                items = report.features,
                key = { index, f -> "${f.featureName}_$index" },
            ) { _, feat ->
                CommonCard(palette = palette) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(weight = 1f).padding(end = 8.dp)) {
                            Text(
                                text = feat.featureName,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(text = feat.note, fontSize = 10.sp, color = palette.onSurfaceVariant)
                        }
                        CommonBadge(
                            text = if (feat.supported) "YES" else "NO",
                            contentColor = if (feat.supported) palette.success else palette.error,
                            containerColor = if (feat.supported) palette.successSoft else palette.errorSoft,
                            borderColor = (if (feat.supported) palette.success else palette.error).copy(alpha = 0.4f),
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "WebViewCompatibilityPanel — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewCompatibilityPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewCompatibilityPanel(
            state = WebViewToolkitState(
                compatibilityReport = WebViewCompatibilityReport(
                    androidApiLevel = 35,
                    manufacturer = "Xiaomi",
                    model = "24090RA29G",
                    webViewPackage = "com.google.android.webview",
                    webViewVersion = "131.0.6778",
                    features = listOf(WebViewFeatureStatus("WEB_MESSAGE_LISTENER", true, "Origin-restricted messaging")),
                    oemNotes = listOf("MIUI/HyperOS dark mode override note."),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewCompatibilityPanel — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun WebViewCompatibilityPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewCompatibilityPanel(
            state = WebViewToolkitState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
