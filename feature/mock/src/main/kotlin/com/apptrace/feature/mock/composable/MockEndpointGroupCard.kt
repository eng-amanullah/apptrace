package com.apptrace.feature.mock.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonFeedStyleGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

/**
 * Edge-to-edge expandable endpoint group for saved mock rules styled identically to Activity Feed's group card.
 */
@Composable
internal fun MockEndpointGroupCard(
    endpointPath: String,
    rules: List<MockRule>,
    isExpanded: Boolean,
    selectedRuleIds: Set<String>,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onRuleClick: (rule: MockRule) -> Unit,
    onRuleLongClick: (rule: MockRule) -> Unit,
    onRuleToggleEnabled: (rule: MockRule, enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCount = rules.count { it.enabled }
    val hasActiveRule = activeCount > 0
    val accentColor = if (hasActiveRule) palette.primary else palette.onSurfaceVariant
    val headerBg = if (hasActiveRule) {
        palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
    } else {
        palette.surfaceContainerLow
    }
    val borderColor = if (hasActiveRule) {
        palette.primary.copy(alpha = 0.4f)
    } else {
        palette.outlineVariant
    }
    val countLabel = if (hasActiveRule) {
        stringResource(id = R.string.apptrace_mock_group_rules_active, activeCount, rules.size)
    } else {
        stringResource(id = R.string.apptrace_mock_group_rules, rules.size)
    }
    val secondaryLabel = stringResource(
        id = if (hasActiveRule) R.string.apptrace_mock_badge_active else R.string.apptrace_mock_badge_paused,
    )
    val methodsSummary = rules.map { it.method.trim() }.distinct().joinToString(separator = " · ")

    CommonFeedStyleGroupCard(
        title = endpointPath,
        subtitle = methodsSummary.ifBlank { null },
        countLabel = countLabel,
        secondaryLabel = secondaryLabel,
        accentColor = accentColor,
        headerBackground = headerBg,
        borderColor = borderColor,
        showIndicatorDot = hasActiveRule,
        isExpanded = isExpanded,
        onToggleExpanded = onToggleExpanded,
        toggleContentDescription = stringResource(
            id = if (isExpanded) {
                R.string.apptrace_mock_collapse_group
            } else {
                R.string.apptrace_mock_expand_group
            },
        ),
        palette = palette,
        modifier = modifier,
    ) {
        rules.forEachIndexed { index, rule ->
            MockRuleRow(
                rule = rule,
                isSelected = rule.id in selectedRuleIds,
                showGroupHeader = true,
                palette = palette,
                showBottomDivider = index < rules.lastIndex,
                onClick = { onRuleClick(rule) },
                onLongClick = { onRuleLongClick(rule) },
                onToggleEnabled = { wantEnabled -> onRuleToggleEnabled(rule, wantEnabled) },
            )
        }
    }
}

private val previewGroupRules = listOf(
    MockRule(
        id = "g1",
        method = "GET",
        pathPattern = "/api/v1/products",
        statusCode = 200,
        delayMs = 120L,
        responseBody = """{"items":[]}""",
        enabled = true,
    ),
    MockRule(
        id = "g2",
        method = "GET",
        pathPattern = "/api/v1/products",
        statusCode = 500,
        delayMs = 0L,
        responseBody = """{"error":"server"}""",
        enabled = false,
    ),
)

@Preview(name = "MockEndpointGroupCard — Expanded Light", showBackground = true, widthDp = 390)
@Composable
private fun MockEndpointGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockEndpointGroupCard(
            endpointPath = "/api/v1/products",
            rules = previewGroupRules,
            isExpanded = true,
            selectedRuleIds = emptySet(),
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onRuleClick = {},
            onRuleLongClick = {},
            onRuleToggleEnabled = { _, _ -> },
        )
    }
}

@Preview(name = "MockEndpointGroupCard — Collapsed Dark", showBackground = true, widthDp = 390)
@Composable
private fun MockEndpointGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockEndpointGroupCard(
            endpointPath = "/api/v1/products",
            rules = previewGroupRules,
            isExpanded = false,
            selectedRuleIds = emptySet(),
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onRuleClick = {},
            onRuleLongClick = {},
            onRuleToggleEnabled = { _, _ -> },
        )
    }
}
