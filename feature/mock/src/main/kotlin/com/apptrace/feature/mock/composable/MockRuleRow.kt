package com.apptrace.feature.mock.composable

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonRowBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.mock.ui.formatMockRuleRowTitle

/**
 * Edge-to-edge flat mock rule row matching the Activity Feed row style:
 * status badge, active left accent bar, title, metadata line, toggle switch, and bottom divider.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MockRuleRow(
    rule: MockRule,
    isSelected: Boolean,
    showGroupHeader: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleEnabled: (enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showBottomDivider: Boolean = true,
) {
    val statusColor = if (!rule.enabled) {
        palette.onSurfaceVariant
    } else {
        when {
            rule.statusCode in 200..299 -> palette.success
            rule.statusCode in 400..499 -> palette.warning
            rule.statusCode >= 500 -> palette.error
            else -> palette.onSurfaceVariant
        }
    }
    val statusBg = if (!rule.enabled) {
        palette.surfaceContainer
    } else {
        when {
            rule.statusCode in 200..299 -> palette.successSoft
            rule.statusCode in 400..499 -> palette.warningSoft
            rule.statusCode >= 500 -> palette.errorSoft
            else -> palette.surfaceContainer
        }
    }
    val titleColor = if (rule.enabled && rule.statusCode >= 400) {
        statusColor
    } else {
        palette.onSurface
    }
    val rowBackground = when {
        isSelected -> palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
        rule.enabled -> palette.primary.copy(alpha = if (palette.isDark) 0.10f else 0.04f)
        else -> palette.surface
    }
    val stateLabel = stringResource(
        id = if (rule.enabled) R.string.apptrace_active else R.string.apptrace_paused,
    )
    val baseMetaText = stringResource(
        id = R.string.apptrace_mock_row_meta,
        rule.delayMs,
        AppTraceFormat.bytes(size = rule.responseBody.length.toLong()),
        stateLabel,
    )
    val multipartSuffix = if (rule.hasMultipartCriteria) {
        " ${stringResource(id = R.string.apptrace_mock_multipart_meta_suffix)}"
    } else {
        ""
    }
    val base64Suffix = if (rule.responseBodyBase64) {
        " ${stringResource(id = R.string.apptrace_mock_base64_meta_suffix)}"
    } else {
        ""
    }
    val metaText = baseMetaText + multipartSuffix + base64Suffix
    val activeBarColor = palette.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = rowBackground)
            .drawWithContent {
                drawContent()
                if (rule.enabled) {
                    drawRect(
                        color = activeBarColor,
                        topLeft = Offset.Zero,
                        size = Size(width = 2.dp.toPx(), height = size.height),
                    )
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    text = formatMockRuleRowTitle(
                        method = rule.method,
                        pathPattern = rule.pathPattern,
                        showGroupHeader = showGroupHeader,
                    ),
                    color = titleColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (rule.enabled) FontWeight.Bold else FontWeight.Medium,
                    maxLines = if (showGroupHeader) 1 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metaText,
                    color = palette.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Switch(
                checked = rule.enabled,
                onCheckedChange = onToggleEnabled,
            )
        }
        if (showBottomDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}

@Preview(name = "MockRuleRow — Active Light", showBackground = true, widthDp = 390)
@Composable
private fun MockRuleRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleRow(
            rule = MockRule(
                id = "m1",
                method = "GET",
                pathPattern = "/api/v1/products",
                statusCode = 200,
                delayMs = 150L,
                responseBody = """{"items":[]}""",
                enabled = true,
            ),
            isSelected = false,
            showGroupHeader = false,
            palette = LocalAppTracePalette.current,
            onClick = {},
            onLongClick = {},
            onToggleEnabled = {},
        )
    }
}

@Preview(name = "MockRuleRow — Paused Error Dark", showBackground = true, widthDp = 390)
@Composable
private fun MockRuleRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleRow(
            rule = MockRule(
                id = "m2",
                method = "POST",
                pathPattern = "/api/v1/checkout",
                statusCode = 500,
                delayMs = 0L,
                responseBody = """{"error":"timeout"}""",
                enabled = false,
            ),
            isSelected = false,
            showGroupHeader = true,
            palette = LocalAppTracePalette.current,
            onClick = {},
            onLongClick = {},
            onToggleEnabled = {},
        )
    }
}
