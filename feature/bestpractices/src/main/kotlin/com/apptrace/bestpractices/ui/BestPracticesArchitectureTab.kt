package com.apptrace.bestpractices.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.bestpractices.ArchitecturePattern
import com.apptrace.domain.bestpractices.BestPracticesAnalysisResult

@Composable
internal fun BestPracticesArchitectureTab(
    result: BestPracticesAnalysisResult?,
    palette: AppTracePalette,
) {
    if (result == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(all = 24.dp),
        ) {
            CommonEmptyState(
                icon = Icons.Rounded.Architecture,
                title = "No Architecture Report Data",
                subtitle = "Run codebase analysis on Dashboard to generate an Architecture & Pattern Health Report.",
                palette = palette,
            )
        }
    } else {
        val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
        val arch = result.architectureReport

        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            item(key = "primary_pattern_card") {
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
                                    text = "DETECTED PRIMARY ARCHITECTURE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = palette.primary,
                                )
                                Text(
                                    text = arch.primaryPattern.label,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.onSurface,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(size = 6.dp),
                                color = palette.primary.copy(alpha = 0.15f),
                            ) {
                                Text(
                                    text = "DETECTED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = arch.summary,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )

                        HorizontalDivider(thickness = 1.dp, color = dividerColor)

                        Text(
                            text = "Detected Patterns: ${arch.detectedPatterns.joinToString { it.label }}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "pattern_compliance_header") {
                Text(
                    text = "PATTERN COMPLIANCE MATRIX (MVI / MVVM / MVP)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                )
            }

            items(
                items = listOf(ArchitecturePattern.MVI, ArchitecturePattern.MVVM, ArchitecturePattern.MVP),
                key = { pattern -> pattern.name },
            ) { pattern ->
                val check = arch.patternComplianceMap[pattern]
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = pattern.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = if (check?.isCompliant == true) "COMPLIANT (${check.complianceScore}%)" else "NON-COMPLIANT (${check?.complianceScore ?: 0}%)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (check?.isCompliant == true) palette.success else palette.error,
                            )
                        }

                        Text(
                            text = pattern.description,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )

                        if (check != null) {
                            if (check.matchedElements.isNotEmpty()) {
                                Text(
                                    text = "✔ Matched: ${check.matchedElements.joinToString()}",
                                    fontSize = 11.sp,
                                    color = palette.success,
                                )
                            }
                            if (check.missingElements.isNotEmpty()) {
                                Text(
                                    text = "✖ Missing: ${check.missingElements.joinToString()}",
                                    fontSize = 11.sp,
                                    color = palette.warning,
                                )
                            }
                            if (check.violations.isNotEmpty()) {
                                Text(
                                    text = "⚠ Violations: ${check.violations.joinToString()}",
                                    fontSize = 11.sp,
                                    color = palette.error,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "needed_vs_redundant_card") {
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                            Text(
                                text = "WHAT IS NEEDED & RECOMMENDED",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.success,
                            )
                            arch.neededComponents.forEach { item ->
                                Text(
                                    text = "• $item",
                                    fontSize = 12.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = dividerColor)

                        Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                            Text(
                                text = "WHAT IS NOT NEEDED / REDUNDANT BOILERPLATE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.warning,
                            )
                            arch.redundantComponents.forEach { item ->
                                Text(
                                    text = "• $item",
                                    fontSize = 12.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }

                        if (arch.criticalFixesNeeded.isNotEmpty()) {
                            HorizontalDivider(thickness = 1.dp, color = dividerColor)
                            Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                                Text(
                                    text = "CRITICAL FIXES NEEDED",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.error,
                                )
                                arch.criticalFixesNeeded.forEach { fix ->
                                    Text(
                                        text = "• $fix",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
