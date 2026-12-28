package com.apptrace.bestpractices.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.BestPracticesAnalysisResult
import com.apptrace.domain.bestpractices.BestPracticesAnalyzer
import com.apptrace.domain.bestpractices.RuleSeverity

@Composable
internal fun BestPracticesDashboardTab(
    analyzer: BestPracticesAnalyzer,
    activeProfile: AnalysisProfile,
    analysisResult: BestPracticesAnalysisResult?,
    isAnalyzing: Boolean,
    progressStage: String,
    progressValue: Float,
    scanSdkInternals: Boolean,
    isSampleApp: Boolean,
    palette: AppTracePalette,
    onToggleScanSdkInternals: (Boolean) -> Unit,
    onStartAnalysis: () -> Unit,
    onNavigateTab: (Int) -> Unit,
) {
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
    val catalog = analyzer.getCatalog()

    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (isSampleApp) {
            item(key = "sample_target_toggle") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceContainerLow),
                    shape = RoundedCornerShape(size = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = "SDK INTERNAL INSPECTION MODE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                            )
                            Text(
                                text = if (scanSdkInternals) "Target: AppTrace SDK (com.apptrace)" else "Target: Sample App (com.apptrace.sample)",
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = scanSdkInternals,
                            onCheckedChange = onToggleScanSdkInternals,
                        )
                    }
                }
            }
        }

        item(key = "header_summary") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surfaceContainerLow),
                shape = RoundedCornerShape(size = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.padding(all = 16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                            Text(
                                text = "OFFLINE BEST PRACTICES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = palette.primary,
                            )
                            Text(
                                text = activeProfile.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onSurface,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = palette.primary,
                        )
                    }

                    Text(
                        text = activeProfile.description,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )

                    if (isAnalyzing) {
                        Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                            LinearProgressIndicator(
                                progress = { progressValue },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = progressStage,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.primary,
                            )
                        }
                    } else {
                        Button(
                            onClick = onStartAnalysis,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                            Text(text = "Run Codebase Analysis")
                        }
                    }
                }
            }
        }

        if (analysisResult != null) {
            val result = analysisResult
            val criticalCount = result.findings.count { it.severity == RuleSeverity.CRITICAL }
            val highCount = result.findings.count { it.severity == RuleSeverity.HIGH }
            val mediumCount = result.findings.count { it.severity == RuleSeverity.MEDIUM }
            val lowCount = result.findings.count { it.severity == RuleSeverity.LOW }

            item(key = "analysis_score_card") {
                Surface(
                    shape = RoundedCornerShape(size = 12.dp),
                    color = palette.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier.padding(all = 16.dp),
                    ) {
                        Text(
                            text = "ANALYSIS RESULTS SUMMARY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            StatBox(title = "Scanned Files", value = "${result.scannedFileCount}", palette = palette)
                            StatBox(title = "Total Findings", value = "${result.totalFindingsCount}", palette = palette)
                            StatBox(title = "Recommendations", value = "${result.recommendations.size}", palette = palette)
                            StatBox(title = "Duration", value = "${result.durationMs}ms", palette = palette)
                        }

                        HorizontalDivider(thickness = 1.dp, color = dividerColor)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SeverityBadge("CRITICAL", criticalCount, palette.error, palette)
                            SeverityBadge("HIGH", highCount, palette.warning, palette)
                            SeverityBadge("MEDIUM", mediumCount, palette.primary, palette)
                            SeverityBadge("LOW", lowCount, palette.onSurfaceVariant, palette)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = { onNavigateTab(3) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = "View Findings")
                            }
                            OutlinedButton(
                                onClick = { onNavigateTab(4) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = "View Actions")
                            }
                        }
                    }
                }
            }
        }

        item(key = "catalog_overview") {
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(all = 16.dp),
                ) {
                    Text(
                        text = "CATALOG COVERAGE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                    Text(
                        text = "${catalog.size} built-in best-practice rules registered across 11 engineering domains.",
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "Explore Rule Catalog")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(title: String, value: String, palette: AppTracePalette) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
    ) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
        )
        Text(
            text = title,
            fontSize = 10.sp,
            color = palette.onSurfaceVariant,
        )
    }
}

@Composable
private fun SeverityBadge(label: String, count: Int, color: androidx.compose.ui.graphics.Color, palette: AppTracePalette) {
    Surface(
        shape = RoundedCornerShape(size = 6.dp),
        color = color.copy(alpha = 0.15f),
    ) {
        Text(
            text = "$label: $count",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
