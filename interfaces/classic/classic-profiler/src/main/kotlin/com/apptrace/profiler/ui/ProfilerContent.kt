package com.apptrace.profiler.ui

import android.os.Debug
import android.view.Choreographer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.profiler.ProfilerCollector
import com.apptrace.profiler.composable.ProfilerFrameRateCard
import com.apptrace.profiler.composable.ProfilerMemoryCard
import com.apptrace.profiler.composable.ProfilerStatsRowCard
import kotlinx.coroutines.delay

/**
 * Stateful route for the live Performance Profiler tab inside Device Studio.
 */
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

/**
 * Pure stateless UI for the Performance Profiler matching Stitch `25. Performance Profiler`:
 * Frame Rate hero card, JVM Heap Memory progress bar card, and Native Heap / Threads card.
 */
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
    val listState = rememberLazyListState()

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_profiler_frame_rate),
        palette = palette,
        showTopBar = false,
        showScrollJumpControls = false,
        listState = listState,
    ) {
        LazyColumn(
            state = listState,
                contentPadding = PaddingValues(all = 16.dp),
                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = palette.background),
            ) {
                item(key = "profiler_metrics") {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
                        ProfilerFrameRateCard(
                            fps = fps,
                            slowFrames = droppedFrames,
                            totalFrames = totalFrames,
                            palette = palette,
                        )
                        ProfilerMemoryCard(
                            jvmUsedMb = jvmUsedMb,
                            jvmMaxMb = jvmMaxMb,
                            palette = palette,
                        )
                        ProfilerStatsRowCard(
                            nativeHeapMb = nativeHeapMb,
                            threadCount = threadCount,
                            palette = palette,
                        )
                        OutlinedButton(
                            onClick = onResetJank,
                            shape = RoundedCornerShape(size = 8.dp),
                            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(size = 16.dp),
                            )
                            Spacer(modifier = Modifier.width(width = 6.dp))
                            Text(
                                text = stringResource(id = R.string.apptrace_profiler_reset_jank),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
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
            fps = 59,
            droppedFrames = 3,
            jvmUsedMb = 48L,
            jvmMaxMb = 256L,
            nativeHeapMb = 34L,
            threadCount = 26,
            totalFrames = 1842L,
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
            jvmUsedMb = 198L,
            jvmMaxMb = 256L,
            nativeHeapMb = 68L,
            threadCount = 31,
            totalFrames = 1842L,
            palette = LocalAppTracePalette.current,
            onResetJank = {},
        )
    }
}
