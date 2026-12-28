package com.apptrace.bestpractices.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.bestpractices.BestPracticeCategory
import com.apptrace.domain.bestpractices.RuleDefinition
import com.apptrace.feature.inspector.mvi.InspectorIntent

@Composable
internal fun BestPracticesCatalogTab(
    catalog: List<RuleDefinition>,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<BestPracticeCategory?>(value = null) }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    val filteredRules = remember(key1 = catalog, key2 = selectedCategory, key3 = searchQuery) {
        val q = searchQuery.trim()
        catalog.filter { rule ->
            val catOk = selectedCategory == null || rule.category == selectedCategory
            val queryOk = q.isEmpty() ||
                rule.id.containsIgnoreCase(q) ||
                rule.name.containsIgnoreCase(q) ||
                rule.description.containsIgnoreCase(q) ||
                rule.principle.containsIgnoreCase(q)
            catOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            item(key = "cat_all") {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(text = "All (${catalog.size})") },
                )
            }
            items(
                items = BestPracticeCategory.entries,
                key = { cat -> cat.name },
            ) { cat ->
                val count = catalog.count { it.category == cat }
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(text = "${cat.label} ($count)") },
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = dividerColor)

        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(
                items = filteredRules,
                key = { rule -> rule.id },
            ) { rule ->
                RuleCard(rule = rule, palette = palette)
            }
        }
    }
}

@Composable
private fun RuleCard(rule: RuleDefinition, palette: AppTracePalette) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = rule.id,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                )
                Text(
                    text = rule.severity.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (rule.severity) {
                        com.apptrace.domain.bestpractices.RuleSeverity.CRITICAL -> palette.error
                        com.apptrace.domain.bestpractices.RuleSeverity.HIGH -> palette.warning
                        else -> palette.onSurfaceVariant
                    },
                )
            }

            Text(
                text = rule.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )

            Text(
                text = rule.description,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Text(
                    text = "Method: ${rule.detectionMethod.label}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                )
            }
        }
    }
}
