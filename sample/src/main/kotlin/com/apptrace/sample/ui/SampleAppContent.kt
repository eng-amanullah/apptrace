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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxWithConstraints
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
import com.apptrace.sample.data.SampleTestCatalog
import com.apptrace.sample.model.SampleBadgeTone
import com.apptrace.sample.model.SampleCategory
import com.apptrace.sample.model.SampleTestCaseSpec
import kotlinx.coroutines.launch

/**
 * Main sample app screen with brand-colored header, dynamic [CommonTabBar] counts,
 * and swipeable [HorizontalPager] backed by [SampleTestCatalog].
 */
@Composable
fun SampleAppContent(
    palette: AppTracePalette,
    onOpenInspector: () -> Unit,
    onToggleTheme: () -> Unit,
    onRunCase: (spec: SampleTestCaseSpec, onResult: (ok: Boolean, message: String) -> Unit) -> Unit,
    onRunAll: (
        cases: List<SampleTestCaseSpec>,
        onProgress: (passed: Int, errors: Int, message: String) -> Unit,
        onComplete: () -> Unit,
    ) -> Unit,
) {
    val categories = SampleCategory.entries
    val allCases = remember { SampleTestCatalog.allCases }
    val tabs = remember(categories, allCases) {
        categories.map { category ->
            val count = SampleTestCatalog.countFor(category = category)
            CommonTabItem(label = "${category.baseLabel} ($count)")
        }
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { categories.size })
    val coroutineScope = rememberCoroutineScope()

    var passedCount by remember { mutableIntStateOf(0) }
    var errorCount by remember { mutableIntStateOf(0) }
    var isRunningAll by remember { mutableStateOf(false) }
    var consoleOutput by remember {
        mutableStateOf("SDK ready • ${allCases.size} Play Store–safe demo cases loaded")
    }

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
                    totalCount = allCases.size,
                    isRunningAll = isRunningAll,
                    onRunAll = {
                        if (isRunningAll) return@SampleHeaderBar
                        isRunningAll = true
                        passedCount = 0
                        errorCount = 0
                        consoleOutput = "[SUITE] Running ${allCases.size} demo cases…"
                        onRunAll(
                            allCases,
                            { passed, errors, message ->
                                passedCount = passed
                                errorCount = errors
                                consoleOutput = message
                            },
                            {
                                isRunningAll = false
                            },
                        )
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = innerPadding),
        ) {
            val isTablet = maxWidth >= 640.dp

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { pageIndex ->
                val category = categories[pageIndex]
                val groupedCases = remember(category, allCases) {
                    SampleTestCatalog.casesFor(category = category)
                        .groupBy { it.category }
                        .entries
                        .toList()
                }
                val tabTotal = remember(category, allCases) {
                    SampleTestCatalog.countFor(category = category)
                }

                LazyColumn(
                    contentPadding = PaddingValues(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "sample_kpis_${category.key}") {
                        SampleKpiGrid(
                            totalCount = tabTotal,
                            passedCount = passedCount,
                            errorCount = errorCount,
                            palette = palette,
                            onInspectClick = onOpenInspector,
                        )
                    }

                    if (isTablet && groupedCases.size > 1) {
                        item(key = "sample_grouped_grid_${category.key}") {
                            val leftCases = groupedCases.filterIndexed { index, _ -> index % 2 == 0 }
                            val rightCases = groupedCases.filterIndexed { index, _ -> index % 2 != 0 }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    leftCases.forEach { (groupCategory, cases) ->
                                        SampleCategoryGroupCard(
                                            groupCategory = groupCategory,
                                            cases = cases,
                                            palette = palette,
                                            onRunCase = { spec ->
                                                consoleOutput = "[RUNNING] ${spec.badge} • ${spec.title}"
                                                onRunCase(spec) { ok, message ->
                                                    if (ok) passedCount += 1 else errorCount += 1
                                                    consoleOutput = message
                                                }
                                            },
                                        )
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    rightCases.forEach { (groupCategory, cases) ->
                                        SampleCategoryGroupCard(
                                            groupCategory = groupCategory,
                                            cases = cases,
                                            palette = palette,
                                            onRunCase = { spec ->
                                                consoleOutput = "[RUNNING] ${spec.badge} • ${spec.title}"
                                                onRunCase(spec) { ok, message ->
                                                    if (ok) passedCount += 1 else errorCount += 1
                                                    consoleOutput = message
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = groupedCases,
                            key = { (groupCategory, _) -> "sec_${category.key}_${groupCategory.key}" },
                        ) { (groupCategory, cases) ->
                            SampleCategoryGroupCard(
                                groupCategory = groupCategory,
                                cases = cases,
                                palette = palette,
                                onRunCase = { spec ->
                                    consoleOutput = "[RUNNING] ${spec.badge} • ${spec.title}"
                                    onRunCase(spec) { ok, message ->
                                        if (ok) passedCount += 1 else errorCount += 1
                                        consoleOutput = message
                                    }
                                },
                            )
                        }
                    }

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
                                                .background(
                                                    color = if (isRunningAll) palette.warning else palette.success,
                                                    shape = CircleShape,
                                                ),
                                        )
                                        Text(
                                            text = "SDK Event Console",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.onSurface,
                                        )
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
}

@Composable
private fun SampleCategoryGroupCard(
    groupCategory: SampleCategory,
    cases: List<SampleTestCaseSpec>,
    palette: AppTracePalette,
    onRunCase: (SampleTestCaseSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Text(
                text = sectionHeaderTitle(category = groupCategory, count = cases.size),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
            )

            cases.forEachIndexed { index, spec ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.4f),
                    )
                }
                val (badgeFg, badgeBg) = badgeColors(tone = spec.tone, palette = palette)
                SampleTestCaseRow(
                    badge = spec.badge,
                    badgeFg = badgeFg,
                    badgeBg = badgeBg,
                    title = spec.title,
                    subtitle = spec.subtitle,
                    palette = palette,
                    actionLabel = spec.actionLabel,
                    onRun = { onRunCase(spec) },
                )
            }
        }
    }
}

private fun sectionHeaderTitle(category: SampleCategory, count: Int): String = when (category) {
    SampleCategory.NETWORK -> "1. NETWORK, PROTOCOLS, ENCODINGS & LARGE JSON ($count)"
    SampleCategory.CRASH -> "2. CRASH, ANR & EXCEPTIONS — PLAY STORE SAFE ($count)"
    SampleCategory.STORAGE -> "3. LOCAL DB & PREFERENCES ($count)"
    SampleCategory.PERF -> "4. PERF, RECOMPOSITION, LIFECYCLE & LEAKS ($count)"
    SampleCategory.WEBVIEW -> "5. WEBVIEW & LOGCAT ($count)"
    SampleCategory.SDK -> "6. SDK & PROVIDER EVENTS ($count)"
    SampleCategory.ALL -> "ALL TEST CASES ($count)"
}

private fun badgeColors(tone: SampleBadgeTone, palette: AppTracePalette): Pair<Color, Color> =
    when (tone) {
        SampleBadgeTone.PRIMARY -> palette.primary to palette.primaryTint
        SampleBadgeTone.SUCCESS -> palette.success to palette.successSoft
        SampleBadgeTone.INFO -> palette.info to palette.infoSoft
        SampleBadgeTone.WARNING -> palette.warning to palette.warningSoft
        SampleBadgeTone.ERROR -> palette.error to palette.errorSoft
        SampleBadgeTone.NEUTRAL -> palette.onSurfaceVariant to palette.surfaceContainerLow
    }

@Preview(name = "Phone — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Preview(name = "Tablet — Light", showBackground = true, widthDp = 840, heightDp = 1024)
@Composable
private fun SampleAppContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SampleAppContent(
            palette = LocalAppTracePalette.current,
            onOpenInspector = {},
            onToggleTheme = {},
            onRunCase = { _, _ -> },
            onRunAll = { _, _, _ -> },
        )
    }
}

@Preview(name = "Phone — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Preview(name = "Tablet — Dark", showBackground = true, widthDp = 840, heightDp = 1024)
@Composable
private fun SampleAppContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SampleAppContent(
            palette = LocalAppTracePalette.current,
            onOpenInspector = {},
            onToggleTheme = {},
            onRunCase = { _, _ -> },
            onRunAll = { _, _, _ -> },
        )
    }
}
