package com.apptrace.core.ui.common

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable expandable/collapsible group card delegating directly to [CommonFeedStyleGroupCard]
 * so every grouped section across the AppTrace SDK shares the Activity Feed design.
 */
@Composable
fun CommonExpandableGroupCard(
    title: String,
    countLabel: String,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null,
    subtitle: String? = null,
    accentColor: Color = palette.primary,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val headerBg = if (highlighted) {
        accentColor.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
    } else {
        palette.surfaceContainerLow
    }
    val borderColor = if (highlighted) {
        accentColor.copy(alpha = 0.4f)
    } else {
        palette.outlineVariant
    }

    CommonFeedStyleGroupCard(
        title = title,
        countLabel = countLabel,
        isExpanded = isExpanded,
        onToggleExpanded = onToggleExpanded,
        palette = palette,
        modifier = modifier,
        subtitle = subtitle,
        secondaryLabel = badgeLabel?.takeIf { it.isNotBlank() },
        accentColor = accentColor,
        headerBackground = headerBg,
        borderColor = borderColor,
        showIndicatorDot = highlighted,
        content = content,
    )
}

@Preview(name = "CommonExpandableGroupCard — Collapsed Light", showBackground = true, widthDp = 380)
@Composable
private fun CommonExpandableGroupCardCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        CommonExpandableGroupCard(
            title = "/v1/products/featured",
            badgeLabel = "GET",
            subtitle = "Latest: 200 OK • 142 ms",
            countLabel = "×4",
            isExpanded = false,
            onToggleExpanded = {},
            palette = palette,
        ) {}
    }
}

@Preview(name = "CommonExpandableGroupCard — Expanded Dark", showBackground = true, widthDp = 380)
@Composable
private fun CommonExpandableGroupCardExpandedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        CommonExpandableGroupCard(
            title = "NullPointerException",
            badgeLabel = "CRASH",
            subtitle = "CheckoutActivity",
            countLabel = "×3",
            isExpanded = true,
            highlighted = true,
            accentColor = palette.error,
            onToggleExpanded = {},
            palette = palette,
        ) {
            Text(
                text = "Grouped item 1",
                fontSize = 12.sp,
                color = palette.onSurface,
                modifier = Modifier.padding(all = 12.dp),
            )
        }
    }
}
