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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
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
import com.apptrace.domain.bestpractices.BestPracticesAnalysisResult

@Composable
internal fun BestPracticesStabilityTab(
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
                icon = Icons.Rounded.CheckCircle,
                title = "No Stability Assessment Data",
                subtitle = "Run code analysis on the Dashboard to compute stability and maintainability scores.",
                palette = palette,
            )
        }
    } else {
        val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
        val stability = result.stabilityReport
        val variability = result.variabilityReport
        val maintainability = result.maintainabilityReport

        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            item(key = "stability_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceContainerLow),
                    shape = RoundedCornerShape(size = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.padding(all = 16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "STRUCTURAL STABILITY",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(size = 4.dp),
                                color = palette.success.copy(alpha = 0.15f),
                            ) {
                                Text(
                                    text = stability.stabilityRating,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.success,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Text(
                            text = "Score: ${stability.overallStabilityScore} / 100",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurface,
                        )

                        Text(
                            text = "Compose Stability Rating: ${stability.composeStabilityRating}",
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )

                        stability.evidence.forEach { ev ->
                            Text(
                                text = "• $ev",
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "maintainability_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceContainerLow),
                    shape = RoundedCornerShape(size = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.padding(all = 16.dp),
                    ) {
                        Text(
                            text = "MAINTAINABILITY & TECH DEBT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = "${maintainability.maintainabilityScore} / 100",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = "Maintainability Index",
                                    fontSize = 10.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Column {
                                Text(
                                    text = "${maintainability.technicalDebtHours} hrs",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.warning,
                                )
                                Text(
                                    text = "Tech Debt Remediation",
                                    fontSize = 10.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = dividerColor)

                        maintainability.evidence.forEach { ev ->
                            Text(
                                text = "• $ev",
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "variability_card") {
                Surface(
                    shape = RoundedCornerShape(size = 12.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(all = 16.dp),
                    ) {
                        Text(
                            text = "CHANGE VARIABILITY & GIT HISTORY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Text(
                            text = "Variability Level: ${variability.variabilityLevel}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Observation Window: ${variability.historyObservationWindow}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurfaceVariant,
                        )
                        Text(
                            text = variability.limitations,
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
