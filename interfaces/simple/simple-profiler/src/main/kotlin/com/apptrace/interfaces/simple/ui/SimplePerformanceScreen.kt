package com.apptrace.interfaces.simple.ui

import android.os.Debug
import android.view.Choreographer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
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
import com.apptrace.interfaces.simple.composable.SimpleMetricTile
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.profiler.ProfilerCollector
import com.apptrace.profiler.ProfilerLiveMetrics
import java.util.UUID
import kotlinx.coroutines.delay

/**
 * Calm Performance monitor matching Stitch AppTrace Simple "Performance",
 * wired to live [ProfilerCollector] metrics.
 */
@Composable
fun SimplePerformanceScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics by ProfilerCollector.live.collectAsState()

    DisposableEffect(key1 = Unit) {
        val visitId = "simple_perf_${UUID.randomUUID()}"
        ProfilerCollector.startVisit(visitId = visitId)
        val choreographer = Choreographer.getInstance()
        var lastFrameNanos = 0L
        var frameCount = 0
        var windowStartNanos = 0L
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastFrameNanos != 0L) {
                    ProfilerCollector.onFrame((frameTimeNanos - lastFrameNanos) / 1_000_000L)
                }
                lastFrameNanos = frameTimeNanos
                if (windowStartNanos == 0L) windowStartNanos = frameTimeNanos
                frameCount += 1
                if (frameTimeNanos - windowStartNanos >= 1_000_000_000L) {
                    ProfilerCollector.updateFps(fps = frameCount)
                    frameCount = 0
                    windowStartNanos = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose {
            choreographer.removeFrameCallback(callback)
            ProfilerCollector.finishVisit(visitId = visitId)
        }
    }

    LaunchedEffect(key1 = Unit) {
        while (true) {
            val runtime = Runtime.getRuntime()
            ProfilerCollector.sampleMemory(
                jvmUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L),
                jvmMaxMb = runtime.maxMemory() / (1024L * 1024L),
                nativeHeapMb = Debug.getNativeHeapAllocatedSize() / (1024L * 1024L),
                threadCount = Thread.activeCount(),
            )
            delay(timeMillis = 1_000L)
        }
    }

    SimplePerformanceContent(
        metrics = metrics,
        palette = palette,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun SimplePerformanceContent(
    metrics: ProfilerLiveMetrics,
    palette: AppTracePalette,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    val totalMemMb = metrics.jvmUsedMb + metrics.nativeHeapMb
    val fpsColor = when {
        metrics.fps == 0 -> palette.onSurfaceVariant
        metrics.fps >= 55 -> palette.success
        metrics.fps >= 40 -> palette.warning
        else -> palette.error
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
                    text = stringResource(id = R.string.apptrace_simple_perf_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
            }
            Surface(shape = CircleShape, color = palette.successSoft) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(size = 8.dp)
                            .clip(shape = CircleShape)
                            .background(color = palette.success),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_live_title),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.success,
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SimpleMetricTile(
                    label = stringResource(id = R.string.apptrace_simple_perf_frame_rate),
                    value = metrics.fps.toString(),
                    unit = "fps",
                    accentColor = fpsColor,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
                SimpleMetricTile(
                    label = stringResource(id = R.string.apptrace_simple_perf_memory),
                    value = totalMemMb.toString(),
                    unit = "MB",
                    accentColor = palette.primary,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
                SimpleMetricTile(
                    label = stringResource(id = R.string.apptrace_simple_perf_threads),
                    value = metrics.threadCount.toString(),
                    unit = "active",
                    accentColor = palette.onSurface,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )
            }

            Text(
                text = stringResource(id = R.string.apptrace_simple_perf_recent_spikes),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )

            PerfDetailCard(
                badge = stringResource(id = R.string.apptrace_simple_perf_jank_badge),
                badgeBg = if (metrics.slowFrames > 0) palette.warningSoft else palette.successSoft,
                badgeFg = if (metrics.slowFrames > 0) palette.warning else palette.success,
                description = stringResource(
                    id = R.string.apptrace_simple_perf_dropped_desc,
                    metrics.slowFrames,
                    metrics.totalFrames,
                ),
                palette = palette,
            )
            PerfDetailCard(
                badge = stringResource(id = R.string.apptrace_simple_perf_heap_badge),
                badgeBg = palette.primaryTint,
                badgeFg = palette.onPrimaryTint,
                description = stringResource(
                    id = R.string.apptrace_simple_perf_heap_desc,
                    metrics.jvmUsedMb,
                    metrics.jvmMaxMb,
                    metrics.nativeHeapMb,
                ),
                palette = palette,
            )
            PerfDetailCard(
                badge = stringResource(id = R.string.apptrace_simple_perf_frames_badge),
                badgeBg = palette.surfaceContainer,
                badgeFg = palette.onSurfaceVariant,
                description = stringResource(
                    id = R.string.apptrace_simple_perf_threads_desc,
                    metrics.threadCount,
                ),
                palette = palette,
            )

            Spacer(modifier = Modifier.height(height = 20.dp))
        }
    }
}

@Composable
private fun PerfDetailCard(
    badge: String,
    badgeBg: androidx.compose.ui.graphics.Color,
    badgeFg: androidx.compose.ui.graphics.Color,
    description: String,
    palette: AppTracePalette,
) {
    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
        ) {
            Surface(shape = CircleShape, color = badgeBg) {
                Text(
                    text = badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Text(
                text = description,
                fontSize = 14.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = palette.onSurface,
            )
        }
    }
}

@Preview(name = "SimplePerformanceContent — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimplePerformanceContentLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimplePerformanceContent(
            metrics = ProfilerLiveMetrics(
                fps = 60,
                slowFrames = 2,
                totalFrames = 240,
                jankyFrames = 2,
                jvmUsedMb = 74,
                jvmMaxMb = 256,
                nativeHeapMb = 42,
                threadCount = 38,
            ),
            palette = LocalAppTracePalette.current,
            onBack = {},
        )
    }
}

@Preview(name = "SimplePerformanceContent — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimplePerformanceContentDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimplePerformanceContent(
            metrics = ProfilerLiveMetrics(
                fps = 52,
                slowFrames = 6,
                totalFrames = 180,
                jankyFrames = 6,
                jvmUsedMb = 96,
                jvmMaxMb = 256,
                nativeHeapMb = 58,
                threadCount = 44,
            ),
            palette = LocalAppTracePalette.current,
            onBack = {},
        )
    }
}
