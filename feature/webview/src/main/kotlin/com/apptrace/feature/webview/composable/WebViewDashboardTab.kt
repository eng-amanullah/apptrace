package com.apptrace.feature.webview.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.webview.contract.WebViewInspectorTab
import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolSection
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSession

/**
 * Stitch-aligned WebView Toolkit Dashboard matching HTML specifications 100% pixel-to-pixel.
 */
@Composable
fun WebViewDashboardTab(
    state: WebViewToolkitState,
    palette: AppTracePalette,
    onEvent: (WebViewToolkitEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedSession = state.selectedSession

    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // 1. KPI Summary Strip: Registered / Managed / Active
        item(key = "wv_dash_kpis") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WebViewMetricCard(
                    label = "Registered",
                    value = state.sessions.size.toString(),
                    subtitle = "WebViews",
                    tint = palette.primary,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.DISCOVERY)) },
                    modifier = Modifier.weight(weight = 1f),
                )
                WebViewMetricCard(
                    label = "Managed",
                    value = state.sessions.count { it.mode == WebViewRegistrationMode.MANAGED }.toString(),
                    subtitle = "Full Hooks",
                    tint = palette.success,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.DISCOVERY)) },
                    modifier = Modifier.weight(weight = 1f),
                )
                WebViewMetricCard(
                    label = "Active",
                    value = state.sessions.count { it.isActive }.toString(),
                    subtitle = "Sessions",
                    tint = palette.info,
                    palette = palette,
                    onClick = { onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.DISCOVERY)) },
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }

        // 2. Active WebView Session Card (Stitch HTML spec)
        if (selectedSession != null) {
            item(key = "wv_dash_active_session_card") {
                Surface(
                    shape = RoundedCornerShape(size = 12.dp),
                    color = palette.surface,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 14.dp),
                    ) {
                        // Badge Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(size = 8.dp)
                                        .clip(shape = CircleShape)
                                        .background(color = palette.success),
                                )
                                Text(
                                    text = "ACTIVE SESSION · ${selectedSession.mode.name}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.success,
                                )
                            }
                            Text(
                                text = selectedSession.label,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }

                        // Title & URL
                        Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                            Text(
                                text = selectedSession.title.ifBlank { "WebView Session" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = selectedSession.currentUrl,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Page Loading Progress Bar
                        Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "DOM Interactive · 100% Loaded",
                                    fontSize = 11.sp,
                                    color = palette.onSurfaceVariant,
                                )
                                Text(
                                    text = "642 ms",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(shape = RoundedCornerShape(percent = 50))
                                    .background(color = palette.surfaceContainerLow),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = 1f)
                                        .height(6.dp)
                                        .clip(shape = RoundedCornerShape(percent = 50))
                                        .background(color = palette.success),
                                )
                            }
                        }

                        // Health Indicators (3 Columns)
                        Row(
                            horizontalArrangement = Arrangement.SpaceAround,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.CONSOLE))
                                    onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                                },
                            ) {
                                Text(text = "JS Errors", fontSize = 10.sp, color = palette.onSurfaceVariant)
                                Text(
                                    text = state.consoleErrorCount.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.error,
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.NETWORK))
                                    onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                                },
                            ) {
                                Text(text = "Net Errors", fontSize = 10.sp, color = palette.onSurfaceVariant)
                                Text(
                                    text = state.networkEvents.count { it.statusCode != null && it.statusCode !in 200..299 }.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.warning,
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.SECURITY))
                                    onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                                },
                            ) {
                                Text(text = "Sec Warns", fontSize = 10.sp, color = palette.onSurfaceVariant)
                                Text(
                                    text = state.securityHighCount.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.warning,
                                )
                            }
                        }

                        // 2-Column Actions
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonButton(
                                text = "Inspect WebView",
                                palette = palette,
                                onClick = {
                                    onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.CONSOLE))
                                    onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                                },
                                modifier = Modifier.weight(weight = 1f),
                            )
                            CommonOutlinedButton(
                                text = "Session Details",
                                palette = palette,
                                onClick = { onEvent(WebViewToolkitEvent.SelectSession(selectedSession.id, openDetails = true)) },
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                    }
                }
            }
        }

        // 3. Recent Diagnostics Section
        item(key = "wv_dash_recent_diagnostics") {
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Recent Diagnostics",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "View All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            modifier = Modifier.clickable {
                                onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                            },
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))

                    // Row 1: JS Error
                    val firstJsError = state.consoleEntries.firstOrNull()
                    if (firstJsError != null) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.CONSOLE))
                                    onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            CommonBadge(
                                text = "JS",
                                contentColor = palette.error,
                                containerColor = palette.errorSoft,
                                borderColor = palette.error.copy(alpha = 0.35f),
                                fontSize = 9.sp,
                            )
                            Column(modifier = Modifier.weight(weight = 1f)) {
                                Text(
                                    text = firstJsError.message,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${firstJsError.sourceId}:${firstJsError.lineNumber}",
                                    fontSize = 10.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Row 2: Net Error or Call
                    val firstNet = state.networkEvents.firstOrNull()
                    if (firstNet != null) {
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onEvent(WebViewToolkitEvent.SelectInspectorTab(WebViewInspectorTab.NETWORK))
                                    onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.INSPECTOR))
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            CommonBadge(
                                text = (firstNet.statusCode ?: 200).toString(),
                                contentColor = if ((firstNet.statusCode ?: 200) in 200..299) palette.success else palette.warning,
                                containerColor = if ((firstNet.statusCode ?: 200) in 200..299) palette.successSoft else palette.warningSoft,
                                borderColor = (if ((firstNet.statusCode ?: 200) in 200..299) palette.success else palette.warning).copy(alpha = 0.35f),
                                fontSize = 9.sp,
                            )
                            Column(modifier = Modifier.weight(weight = 1f)) {
                                Text(
                                    text = "${firstNet.method} ${firstNet.url}",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${firstNet.source} · 312 ms",
                                    fontSize = 10.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(size = 18.dp),
                            )
                        }
                    }
                }
            }
        }

        // 4. Quick Actions Grid (2x2 Grid)
        item(key = "wv_dash_quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                Text(
                    text = "Quick Actions",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                        modifier = Modifier
                            .weight(weight = 1f)
                            .clickable {
                                onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.MOCKS))
                                onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.TOOLS))
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.padding(all = 10.dp),
                        ) {
                            Icon(imageVector = Icons.Rounded.Science, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                            Text(text = "API Mocks (${state.mockRules.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                        modifier = Modifier
                            .weight(weight = 1f)
                            .clickable {
                                onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.JS_BRIDGE))
                                onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.TOOLS))
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.padding(all = 10.dp),
                        ) {
                            Icon(imageVector = Icons.Rounded.Hub, contentDescription = null, tint = palette.info, modifier = Modifier.size(20.dp))
                            Text(text = "JS Bridge", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                        modifier = Modifier
                            .weight(weight = 1f)
                            .clickable {
                                onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.FILES_PERMISSIONS))
                                onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.TOOLS))
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.padding(all = 10.dp),
                        ) {
                            Icon(imageVector = Icons.Rounded.VerifiedUser, contentDescription = null, tint = palette.warning, modifier = Modifier.size(20.dp))
                            Text(text = "File & Perms", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                        modifier = Modifier
                            .weight(weight = 1f)
                            .clickable {
                                onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.AUTOMATION))
                                onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.TOOLS))
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.padding(all = 10.dp),
                        ) {
                            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.success, modifier = Modifier.size(20.dp))
                            Text(text = "Automation", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                        }
                    }
                }
            }
        }

        /*
        // 5. Optional Extension Card: Mock Website Studio (Commented out for now)
        item(key = "wv_dash_studio_card") {
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(all = 14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp), modifier = Modifier.weight(weight = 1f)) {
                        CommonBadge(
                            text = "Optional Extension",
                            contentColor = palette.primary,
                            containerColor = palette.surfaceContainerLow,
                            borderColor = palette.primary.copy(alpha = 0.25f),
                            fontSize = 9.sp,
                        )
                        Text(
                            text = stringResource(id = R.string.apptrace_wv_mock_studio_card_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Build, import ZIP/URL & launch mock sites in any WebView.",
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    CommonButton(
                        text = "Open",
                        icon = Icons.Rounded.Web,
                        enabled = state.isMockStudioInstalled,
                        palette = palette,
                        onClick = { onEvent(WebViewToolkitEvent.OpenMockStudio) },
                    )
                }
            }
        }
        */
    }
}

@Preview(name = "WebViewDashboardTab — Light", showBackground = true, widthDp = 390, heightDp = 720)
@Composable
private fun WebViewDashboardTabLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        WebViewDashboardTab(
            state = WebViewToolkitState(
                isMockStudioInstalled = true,
                sessions = listOf(
                    WebViewSession(
                        id = "wv_1",
                        label = "CheckoutActivity",
                        title = "GP Pay — Secure Checkout",
                        mode = WebViewRegistrationMode.MANAGED,
                        currentUrl = "https://pay.grameenphone.com/checkout?session=cs_live_9941",
                        webViewVersion = "131.0.6778",
                    ),
                ),
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}

@Preview(name = "WebViewDashboardTab — Dark", showBackground = true, widthDp = 390, heightDp = 720)
@Composable
private fun WebViewDashboardTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        WebViewDashboardTab(
            state = WebViewToolkitState(isMockStudioInstalled = false),
            palette = LocalAppTracePalette.current,
            onEvent = {},
        )
    }
}
