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
import com.apptrace.domain.bestpractices.BestPracticeFinding
import com.apptrace.domain.bestpractices.RuleSeverity
import com.apptrace.feature.inspector.mvi.InspectorIntent

@Composable
internal fun BestPracticesFindingsTab(
    findings: List<BestPracticeFinding>,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val filtered = remember(key1 = findings, key2 = searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) findings
        else findings.filter { f ->
            f.title.containsIgnoreCase(q) ||
                f.explanation.containsIgnoreCase(q) ||
                f.filePath.containsIgnoreCase(q) ||
                f.ruleId.containsIgnoreCase(q)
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
                title = if (findings.isEmpty()) "No Findings Reported" else "No Matching Findings",
                subtitle = if (findings.isEmpty()) "Run analysis to check code for best-practice violations." else "Try adjusting search query.",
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
                    key = { finding -> "${finding.id}_${finding.filePath.hashCode()}_${finding.startLine}" },
                ) { finding ->
                    FindingCard(finding = finding, palette = palette, onIntent = onIntent)
                }
            }
        }
    }
}

@Composable
private fun FindingCard(
    finding: BestPracticeFinding,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    Text(
                        text = finding.ruleId,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                    Text(
                        text = finding.severity.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (finding.severity) {
                            RuleSeverity.CRITICAL -> palette.error
                            RuleSeverity.HIGH -> palette.warning
                            else -> palette.onSurfaceVariant
                        },
                    )
                }
                IconButton(
                    onClick = {
                        val text = "${finding.ruleId}: ${finding.title}\nFile: ${finding.filePath}:${finding.startLine}\nEvidence: ${finding.evidence}"
                        onIntent(InspectorIntent.CopyText(label = finding.ruleId, text = text))
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Finding",
                        tint = palette.primary,
                    )
                }
            }

            Text(
                text = finding.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
            )

            Text(
                text = "${finding.filePath}${finding.startLine?.let { ":$it" }.orEmpty()}",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = palette.onSurfaceVariant,
            )

            Text(
                text = finding.explanation,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )

            if (finding.evidence.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(size = 4.dp),
                    color = palette.surface,
                    border = BorderStroke(width = 1.dp, color = dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = finding.evidence,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.onSurface,
                        modifier = Modifier.padding(all = 8.dp),
                    )
                }
            }
        }
    }
}
