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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.bestpractices.FileRecommendation
import com.apptrace.feature.inspector.mvi.InspectorIntent

@Composable
internal fun BestPracticesRecommendationsTab(
    recommendations: List<FileRecommendation>,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val filtered = remember(key1 = recommendations, key2 = searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) recommendations
        else recommendations.filter { r ->
            r.targetFilePath.containsIgnoreCase(q) ||
                r.suggestedClassName.containsIgnoreCase(q) ||
                r.detectedProblem.containsIgnoreCase(q) ||
                r.recommendedChange.containsIgnoreCase(q)
        }
    }

    if (filtered.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(all = 24.dp),
        ) {
            CommonEmptyState(
                icon = Icons.Rounded.CheckCircle,
                title = if (recommendations.isEmpty()) "No Recommendations" else "No Matching Actions",
                subtitle = if (recommendations.isEmpty()) "Run analysis to view file-level refactoring recommendations." else "Adjust search query.",
                palette = palette,
            )
        }
    } else {
        val listState = rememberLazyListState()
        CommonScrollJumpBox(listState = listState, palette = palette) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(all = 16.dp),
                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = palette.surface),
            ) {
                items(
                    items = filtered,
                    key = { rec -> rec.targetFilePath + rec.suggestedClassName + rec.detectedProblem },
                ) { rec ->
                    RecommendationCard(recommendation = rec, palette = palette, onIntent = onIntent)
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: FileRecommendation,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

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
                Surface(
                    shape = RoundedCornerShape(size = 4.dp),
                    color = palette.primary.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = recommendation.action.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                IconButton(
                    onClick = {
                        val text = buildString {
                            appendLine("Action: ${recommendation.action.label}")
                            appendLine("Target: ${recommendation.targetFilePath}")
                            appendLine("Suggested Class: ${recommendation.suggestedClassName}")
                            appendLine("Problem: ${recommendation.detectedProblem}")
                            appendLine("Change: ${recommendation.recommendedChange}")
                            appendLine("Rationale: ${recommendation.rationale}")
                        }
                        onIntent(InspectorIntent.CopyText(label = "Recommendation", text = text))
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Recommendation",
                        tint = palette.primary,
                    )
                }
            }

            Text(
                text = recommendation.suggestedClassName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
            )

            Text(
                text = "Target: ${recommendation.targetFilePath}",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = palette.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                Text(
                    text = "PROBLEM:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.error,
                )
                Text(
                    text = recommendation.detectedProblem,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                Text(
                    text = "PROPOSED ACTION:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.success,
                )
                Text(
                    text = recommendation.recommendedChange,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }

            Surface(
                shape = RoundedCornerShape(size = 4.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = dividerColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Rationale: ${recommendation.rationale}",
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(all = 8.dp),
                )
            }
        }
    }
}
