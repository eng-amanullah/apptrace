package com.apptrace.interfaces.simple.ui

import android.os.Process
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleLogRowCard
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.logcat.utils.LogcatBuffer
import com.apptrace.logcat.utils.LogcatEntry
import java.util.UUID

private const val LOG_FILTER_ALL = "ALL"
private const val LOG_FILTER_ERROR = "E"
private const val LOG_FILTER_WARN = "W"
private const val LOG_FILTER_INFO = "I"

/**
 * Calm Logs viewer matching Stitch AppTrace Simple "Logs", wired to live [LogcatBuffer].
 */
@Composable
fun SimpleLogsScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries by LogcatBuffer.entries.collectAsState()
    DisposableEffect(key1 = Unit) {
        val visitId = "simple_logs_${UUID.randomUUID()}"
        LogcatBuffer.startVisit(visitId = visitId)
        LogcatBuffer.start(pid = Process.myPid())
        onDispose { LogcatBuffer.finishVisit(visitId = visitId) }
    }

    SimpleLogsContent(
        entries = entries,
        palette = palette,
        onBack = onBack,
        onClear = LogcatBuffer::clear,
        modifier = modifier,
    )
}

@Composable
fun SimpleLogsContent(
    entries: List<LogcatEntry>,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    var searchVisible by rememberSaveable { mutableStateOf(value = false) }
    var searchQuery by rememberSaveable { mutableStateOf(value = "") }
    var activeFilter by rememberSaveable { mutableStateOf(value = LOG_FILTER_ALL) }
    val expandedMap = remember { mutableStateMapOf<Long, Boolean>() }

    val errorCount = remember(key1 = entries) {
        entries.count { it.level.equals("E", true) || it.level.equals("A", true) }
    }
    val filtered = remember(key1 = entries, key2 = activeFilter, key3 = searchQuery) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val levelOk = when (activeFilter) {
                LOG_FILTER_ERROR -> entry.level.equals("E", true) || entry.level.equals("A", true)
                LOG_FILTER_WARN -> entry.level.equals("W", true)
                LOG_FILTER_INFO -> entry.level.equals("I", true)
                else -> true
            }
            if (!levelOk) return@filter false
            q.isEmpty() ||
                entry.tag.contains(other = q, ignoreCase = true) ||
                entry.message.contains(other = q, ignoreCase = true)
        }
    }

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
                    text = stringResource(id = R.string.apptrace_simple_logs_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                SimpleCircularIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.apptrace_simple_search_cd),
                    palette = palette,
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                )
                SimpleCircularIconButton(
                    icon = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(id = R.string.apptrace_simple_clear_cd),
                    palette = palette,
                    onClick = onClear,
                )
            }
        }

        if (searchVisible) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp)
                    .clip(shape = CircleShape)
                    .background(color = palette.surfaceContainerLowest)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 18.dp),
                )
                Box(modifier = Modifier.weight(weight = 1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.apptrace_simple_logs_search_hint),
                            fontSize = 14.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp, color = palette.onSurface),
                        cursorBrush = SolidColor(value = palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        val pills = listOf(
            LOG_FILTER_ALL to stringResource(id = R.string.apptrace_simple_filter_all),
            LOG_FILTER_ERROR to stringResource(id = R.string.apptrace_simple_logs_filter_errors, errorCount),
            LOG_FILTER_WARN to stringResource(id = R.string.apptrace_simple_logs_filter_warnings),
            LOG_FILTER_INFO to stringResource(id = R.string.apptrace_simple_logs_filter_info),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
        ) {
            pills.forEach { (key, label) ->
                val selected = activeFilter == key
                Surface(
                    onClick = { activeFilter = key },
                    shape = CircleShape,
                    color = if (selected) palette.primary else palette.surfaceContainerLowest,
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            if (filtered.isEmpty()) {
                item(key = "logs_empty") {
                    CommonEmptyState(
                        icon = Icons.AutoMirrored.Rounded.Article,
                        title = stringResource(id = R.string.apptrace_simple_logs_empty_title),
                        subtitle = stringResource(id = R.string.apptrace_simple_logs_empty_subtitle),
                        palette = palette,
                    )
                }
            } else {
                items(items = filtered, key = { it.id }) { entry ->
                    val expanded = expandedMap[entry.id] == true
                    SimpleLogRowCard(
                        entry = entry,
                        expanded = expanded,
                        palette = palette,
                        onToggleExpand = { expandedMap[entry.id] = !expanded },
                    )
                }
            }
        }
    }
}

private val previewLogEntries = listOf(
    LogcatEntry(1L, "07:12:41.204", "E", "PaymentRepo", "Gateway timeout after 1420ms confirming order", "E/PaymentRepo: Gateway timeout"),
    LogcatEntry(2L, "07:12:40.012", "W", "ImageCache", "Disk cache at 88% capacity", "W/ImageCache: Disk cache at 88%"),
    LogcatEntry(3L, "07:12:38.902", "I", "AuthSession", "Token refreshed silently", "I/AuthSession: Token refreshed"),
)

@Preview(name = "SimpleLogsContent — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleLogsContentLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLogsContent(
            entries = previewLogEntries,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onClear = {},
        )
    }
}

@Preview(name = "SimpleLogsContent — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleLogsContentDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLogsContent(
            entries = previewLogEntries,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onClear = {},
        )
    }
}
