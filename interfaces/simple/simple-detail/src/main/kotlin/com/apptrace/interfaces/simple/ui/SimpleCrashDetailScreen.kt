package com.apptrace.interfaces.simple.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleSegmentedControl
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData

private const val CRASH_TAB_STACK = 0
private const val CRASH_TAB_THREADS = 1

/**
 * Calm Crash / ANR / Event detail screen matching Stitch AppTrace Simple "Crash Detail".
 */
@Composable
fun SimpleCrashDetailScreen(
    event: TraceEvent,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onCopyTrace: (String) -> Unit,
    modifier: Modifier = Modifier,
    onShareTrace: (subject: String, text: String) -> Unit = { _, text -> onCopyTrace(text) },
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    var selectedTab by rememberSaveable(key = event.id) {
        mutableIntStateOf(value = CRASH_TAB_STACK)
    }

    val lines = remember(key1 = event.details) {
        event.details
            .orEmpty()
            .lineSequence()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .toList()
    }
    val appFrames = remember(key1 = lines) {
        lines.filter { SimpleFormatters.isAppStackFrame(line = it) }
    }
    val systemFrames = remember(key1 = lines) {
        lines.filterNot { SimpleFormatters.isAppStackFrame(line = it) }
    }
    val threads = remember(key1 = event.id) {
        runCatching {
            Thread.getAllStackTraces().entries
                .asSequence()
                .sortedBy { (thread) -> thread.name != "main" }
                .take(n = 20)
                .map { (thread, stack) ->
                    Triple(
                        thread.name,
                        (thread.state == Thread.State.BLOCKED) || (thread.state == Thread.State.RUNNABLE),
                        stack.firstOrNull()?.toString().orEmpty(),
                    )
                }
                .toList()
        }.getOrDefault(defaultValue = emptyList())
    }

    val (badgeLabel, badgeBg, badgeFg) = when (event.type) {
        TraceEventType.CRASH -> Triple(
            stringResource(id = R.string.apptrace_simple_crash_fatal),
            palette.secondarySoft,
            palette.secondary,
        )

        TraceEventType.ANR -> Triple(
            stringResource(id = R.string.apptrace_simple_crash_anr),
            palette.warningSoft,
            palette.warning,
        )

        TraceEventType.EVENT -> Triple(
            event.meta.ifBlank { stringResource(id = R.string.apptrace_simple_crash_event) },
            palette.primaryTint,
            palette.onPrimaryTint,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            SimpleCircularIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(id = R.string.apptrace_simple_detail_back_cd),
                palette = palette,
                onClick = onBack,
            )
            Text(
                text = badgeLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
            )
            SimpleCircularIconButton(
                icon = Icons.Rounded.Share,
                contentDescription = stringResource(id = R.string.apptrace_simple_detail_share_cd),
                palette = palette,
                onClick = {
                    onShareTrace(
                        event.title,
                        "${event.title}\n${event.subtitle}\n${event.details}",
                    )
                },
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            // Hero Card
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 20.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(shape = CircleShape, color = badgeBg) {
                            Text(
                                text = badgeLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                        if (event.subtitle.isNotBlank()) {
                            Text(
                                text = event.subtitle,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = event.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurface,
                    )

                    if (lines.isNotEmpty()) {
                        Text(
                            text = lines.first(),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }

                    Surface(
                        onClick = { onCopyTrace("${event.title}\n${event.subtitle}\n${event.details}") },
                        shape = CircleShape,
                        color = palette.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = palette.onPrimary,
                                modifier = Modifier.size(size = 16.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_crash_copy_trace),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onPrimary,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }

            // Tab Switcher
            SimpleSegmentedControl(
                options = listOf(
                    CRASH_TAB_STACK to stringResource(id = R.string.apptrace_simple_crash_tab_stack),
                    CRASH_TAB_THREADS to stringResource(
                        id = R.string.apptrace_simple_crash_tab_threads,
                        threads.size,
                    ),
                ),
                selected = selectedTab,
                palette = palette,
                usePrimaryActive = false,
                onSelect = { selectedTab = it },
            )

            if (selectedTab == CRASH_TAB_STACK) {
                if (lines.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(size = 20.dp),
                        color = palette.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_simple_crash_no_trace),
                            fontSize = 14.sp,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(all = 20.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(size = 20.dp),
                        color = palette.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(all = 16.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_simple_crash_tab_stack),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = "Android ${Build.VERSION.RELEASE} · ${Build.MODEL}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (appFrames.isNotEmpty()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape = RoundedCornerShape(size = 14.dp))
                                        .background(color = palette.primaryTint)
                                        .padding(all = 12.dp),
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.apptrace_simple_crash_your_app),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onPrimaryTint,
                                    )
                                    appFrames.forEach { frame ->
                                        Text(
                                            text = frame,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.onPrimaryTint,
                                        )
                                    }
                                }
                            }
                            if (systemFrames.isNotEmpty()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape = RoundedCornerShape(size = 14.dp))
                                        .background(color = palette.surfaceContainerLow)
                                        .padding(all = 12.dp),
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.apptrace_simple_crash_system_frames),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onSurfaceVariant,
                                    )
                                    systemFrames.forEach { frame ->
                                        Text(
                                            text = frame,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                threads.forEach { (name, active, topFrame) ->
                    Surface(
                        shape = RoundedCornerShape(size = 20.dp),
                        color = palette.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(all = 16.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(weight = 1f),
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (active) palette.errorSoft else palette.surfaceContainer,
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = if (active) {
                                                R.string.apptrace_simple_crash_thread_error
                                            } else {
                                                R.string.apptrace_simple_crash_thread_idle
                                            },
                                        ),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) palette.onErrorSoft else palette.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (topFrame.isNotBlank()) {
                                Text(
                                    text = topFrame,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(height = 20.dp))
        }
    }
}

@Preview(name = "SimpleCrashDetailScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleCrashDetailScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleCrashDetailScreen(
            event = SimplePreviewData.crashEvent.copy(
                details = "NullPointerException: getPrice() on null object\nat com.shop.cart.CartFragment.calculateTotal(CartFragment.kt:142)\nat android.view.View.performClick(View.java:7506)",
            ),
            palette = LocalAppTracePalette.current,
            onBack = {},
            onCopyTrace = {},
        )
    }
}

@Preview(name = "SimpleCrashDetailScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleCrashDetailScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleCrashDetailScreen(
            event = SimplePreviewData.crashEvent.copy(
                details = "NullPointerException: getPrice() on null object\nat com.shop.cart.CartFragment.calculateTotal(CartFragment.kt:142)\nat android.view.View.performClick(View.java:7506)",
            ),
            palette = LocalAppTracePalette.current,
            onBack = {},
            onCopyTrace = {},
        )
    }
}
