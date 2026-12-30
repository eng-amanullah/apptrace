package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleLeakRowCard
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.leaks.utils.LeakReport
import com.apptrace.leaks.utils.LeakWatcher

/**
 * Calm Memory Leaks viewer matching Stitch AppTrace Simple "Memory leaks", wired to [LeakWatcher].
 */
@Composable
fun SimpleLeaksScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val leaks by LeakWatcher.leaks.collectAsState()
    val watchingCount by LeakWatcher.watchingCount.collectAsState()

    SimpleLeaksContent(
        leaks = leaks,
        watchingCount = watchingCount,
        palette = palette,
        onBack = onBack,
        onRefresh = { LeakWatcher.checkNow(forceCheckAll = true) },
        modifier = modifier,
    )
}

@Composable
fun SimpleLeaksContent(
    leaks: List<LeakReport>,
    watchingCount: Int,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    val expandedMap = remember { mutableStateMapOf<Long, Boolean>() }
    val totalRetainedMb = remember(key1 = leaks) { leaks.sumOf { it.heapUsedMb } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            ) {
                SimpleCircularIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(id = R.string.apptrace_simple_detail_back_cd),
                    palette = palette,
                    onClick = onBack,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_simple_leaks_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
            }
            SimpleCircularIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(id = R.string.apptrace_simple_leaks_refresh_cd),
                palette = palette,
                onClick = onRefresh,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            item(key = "leaks_summary") {
                val hasLeaks = leaks.isNotEmpty()
                Surface(
                    shape = RoundedCornerShape(size = 20.dp),
                    color = if (hasLeaks) palette.secondarySoft else palette.successSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 18.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(size = 44.dp)
                                .clip(shape = CircleShape)
                                .background(
                                    color = palette.surfaceContainerLowest.copy(alpha = 0.7f),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = if (hasLeaks) palette.secondary else palette.success,
                                modifier = Modifier.size(size = 22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(weight = 1f)) {
                            Text(
                                text = if (hasLeaks) {
                                    stringResource(id = R.string.apptrace_simple_leaks_summary_found, leaks.size)
                                } else {
                                    stringResource(id = R.string.apptrace_simple_leaks_summary_clean)
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasLeaks) palette.secondary else palette.success,
                            )
                            Text(
                                text = if (hasLeaks) {
                                    stringResource(id = R.string.apptrace_simple_leaks_summary_mb, totalRetainedMb)
                                } else {
                                    stringResource(id = R.string.apptrace_simple_leaks_summary_watching, watchingCount)
                                },
                                fontSize = 13.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(items = leaks, key = { it.id }) { report ->
                val expanded = expandedMap[report.id] == true
                SimpleLeakRowCard(
                    report = report,
                    expanded = expanded,
                    palette = palette,
                    onToggleExpand = { expandedMap[report.id] = !expanded },
                )
            }
        }
    }
}

private val previewLeaks = listOf(
    LeakReport(1L, "com.shop.CheckoutActivity", "Destroyed Activity still strongly referenced.", 4_200L, 0L, 68L),
    LeakReport(2L, "com.shop.CartActivity", "Destroyed Activity still strongly referenced.", 2_100L, 0L, 42L),
)

@Preview(name = "SimpleLeaksContent — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleLeaksContentLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLeaksContent(
            leaks = previewLeaks,
            watchingCount = 3,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onRefresh = {},
        )
    }
}

@Preview(name = "SimpleLeaksContent — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleLeaksContentDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLeaksContent(
            leaks = emptyList(),
            watchingCount = 2,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onRefresh = {},
        )
    }
}
