package com.apptrace.core.ui.common

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

data class CommonTabItem(
    val label: String,
    val count: Int? = null,
    val enabled: Boolean = true,
)

/**
 * Shared tab bar used across AppTrace:
 * Dynamically sizes tab items to fit their content (`widthIn(min = minTabWidth)`).
 * Expands evenly across the bar when tabs fit, and scrolls horizontally when labels overflow.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun CommonTabBar(
    tabs: List<CommonTabItem>,
    selectedIndex: Int,
    palette: AppTracePalette,
    onTabSelected: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val safeSelected = selectedIndex.coerceIn(0, tabs.lastIndex)

    DisableSelection {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .background(color = palette.surface),
        ) {
            val minTabWidth: Dp = if (tabs.size <= 2) {
                maxWidth / tabs.size
            } else {
                (maxWidth / tabs.size).coerceAtLeast(minimumValue = 72.dp)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                if (tabs.size <= 2) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { index, item ->
                            CommonTabCell(
                                item = item,
                                selected = index == safeSelected,
                                palette = palette,
                                minWidth = minTabWidth,
                                modifier = Modifier.weight(weight = 1f),
                                onClick = { onTabSelected(index) },
                            )
                        }
                    }
                } else {
                    val listState = rememberLazyListState()
                    var previousSelected by remember { mutableIntStateOf(value = safeSelected) }
                    LaunchedEffect(key1 = safeSelected) {
                        val target = when {
                            safeSelected == 0 -> 0
                            safeSelected < previousSelected -> (safeSelected - 1).coerceAtLeast(0)
                            else -> safeSelected
                        }.coerceIn(0, tabs.lastIndex)
                        previousSelected = safeSelected
                        listState.animateScrollToItem(index = target)
                    }

                    LazyRow(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        itemsIndexed(items = tabs) { index, item ->
                            CommonTabCell(
                                item = item,
                                selected = index == safeSelected,
                                palette = palette,
                                minWidth = minTabWidth,
                                onClick = { onTabSelected(index) },
                            )
                        }
                    }
                }
                HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun CommonTabCell(
    item: CommonTabItem,
    selected: Boolean,
    palette: AppTracePalette,
    minWidth: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val indicatorColor = palette.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .widthIn(min = minWidth)
            .clickable(enabled = item.enabled, onClick = onClick)
            .drawBehind {
                if (selected) {
                    val indicatorHeight = 2.dp.toPx()
                    drawRect(
                        color = indicatorColor,
                        topLeft = Offset(x = 0f, y = size.height - indicatorHeight),
                        size = Size(width = size.width, height = indicatorHeight),
                    )
                }
            },
    ) {
        val textColor = when {
            !item.enabled -> palette.onSurfaceVariant.copy(alpha = 0.38f)
            selected -> palette.primary
            else -> palette.onSurfaceVariant
        }
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
        ) {
            Text(
                text = item.label,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.count != null) {
                Text(
                    text = " (${item.count})",
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview(name = "CommonTabBar — 2 Tabs", showBackground = true, widthDp = 390)
@Composable
private fun CommonTabBarTwoPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonTabBar(
            tabs = listOf(
                CommonTabItem(label = "Local DB (4)"),
                CommonTabItem(label = "Preference (2)"),
            ),
            selectedIndex = 0,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}

@Preview(name = "CommonTabBar — 5 Tabs Dark", showBackground = true, widthDp = 390)
@Composable
private fun CommonTabBarFiveDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonTabBar(
            tabs = listOf(
                CommonTabItem(label = "All", count = 12),
                CommonTabItem(label = "HTTP", count = 9),
                CommonTabItem(label = "Crashes", count = 1),
                CommonTabItem(label = "ANR", count = 1),
                CommonTabItem(label = "Events", count = 1),
            ),
            selectedIndex = 1,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}
