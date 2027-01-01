package com.apptrace.core.ui.adaptive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette

/** Navigation item specification for adaptive navigation containers. */
data class AppTraceNavItemSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int? = null,
)

/**
 * Adaptive navigation container that automatically switches between:
 * - **Compact**: Bottom Navigation Bar
 * - **Medium**: Navigation Rail (vertical side bar)
 * - **Expanded / Large**: Persistent Sidebar (full label + icon list)
 */
@Composable
fun AdaptiveNavigation(
    items: List<AppTraceNavItemSpec>,
    selectedId: String,
    mode: AppTraceNavigationMode,
    palette: AppTracePalette,
    onSelect: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when (mode) {
        AppTraceNavigationMode.BOTTOM_BAR -> {
            Column(modifier = modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                ) {
                    content()
                }
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f))
                Row(
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surface)
                        .padding(vertical = 4.dp),
                ) {
                    items.forEach { item ->
                        val isSelected = item.id == selectedId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(weight = 1f)
                                .clickable { onSelect(item.id) }
                                .padding(vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isSelected) palette.primary else palette.onSurfaceVariant,
                                modifier = Modifier.size(size = 22.dp),
                            )
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) palette.primary else palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        AppTraceNavigationMode.NAVIGATION_RAIL -> {
            Row(modifier = modifier.fillMaxSize()) {
                NavigationRail(
                    header = header?.let { { it() } },
                    containerColor = palette.surface,
                    contentColor = palette.onSurface,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    items.forEach { item ->
                        val isSelected = item.id == selectedId
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { onSelect(item.id) },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) palette.primary else palette.onSurfaceVariant,
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    fontSize = 11.sp,
                                    color = if (isSelected) palette.primary else palette.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(weight = 1f),
                ) {
                    content()
                }
            }
        }
        AppTraceNavigationMode.PERSISTENT_SIDEBAR -> {
            Row(modifier = modifier.fillMaxSize()) {
                Surface(
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .width(width = 240.dp)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(all = 12.dp),
                    ) {
                        header?.invoke()
                        Spacer(modifier = Modifier.height(height = 12.dp))
                        items.forEach { item ->
                            val isSelected = item.id == selectedId
                            Surface(
                                shape = RoundedCornerShape(size = 8.dp),
                                color = if (isSelected) palette.primary.copy(alpha = 0.12f) else palette.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape = RoundedCornerShape(size = 8.dp))
                                    .clickable { onSelect(item.id) }
                                    .padding(vertical = 2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (isSelected) palette.primary else palette.onSurfaceVariant,
                                        modifier = Modifier.size(size = 20.dp),
                                    )
                                    Text(
                                        text = item.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) palette.primary else palette.onSurface,
                                        modifier = Modifier.weight(weight = 1f),
                                    )
                                    item.badgeCount?.let { count ->
                                        Surface(
                                            shape = RoundedCornerShape(size = 10.dp),
                                            color = palette.primaryTint,
                                        ) {
                                            Text(
                                                text = count.toString(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(weight = 1f),
                ) {
                    content()
                }
            }
        }
    }
}
