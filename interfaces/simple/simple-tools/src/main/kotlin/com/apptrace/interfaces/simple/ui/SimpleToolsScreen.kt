package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkSimulationMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleDeveloperToolTile
import com.apptrace.interfaces.simple.composable.SimpleMockRowCard
import com.apptrace.interfaces.simple.composable.SimpleSegmentedControl
import com.apptrace.interfaces.simple.composable.SimpleStorageRowCard
import com.apptrace.interfaces.simple.model.SimpleStorageCategory
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData

/**
 * Screen 3 of AppTrace Simple — Tools & Mocks with network speed selector,
 * active mocks list, on-device storage, 2x2 Developer tools grid, and Feature flags row.
 */
@Composable
fun SimpleToolsScreen(
    simulationMode: NetworkSimulationMode,
    mockRules: List<MockRule>,
    dbTables: List<DbTable>,
    logErrorCount: Int,
    leakCount: Int,
    liveFps: Int,
    activeEnvPreset: String,
    activeFlagCount: Int,
    palette: AppTracePalette,
    onAddMock: () -> Unit,
    onSelectSpeed: (NetworkSimulationMode) -> Unit,
    onEditMock: (MockRule) -> Unit,
    onToggleMock: (String) -> Unit,
    onOpenStorageCategory: (SimpleStorageCategory) -> Unit,
    onOpenCurlRunner: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenLeaks: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenFeatureFlags: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    topBarContent: (@Composable () -> Unit)? = null,
) {
    val speedSelection = remember(key1 = simulationMode) {
        SimpleFormatters.speedOptionFor(mode = simulationMode)
    }
    val prefsTables = remember(key1 = dbTables) {
        SimpleFormatters.tablesForCategory(tables = dbTables, category = SimpleStorageCategory.PREFS)
    }
    val sqliteTables = remember(key1 = dbTables) {
        SimpleFormatters.tablesForCategory(tables = dbTables, category = SimpleStorageCategory.SQLITE)
    }
    val prefsKeyCount = remember(key1 = prefsTables) { prefsTables.sumOf { it.rowCount } }
    val sqliteRowCount = remember(key1 = sqliteTables) { sqliteTables.sumOf { it.rowCount } }

    val speedOptions = listOf(
        NetworkSimulationMode.NONE to stringResource(id = R.string.apptrace_simple_tools_speed_normal),
        NetworkSimulationMode.SLOW_3G to stringResource(id = R.string.apptrace_simple_tools_speed_slow_3g),
        NetworkSimulationMode.OFFLINE to stringResource(id = R.string.apptrace_simple_tools_speed_offline),
    )
    val speedLabel = speedOptions.firstOrNull { it.first == speedSelection }?.second
        ?: stringResource(id = R.string.apptrace_simple_tools_speed_normal)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding(),
    ) {
        if (showHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_tools_title),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
                SimpleCircularIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(id = R.string.apptrace_simple_tools_add_mock_cd),
                    palette = palette,
                    containerColor = palette.primaryTint,
                    contentColor = palette.onPrimaryTint,
                    onClick = onAddMock,
                )
            }
        }

        if (topBarContent != null) {
            topBarContent()
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = if (topBarContent != null) 12.dp else 0.dp,
                bottom = if (topBarContent != null) 32.dp else 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            // Network Speed Simulator Card
            item(key = "simple_network_speed") {
                Surface(
                    shape = RoundedCornerShape(size = 20.dp),
                    color = palette.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_tools_network_speed),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = speedLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                        SimpleSegmentedControl(
                            options = speedOptions,
                            selected = speedSelection,
                            palette = palette,
                            onSelect = onSelectSpeed,
                        )
                    }
                }
            }

            // Active Mocks Section
            item(key = "simple_mocks_header") {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_tools_active_mocks),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }

            if (mockRules.isEmpty()) {
                item(key = "simple_mocks_empty") {
                    Surface(
                        shape = RoundedCornerShape(size = 20.dp),
                        color = palette.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_simple_tools_no_mocks),
                            fontSize = 13.sp,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(all = 16.dp),
                        )
                    }
                }
            } else {
                items(
                    items = mockRules,
                    key = { it.id },
                ) { rule ->
                    SimpleMockRowCard(
                        rule = rule,
                        palette = palette,
                        onClick = { onEditMock(rule) },
                        onToggle = { onToggleMock(rule.id) },
                    )
                }
            }

            // On-Device Storage Section
            item(key = "simple_storage_header") {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_tools_storage),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }

            item(key = "simple_storage_prefs") {
                SimpleStorageRowCard(
                    icon = Icons.Rounded.Key,
                    title = stringResource(id = R.string.apptrace_simple_tools_shared_prefs),
                    subtitle = stringResource(id = R.string.apptrace_simple_tools_prefs_subtitle, prefsKeyCount),
                    palette = palette,
                    onClick = { onOpenStorageCategory(SimpleStorageCategory.PREFS) },
                )
            }

            item(key = "simple_storage_sqlite") {
                SimpleStorageRowCard(
                    icon = Icons.Rounded.Storage,
                    title = stringResource(id = R.string.apptrace_simple_tools_sqlite),
                    subtitle = stringResource(
                        id = R.string.apptrace_simple_tools_sqlite_subtitle,
                        sqliteTables.size,
                        sqliteRowCount,
                    ),
                    palette = palette,
                    onClick = { onOpenStorageCategory(SimpleStorageCategory.SQLITE) },
                )
            }

            // Developer Tools 2x2 Grid (Stitch parity)
            item(key = "simple_dev_tools_header") {
                Text(
                    text = stringResource(id = R.string.apptrace_simple_tools_dev_tools),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }

            item(key = "simple_dev_tools_row_1") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SimpleDeveloperToolTile(
                        icon = Icons.Rounded.Terminal,
                        title = stringResource(id = R.string.apptrace_simple_tools_curl_title),
                        subtitle = stringResource(id = R.string.apptrace_simple_tools_curl_subtitle),
                        iconBg = palette.primaryTint,
                        iconTint = palette.onPrimaryTint,
                        palette = palette,
                        onClick = onOpenCurlRunner,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    SimpleDeveloperToolTile(
                        icon = Icons.AutoMirrored.Rounded.Article,
                        title = stringResource(id = R.string.apptrace_simple_tools_logs_title),
                        subtitle = if (logErrorCount > 0) {
                            stringResource(id = R.string.apptrace_simple_tools_logs_errors, logErrorCount)
                        } else {
                            stringResource(id = R.string.apptrace_simple_tools_logs_empty)
                        },
                        iconBg = palette.primaryTint,
                        iconTint = palette.onPrimaryTint,
                        palette = palette,
                        onClick = onOpenLogs,
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
            }

            item(key = "simple_dev_tools_row_2") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SimpleDeveloperToolTile(
                        icon = Icons.Rounded.Memory,
                        title = stringResource(id = R.string.apptrace_simple_tools_leaks_title),
                        subtitle = if (leakCount > 0) {
                            stringResource(id = R.string.apptrace_simple_tools_leaks_retained, leakCount)
                        } else {
                            stringResource(id = R.string.apptrace_simple_tools_leaks_clean)
                        },
                        iconBg = palette.secondarySoft,
                        iconTint = palette.secondary,
                        palette = palette,
                        onClick = onOpenLeaks,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    SimpleDeveloperToolTile(
                        icon = Icons.Rounded.Speed,
                        title = stringResource(id = R.string.apptrace_simple_tools_perf_title),
                        subtitle = if (liveFps > 0) {
                            stringResource(id = R.string.apptrace_simple_tools_perf_fps, liveFps)
                        } else {
                            stringResource(id = R.string.apptrace_simple_tools_perf_live)
                        },
                        iconBg = palette.successSoft,
                        iconTint = palette.success,
                        palette = palette,
                        onClick = onOpenPerformance,
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
            }

            item(key = "simple_feature_flags_row") {
                SimpleStorageRowCard(
                    icon = Icons.Rounded.Flag,
                    title = stringResource(id = R.string.apptrace_simple_tools_flags_title),
                    subtitle = stringResource(
                        id = R.string.apptrace_simple_tools_flags_subtitle,
                        activeEnvPreset,
                        activeFlagCount,
                    ),
                    palette = palette,
                    onClick = onOpenFeatureFlags,
                )
            }
        }
    }
}

@Preview(name = "SimpleToolsScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleToolsScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleToolsScreen(
            simulationMode = NetworkSimulationMode.NONE,
            mockRules = SimplePreviewData.mockRules,
            dbTables = SimplePreviewData.dbTables,
            logErrorCount = 3,
            leakCount = 2,
            liveFps = 60,
            activeEnvPreset = "Staging",
            activeFlagCount = 3,
            palette = LocalAppTracePalette.current,
            onAddMock = {},
            onSelectSpeed = {},
            onEditMock = {},
            onToggleMock = {},
            onOpenStorageCategory = {},
            onOpenCurlRunner = {},
            onOpenLogs = {},
            onOpenLeaks = {},
            onOpenPerformance = {},
            onOpenFeatureFlags = {},
        )
    }
}

@Preview(name = "SimpleToolsScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleToolsScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleToolsScreen(
            simulationMode = NetworkSimulationMode.SLOW_3G,
            mockRules = SimplePreviewData.mockRules,
            dbTables = SimplePreviewData.dbTables,
            logErrorCount = 0,
            leakCount = 0,
            liveFps = 58,
            activeEnvPreset = "Prod",
            activeFlagCount = 1,
            palette = LocalAppTracePalette.current,
            onAddMock = {},
            onSelectSpeed = {},
            onEditMock = {},
            onToggleMock = {},
            onOpenStorageCategory = {},
            onOpenCurlRunner = {},
            onOpenLogs = {},
            onOpenLeaks = {},
            onOpenPerformance = {},
            onOpenFeatureFlags = {},
        )
    }
}
