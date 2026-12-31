package com.apptrace.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonFeedStyleGroupCard
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.CommonRowBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

/**
 * Grouped card displaying all [MockRule]s sharing the same endpoint `pathPattern`,
 * styled with [CommonFeedStyleGroupCard] and flat Activity-style rows with Edit, Toggle,
 * and Delete controls.
 */
@Composable
fun MockRuleGroupCard(
    rules: List<MockRule>,
    palette: AppTracePalette,
    onEdit: (rule: MockRule) -> Unit,
    onToggle: (id: String) -> Unit,
    onDelete: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    highlightMatch: Boolean = false,
) {
    val firstRule = rules.firstOrNull() ?: return
    val endpoint = firstRule.pathPattern
    val endpointActiveCount = rules.count { it.enabled }
    val isHighlighted = (endpointActiveCount > 0) || highlightMatch
    var isExpanded by rememberSaveable(endpoint) { mutableStateOf(value = true) }

    val accentColor = when {
        endpointActiveCount > 0 -> palette.success
        highlightMatch -> palette.primary
        else -> palette.onSurfaceVariant
    }
    val headerBg = when {
        endpointActiveCount > 0 -> palette.success.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
        highlightMatch -> palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
        else -> palette.surfaceContainerLow
    }
    val borderColor = if (isHighlighted) {
        accentColor.copy(alpha = 0.4f)
    } else {
        palette.outlineVariant
    }
    val methodsSummary = rules.asSequence().map { it.method.trim() }.distinct().joinToString(separator = " · ")
    val countLabel = if (endpointActiveCount > 0) {
        stringResource(
            id = R.string.apptrace_mock_active_count,
            endpointActiveCount,
            rules.size,
        )
    } else {
        pluralStringResource(
            id = R.plurals.apptrace_mock_count,
            count = rules.size,
            rules.size,
        )
    }
    val secondaryLabel = if (highlightMatch) {
        stringResource(id = R.string.apptrace_badge_match)
    } else {
        null
    }

    CommonFeedStyleGroupCard(
        title = endpoint,
        subtitle = methodsSummary.ifBlank { null },
        countLabel = countLabel,
        secondaryLabel = secondaryLabel,
        accentColor = accentColor,
        headerBackground = headerBg,
        borderColor = borderColor,
        showIndicatorDot = endpointActiveCount > 0,
        isExpanded = isExpanded,
        onToggleExpanded = { isExpanded = !isExpanded },
        palette = palette,
        modifier = modifier,
    ) {
        rules.forEachIndexed { idx, rule ->
            val statusColor = if (!rule.enabled) {
                palette.onSurfaceVariant
            } else {
                when {
                    rule.statusCode in 200..299 -> palette.success
                    rule.statusCode in 400..499 -> palette.warning
                    rule.statusCode >= 500 -> palette.error
                    else -> palette.info
                }
            }
            val statusBg = if (!rule.enabled) {
                palette.surfaceContainer
            } else {
                when {
                    rule.statusCode in 200..299 -> palette.successSoft
                    rule.statusCode in 400..499 -> palette.warningSoft
                    rule.statusCode >= 500 -> palette.errorSoft
                    else -> palette.infoSoft
                }
            }
            val rowBg = if (rule.enabled) {
                palette.primary.copy(alpha = if (palette.isDark) 0.10f else 0.04f)
            } else {
                palette.surface
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = rowBg)
                    .drawWithContent {
                        drawContent()
                        if (rule.enabled) {
                            drawRect(
                                color = palette.primary,
                                topLeft = Offset.Zero,
                                size = Size(width = 2.dp.toPx(), height = size.height),
                            )
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CommonRowBadge(
                        label = rule.statusCode.toString(),
                        textColor = statusColor,
                        backgroundColor = statusBg,
                        showIndicatorDot = rule.enabled,
                        indicatorDotColor = palette.primary,
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Text(
                            text = "${rule.method} · ${stringResource(id = R.string.apptrace_mock_status_label, rule.statusCode)}",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = if (rule.enabled) FontWeight.Bold else FontWeight.Medium,
                            color = if (rule.enabled && rule.statusCode >= 400) statusColor else palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(id = R.string.apptrace_mock_delay_label, rule.delayMs),
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { onToggle(rule.id) },
                    )
                }

                AnimatedVisibility(visible = rule.enabled) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    ) {
                        CommonOutlinedButton(
                            text = stringResource(id = R.string.apptrace_action_edit),
                            icon = Icons.Rounded.Edit,
                            palette = palette,
                            onClick = { onEdit(rule) },
                            modifier = Modifier.weight(weight = 1f),
                        )
                        CommonOutlinedButton(
                            text = stringResource(id = R.string.apptrace_action_delete),
                            icon = Icons.Rounded.DeleteOutline,
                            tint = palette.error,
                            palette = palette,
                            onClick = { onDelete(rule.id) },
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }
                }
            }

            if (idx < rules.lastIndex) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                )
            }
        }
    }
}

private val previewMockRules = listOf(
    MockRule(
        id = "mock-1",
        method = "GET",
        pathPattern = "/v1/products/1",
        statusCode = 200,
        delayMs = 150L,
        responseBody = "{\"id\": 1}",
        enabled = true,
    ),
    MockRule(
        id = "mock-2",
        method = "POST",
        pathPattern = "/v1/products/1",
        statusCode = 500,
        delayMs = 0L,
        responseBody = "{\"error\": \"fail\"}",
        enabled = false,
    ),
)

@Preview(name = "MockRuleGroupCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun MockRuleGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleGroupCard(
            rules = previewMockRules,
            palette = LocalAppTracePalette.current,
            onEdit = {},
            onToggle = {},
            onDelete = {},
            highlightMatch = true,
        )
    }
}

@Preview(name = "MockRuleGroupCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun MockRuleGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleGroupCard(
            rules = previewMockRules,
            palette = LocalAppTracePalette.current,
            onEdit = {},
            onToggle = {},
            onDelete = {},
        )
    }
}
