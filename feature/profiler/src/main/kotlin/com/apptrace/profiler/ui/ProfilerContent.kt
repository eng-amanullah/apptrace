package com.apptrace.profiler.ui

import android.os.Debug
import android.view.Choreographer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.profiler.composable.ProfilerMetricCard
import com.apptrace.profiler.ProfilerCollector
import com.apptrace.feature.inspector.composable.DeviceStudioVisitHistorySection
import com.apptrace.feature.inspector.devtools.DeviceStudioVisitManager
import kotlinx.coroutines.delay


@Composable
fun ProfilerScreen(palette: AppTracePalette) {
    val metrics by ProfilerCollector.live.collectAsState()
    DisposableEffect(Unit) {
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
                val elapsedNs = frameTimeNanos - windowStartNanos
                if (elapsedNs >= 1_000_000_000L) {
                    ProfilerCollector.updateFps(frameCount)
                    frameCount = 0
                    windowStartNanos = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose { choreographer.removeFrameCallback(callback) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val runtime = Runtime.getRuntime()
            ProfilerCollector.sampleMemory(
                jvmUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L),
                jvmMaxMb = runtime.maxMemory() / (1024L * 1024L),
                nativeHeapMb = Debug.getNativeHeapAllocatedSize() / (1024L * 1024L),
                threadCount = Thread.activeCount(),
            )
            delay(1_000L)
        }
    }
    ProfilerContent(
        fps = metrics.fps,
        droppedFrames = metrics.slowFrames,
        jvmUsedMb = metrics.jvmUsedMb,
        jvmMaxMb = metrics.jvmMaxMb,
        nativeHeapMb = metrics.nativeHeapMb,
        threadCount = metrics.threadCount,
        totalFrames = metrics.totalFrames,
        palette = palette,
        onResetJank = ProfilerCollector::resetJankCounter,
    )
}

@Composable
fun ProfilerContent(
    fps: Int,
    droppedFrames: Int,
    jvmUsedMb: Long,
    jvmMaxMb: Long,
    nativeHeapMb: Long,
    threadCount: Int,
    palette: AppTracePalette,
    totalFrames: Long = 0L,
    onResetJank: () -> Unit,
) {
    val history by ProfilerCollector.history.collectAsState()
    val activeVisit = DeviceStudioVisitManager.active("profiler")
    val visitDetails = buildMap<String, List<String>> {
        activeVisit?.let { put(it.visitId, listOf("${totalFrames} frames", "${droppedFrames} slow frames")) }
        history.forEach { visit ->
            put(
                visit.visitId,
                listOf(
                    "${visit.totalFrames} frames",
                    "${visit.jankyFrames} janky (${visit.jankPercent?.let { "%.1f".format(it) } ?: "unavailable"}%)",
                    "Average memory: ${visit.averageMemoryMb?.let { "$it MB" } ?: "unavailable"}",
                    "Peak memory: ${visit.peakMemoryMb?.let { "$it MB" } ?: "unavailable"}",
                    "CPU: unavailable",
                ),
            )
        }
    }
    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "profiler_visit_history") {
            DeviceStudioVisitHistorySection(
                toolKey = "profiler",
                palette = palette,
                detailsByVisitId = visitDetails,
            )
        }
        item(key = "profiler_metrics") {
            Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
                ProfilerMetricCard(
                    label = "Frame Count",
                    value = totalFrames.toString(),
                    subtitle = "Frames collected during this visit",
                    valueColor = palette.onSurface,
                    palette = palette,
                )
                ProfilerMetricCard(
                    label = "Frame Rate",
                    value = "$fps FPS",
                    subtitle = "$droppedFrames slow frames (>20 ms) this session",
                    valueColor = when {
                        fps >= 50 -> palette.success
                        fps >= 30 -> palette.warning
                        else -> palette.error
                    },
                    palette = palette,
                )
                ProfilerMetricCard(
                    label = "JVM Heap Memory",
                    value = "$jvmUsedMb MB / $jvmMaxMb MB",
                    subtitle = "Managed Kotlin/Java allocations",
                    valueColor = palette.primary,
                    palette = palette,
                )
                ProfilerMetricCard(
                    label = "Native Heap Memory",
                    value = "$nativeHeapMb MB",
                    subtitle = "Bitmaps, graphics, and NDK allocations",
                    valueColor = palette.onSurface,
                    palette = palette,
                )
                ProfilerMetricCard(
                    label = "Active Threads",
                    value = "$threadCount threads",
                    subtitle = "Live threads inside this app process",
                    valueColor = palette.onSurface,
                    palette = palette,
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                )
                TextButton(
                    onClick = onResetJank,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Reset Jank Counter",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }
}

@Preview(name = "ProfilerContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ProfilerContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ProfilerContent(
            fps = 60,
            droppedFrames = 2,
            jvmUsedMb = 114L,
            jvmMaxMb = 512L,
            nativeHeapMb = 68L,
            threadCount = 24,
            palette = LocalAppTracePalette.current,
            onResetJank = {},
        )
    }
}

@Preview(name = "ProfilerContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ProfilerContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ProfilerContent(
            fps = 42,
            droppedFrames = 14,
            jvmUsedMb = 248L,
            jvmMaxMb = 512L,
            nativeHeapMb = 120L,
            threadCount = 31,
            palette = LocalAppTracePalette.current,
            onResetJank = {},
        )
    }
}
