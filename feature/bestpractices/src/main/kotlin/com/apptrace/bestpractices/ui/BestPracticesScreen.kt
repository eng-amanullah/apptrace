package com.apptrace.bestpractices.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.data.bestpractices.AppTraceBestPracticesAnalyzer
import com.apptrace.data.bestpractices.HostAppScanner
import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.BestPracticesAnalysisResult
import com.apptrace.domain.bestpractices.BestPracticesAnalyzer
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State manager and Screen composable for the Host App Best Practices module.
 */
@Composable
fun BestPracticesScreen(
    palette: AppTracePalette,
    searchQuery: String = "",
    clearTrigger: Int = 0,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val context = LocalContext.current
    val analyzer: BestPracticesAnalyzer = remember { AppTraceBestPracticesAnalyzer() }
    val profiles = remember { analyzer.getProfiles() }
    var activeProfile by remember { mutableStateOf(profiles.firstOrNull() ?: analyzer.getProfiles().first()) }
    var customPacks by remember { mutableStateOf(analyzer.getCustomRulePacks()) }
    var analysisResult by remember { mutableStateOf<BestPracticesAnalysisResult?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var progressStage by remember { mutableStateOf("Ready") }
    var progressValue by remember { mutableFloatStateOf(0f) }
    var scanSdkInternals by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refreshCustomPacks() {
        customPacks = analyzer.getCustomRulePacks()
    }

    fun startAnalysis() {
        if (isAnalyzing) return
        isAnalyzing = true
        progressValue = 0.05f
        progressStage = "Scanning host application components..."

        scope.launch {
            val hostSources = withContext(Dispatchers.IO) {
                HostAppScanner.scanHostApp(
                    context = context,
                    scanSdkInternals = scanSdkInternals,
                )
            }

            val result = withContext(Dispatchers.Default) {
                analyzer.runAnalysis(
                    profile = activeProfile,
                    sourceFiles = hostSources,
                    onProgress = { p, stage ->
                        progressValue = p
                        progressStage = stage
                    },
                )
            }
            analysisResult = result
            isAnalyzing = false
        }
    }

    LaunchedEffect(key1 = clearTrigger) {
        if (clearTrigger > 0) {
            analysisResult = null
        }
    }

    BestPracticesContent(
        analyzer = analyzer,
        profiles = profiles,
        activeProfile = activeProfile,
        customPacks = customPacks,
        analysisResult = analysisResult,
        isAnalyzing = isAnalyzing,
        progressStage = progressStage,
        progressValue = progressValue,
        scanSdkInternals = scanSdkInternals,
        isSampleApp = context.packageName == "com.apptrace.sample",
        searchQuery = searchQuery,
        palette = palette,
        onSelectProfile = { activeProfile = it },
        onToggleScanSdkInternals = { scanSdkInternals = it },
        onStartAnalysis = { startAnalysis() },
        onImportCustomPack = { content ->
            analyzer.importCustomRulePack(content)
            refreshCustomPacks()
        },
        onToggleCustomPack = { id, enabled ->
            analyzer.toggleCustomRulePack(id, enabled)
            refreshCustomPacks()
        },
        onRemoveCustomPack = { id ->
            analyzer.removeCustomRulePack(id)
            refreshCustomPacks()
        },
        onIntent = onIntent,
    )
}

@Composable
fun BestPracticesContent(
    analyzer: BestPracticesAnalyzer,
    profiles: List<AnalysisProfile>,
    activeProfile: AnalysisProfile,
    customPacks: List<com.apptrace.domain.bestpractices.CustomRulePack>,
    analysisResult: BestPracticesAnalysisResult?,
    isAnalyzing: Boolean,
    progressStage: String,
    progressValue: Float,
    scanSdkInternals: Boolean,
    isSampleApp: Boolean,
    searchQuery: String,
    palette: AppTracePalette,
    onSelectProfile: (AnalysisProfile) -> Unit,
    onToggleScanSdkInternals: (Boolean) -> Unit,
    onStartAnalysis: () -> Unit,
    onImportCustomPack: (String) -> Unit,
    onToggleCustomPack: (String, Boolean) -> Unit,
    onRemoveCustomPack: (String) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 7 })
    val scope = rememberCoroutineScope()
    val tabs = listOf(
        CommonTabItem(label = "Dashboard"),
        CommonTabItem(label = "Architecture"),
        CommonTabItem(label = "Catalog"),
        CommonTabItem(label = "Profiles"),
        CommonTabItem(label = "Findings"),
        CommonTabItem(label = "Recommendations"),
        CommonTabItem(label = "Stability"),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        CommonTabBar(
            tabs = tabs,
            selectedIndex = pagerState.currentPage,
            palette = palette,
            onTabSelected = { idx ->
                scope.launch { pagerState.animateScrollToPage(page = idx) }
            },
        )

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) { page ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (page) {
                    0 -> BestPracticesDashboardTab(
                        analyzer = analyzer,
                        activeProfile = activeProfile,
                        analysisResult = analysisResult,
                        isAnalyzing = isAnalyzing,
                        progressStage = progressStage,
                        progressValue = progressValue,
                        scanSdkInternals = scanSdkInternals,
                        isSampleApp = isSampleApp,
                        palette = palette,
                        onToggleScanSdkInternals = onToggleScanSdkInternals,
                        onStartAnalysis = onStartAnalysis,
                        onNavigateTab = { tabIdx ->
                            scope.launch { pagerState.animateScrollToPage(page = tabIdx) }
                        },
                    )
                    1 -> BestPracticesArchitectureTab(
                        result = analysisResult,
                        palette = palette,
                    )
                    2 -> BestPracticesCatalogTab(
                        catalog = analyzer.getCatalog(),
                        searchQuery = searchQuery,
                        palette = palette,
                        onIntent = onIntent,
                    )
                    3 -> BestPracticesProfilesTab(
                        profiles = profiles,
                        activeProfile = activeProfile,
                        customPacks = customPacks,
                        palette = palette,
                        onSelectProfile = onSelectProfile,
                        onImportCustomPack = onImportCustomPack,
                        onToggleCustomPack = onToggleCustomPack,
                        onRemoveCustomPack = onRemoveCustomPack,
                    )
                    4 -> BestPracticesFindingsTab(
                        findings = analysisResult?.findings.orEmpty(),
                        searchQuery = searchQuery,
                        palette = palette,
                        onIntent = onIntent,
                    )
                    5 -> BestPracticesRecommendationsTab(
                        recommendations = analysisResult?.recommendations.orEmpty(),
                        searchQuery = searchQuery,
                        palette = palette,
                        onIntent = onIntent,
                    )
                    else -> BestPracticesStabilityTab(
                        result = analysisResult,
                        palette = palette,
                    )
                }
            }
        }
    }
}
