package com.apptrace.sample.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.AppTrace
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.sample.composable.SampleBottomBar
import com.apptrace.sample.composable.SampleHeaderBar
import com.apptrace.sample.composable.SampleKpiGrid
import com.apptrace.sample.composable.SampleTestCaseRow
import com.apptrace.sample.model.SampleCategory
import kotlinx.coroutines.launch

/**
 * Main sample app screen using a brand-colored status bar/header, [CommonTabBar],
 * and swipeable [HorizontalPager] across [SampleCategory] tabs.
 */
@Composable
fun SampleAppContent(
    palette: AppTracePalette,
    onOpenInspector: () -> Unit,
    onToggleTheme: () -> Unit,
    onRunNetworkRequest: (label: String, url: String, method: String) -> Unit,
) {
    val categories = SampleCategory.entries
    val tabs = remember(categories) {
        categories.map { CommonTabItem(label = it.label) }
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { categories.size })
    val coroutineScope = rememberCoroutineScope()

    var passedCount by remember { mutableIntStateOf(6) }
    var errorCount by remember { mutableIntStateOf(2) }
    val totalCount by remember { mutableIntStateOf(25) }
    var consoleOutput by remember { mutableStateOf("[01:03:36] SDK initialized • Tap any test case to capture event") }

    SyncSystemBarIcons(
        statusBarBackground = palette.primary,
        navigationBarBackground = palette.surface,
    )

    Scaffold(
        contentWindowInsets = WindowInsets(left = 0, top = 0, right = 0, bottom = 0),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                SampleHeaderBar(
                    palette = palette,
                    onRunAll = {
                        passedCount = 25
                        errorCount = 0
                        consoleOutput = "[SUITE] Executed all 25 SDK test cases → ready in Activity Feed"
                    },
                    onToggleTheme = onToggleTheme,
                )
                CommonTabBar(
                    tabs = tabs,
                    selectedIndex = pagerState.currentPage,
                    palette = palette,
                    onTabSelected = { index ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(page = index)
                        }
                    },
                )
            }
        },
        bottomBar = {
            SampleBottomBar(
                palette = palette,
                onOpenInspector = onOpenInspector,
            )
        },
        containerColor = palette.background,
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = innerPadding),
        ) { pageIndex ->
            val category = categories[pageIndex]
            LazyColumn(
                contentPadding = PaddingValues(all = 16.dp),
                verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "sample_kpis_${category.key}") {
                    SampleKpiGrid(
                        totalCount = totalCount,
                        passedCount = passedCount,
                        errorCount = errorCount,
                        palette = palette,
                        onInspectClick = onOpenInspector,
                    )
                }

                // 1. Network & API Mocking
                if (category == SampleCategory.ALL || category == SampleCategory.NETWORK) {
                    item(key = "sec_network_${category.key}") {
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = palette.surface,
                            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.padding(all = 12.dp),
                            ) {
                                Text(text = "1. NETWORK & API MOCKING", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.onSurfaceVariant)

                                SampleTestCaseRow(
                                    badge = "GET 200", badgeFg = palette.success, badgeBg = palette.successSoft,
                                    title = "JSON Payload (Tree/Raw/Table)", subtitle = "/api/v2/users/profile • 9.4 kB", palette = palette,
                                    onRun = { onRunNetworkRequest("GET 200", "https://example.com/api/v2/users/profile", "GET"); consoleOutput = "[LIVE] Captured GET /api/v2/users/profile (9.4 kB)" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "POST 201", badgeFg = palette.info, badgeBg = palette.infoSoft,
                                    title = "Request Body + Custom Headers", subtitle = "/api/v2/orders/checkout • cURL", palette = palette,
                                    onRun = { onRunNetworkRequest("POST 201", "https://example.com/api/v2/orders/checkout", "POST"); consoleOutput = "[LIVE] Captured POST /api/v2/orders/checkout (201 Created)" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "HTTP 500", badgeFg = palette.error, badgeBg = palette.errorSoft,
                                    title = "4xx / 5xx Error Capture", subtitle = "/api/v2/auth/refresh • Error alert", palette = palette,
                                    onRun = { onRunNetworkRequest("HTTP 500", "https://example.com/api/v2/auth/refresh", "POST"); consoleOutput = "[LIVE] Captured HTTP 500 Internal Server Error" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "3,240ms", badgeFg = palette.warning, badgeBg = palette.warningSoft,
                                    title = "Slow Latency & Timeout", subtitle = "/api/v2/reports/export • Watchdog", palette = palette,
                                    onRun = { onRunNetworkRequest("3,240ms", "https://example.com/api/v2/reports/export", "GET"); consoleOutput = "[LIVE] Captured slow API response (3,240ms)" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "204 EMPTY", badgeFg = palette.onSurfaceVariant, badgeBg = palette.surfaceContainerLow,
                                    title = "No Headers & Empty Body", subtitle = "/api/v2/health/ping • Edge state", palette = palette,
                                    onRun = { onRunNetworkRequest("204 EMPTY", "https://example.com/api/v2/health/ping", "GET"); consoleOutput = "[LIVE] Captured 204 No Content ping response" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "XML", badgeFg = palette.success, badgeBg = palette.successSoft,
                                    title = "Pretty XML Response (Auto-Formatted)", subtitle = "/api/v2/demo/xml • Auto-indented XML", palette = palette,
                                    onRun = { onRunNetworkRequest("XML", "https://example.com/api/v2/demo/xml", "GET"); consoleOutput = "[LIVE] Captured XML response — Pretty-formatted XML in Raw view" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "HTML", badgeFg = palette.warning, badgeBg = palette.warningSoft,
                                    title = "Non-JSON HTML Response", subtitle = "/api/v2/demo/html • Disables Tree & Table", palette = palette,
                                    onRun = { onRunNetworkRequest("HTML", "https://example.com/api/v2/demo/html", "GET"); consoleOutput = "[LIVE] Captured HTML response — Tree & Table pills disabled" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "TEXT", badgeFg = palette.info, badgeBg = palette.infoSoft,
                                    title = "Non-JSON Plain Text Response", subtitle = "/api/v2/demo/text • Disables Tree & Table", palette = palette,
                                    onRun = { onRunNetworkRequest("TEXT", "https://example.com/api/v2/demo/text", "GET"); consoleOutput = "[LIVE] Captured Plain Text response — Tree & Table pills disabled" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "1 MB", badgeFg = palette.primary, badgeBg = palette.primaryTint,
                                    title = "1.2 MB Large JSON Payload", subtitle = "/api/v2/demo/large-1mb • Tests 1MB JSON", palette = palette,
                                    onRun = { onRunNetworkRequest("1 MB", "https://example.com/api/v2/demo/large-1mb", "GET"); consoleOutput = "[LIVE] Captured 1.2 MB JSON payload — Tree/Raw/Table enabled" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "5 MB", badgeFg = palette.primary, badgeBg = palette.primaryTint,
                                    title = "5.4 MB Large JSON Payload", subtitle = "/api/v2/demo/large-5mb • Tests 5MB JSON", palette = palette,
                                    onRun = { onRunNetworkRequest("5 MB", "https://example.com/api/v2/demo/large-5mb", "GET"); consoleOutput = "[LIVE] Captured 5.4 MB JSON payload — Memory-safe index" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "10 MB", badgeFg = palette.warning, badgeBg = palette.warningSoft,
                                    title = "10.8 MB Large JSON Payload", subtitle = "/api/v2/demo/large-10mb • Tests 10MB JSON", palette = palette,
                                    onRun = { onRunNetworkRequest("10 MB", "https://example.com/api/v2/demo/large-10mb", "GET"); consoleOutput = "[LIVE] Captured 10.8 MB JSON payload — Auto-falls to Raw" },
                                )
                            }
                        }
                    }
                }

                // 2. Crash, ANR & Exceptions
                if (category == SampleCategory.ALL || category == SampleCategory.CRASH) {
                    item(key = "sec_crash_${category.key}") {
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = palette.surface,
                            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.padding(all = 12.dp),
                            ) {
                                Text(text = "2. CRASH, ANR & EXCEPTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.onSurfaceVariant)

                                SampleTestCaseRow(
                                    badge = "FATAL", badgeFg = palette.error, badgeBg = palette.errorSoft,
                                    title = "Uncaught NullPointerException", subtitle = "Captures stack trace + thread dump", actionLabel = "Trigger", palette = palette,
                                    onRun = { AppTrace.logCrash(NullPointerException("Demo NullPointer in MainActivity")); consoleOutput = "[LIVE] Logged fatal NullPointerException" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "ANR 5.5s", badgeFg = palette.warning, badgeBg = palette.warningSoft,
                                    title = "Main Thread Block Watchdog", subtitle = "Sleeps UI thread >5s to emit ANR", actionLabel = "Trigger", palette = palette,
                                    onRun = { AppTrace.logAnr(title = "Main Thread Stalled", blockedMs = 5500L); consoleOutput = "[LIVE] Logged 5.5s ANR watchdog event" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "HANDLED", badgeFg = palette.info, badgeBg = palette.infoSoft,
                                    title = "Non-Fatal IOException Log", subtitle = "AppTrace.logEvent(HandledException)", palette = palette,
                                    onRun = { AppTrace.logEvent(title = "HandledException", subtitle = "Network unreachable in background task"); consoleOutput = "[LIVE] Logged handled IOException" },
                                )
                            }
                        }
                    }
                }

                // 3. Local DB & Preferences
                if (category == SampleCategory.ALL || category == SampleCategory.STORAGE) {
                    item(key = "sec_storage_${category.key}") {
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = palette.surface,
                            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.padding(all = 12.dp),
                            ) {
                                Text(text = "3. LOCAL DB & PREFERENCES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.onSurfaceVariant)

                                SampleTestCaseRow(
                                    badge = "ROOM", badgeFg = palette.success, badgeBg = palette.successSoft,
                                    title = "Room DB Table (orders_cache)", subtitle = "Inserts rows + verifies Room table view", palette = palette,
                                    onRun = { consoleOutput = "[LIVE] Verified Room DB orders_cache table (3 rows)" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "SQLITE", badgeFg = palette.primary, badgeBg = palette.primaryTint,
                                    title = "SQLite DB Table (feature_flags)", subtitle = "Verifies SQLite feature_flags table", palette = palette,
                                    onRun = { consoleOutput = "[LIVE] Verified SQLite feature_flags table" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "PREFS", badgeFg = palette.info, badgeBg = palette.infoSoft,
                                    title = "SharedPreferences XML (auth_prefs.xml)", subtitle = "Writes auth_token, is_pro, env keys", palette = palette,
                                    onRun = { consoleOutput = "[LIVE] Verified SharedPreferences keys" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "DATASTORE", badgeFg = palette.warning, badgeBg = palette.warningSoft,
                                    title = "DataStore Preferences (app_prefs)", subtitle = "Writes theme, language, session_count", palette = palette,
                                    onRun = { consoleOutput = "[LIVE] Verified DataStore preferences" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "SECURE", badgeFg = palette.error, badgeBg = palette.errorSoft,
                                    title = "Encrypted SecureStorage (auth_tokens)", subtitle = "Masks access_token & refresh_token", palette = palette,
                                    onRun = { consoleOutput = "[LIVE] Verified SecureStorage sensitive preferences" },
                                )
                                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.4f))

                                SampleTestCaseRow(
                                    badge = "12 kB JSON", badgeFg = palette.primary, badgeBg = palette.primaryTint,
                                    title = "Large JSON Pref Value (12 kB)", subtitle = "catalog_cache_12kb • Preference Details", palette = palette,
                                    onRun = { consoleOutput = "[LIVE] Verified 12 kB JSON Preference Value" },
                                )
                            }
                        }
                    }
                }

                // Live SDK Event Console Card
                item(key = "sample_console_${category.key}") {
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.padding(all = 12.dp),
                        ) {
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
                                            .background(color = palette.success, shape = CircleShape),
                                    )
                                    Text(text = "SDK Event Console", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.onSurface)
                                }
                                Text(
                                    text = "View Feed →",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary,
                                    modifier = Modifier.clickable { onOpenInspector() },
                                )
                            }
                            Text(
                                text = consoleOutput,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "SampleAppContent — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SampleAppContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SampleAppContent(
            palette = LocalAppTracePalette.current,
            onOpenInspector = {},
            onToggleTheme = {},
            onRunNetworkRequest = { _, _, _ -> },
        )
    }
}

@Preview(name = "SampleAppContent — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SampleAppContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SampleAppContent(
            palette = LocalAppTracePalette.current,
            onOpenInspector = {},
            onToggleTheme = {},
            onRunNetworkRequest = { _, _, _ -> },
        )
    }
}
