package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Full-height Request / Response tab layout so the JSON card stretches down to the bottom bar
 * with `16.dp` bottom padding and only the JSON content scrolls inside the card.
 * When there is no body or headers are expanded, the entire tab scrolls cleanly with
 * the outer `CommonScaffold` jump controls.
 */
@Composable
fun PayloadTabScreen(
    label: String,
    headers: Map<String, String>,
    body: String?,
    error: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToTab: ((tabIndex: Int) -> Unit)? = null,
    rawVisibleCharCount: Int = 6_000,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    onLoadingChange: ((isLoading: Boolean) -> Unit)? = null,
    onTreeMatchCountChange: ((count: Int?) -> Unit)? = null,
    onTreePaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    onTreeFlatteningChange: ((isFlattening: Boolean) -> Unit)? = null,
    treeLoadMoreTrigger: Int = 0,
    treeExpandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    onViewModeChange: ((isTree: Boolean) -> Unit)? = null,
    isHydratingBody: Boolean = false,
    isLoadingBodies: Boolean = false,
    outerScrollState: ScrollState = rememberScrollState(),
    bodyListState: LazyListState = rememberLazyListState(),
    onBodyVisibilityChange: ((Boolean) -> Unit)? = null,
    showBodyScrollbar: Boolean = true,
    pageLimitsOverride: MutableMap<String, Int>? = null,
    compactJsonState: CompactJsonTreeState? = null,
    isScrolling: () -> Boolean = { false },
) {
    val hasBody = !body.isNullOrBlank() || isHydratingBody
    var headersExpanded by rememberSaveable(label, hasBody) {
        mutableStateOf(value = !hasBody)
    }
    val useOuterScroll = !hasBody || headersExpanded
    val topPaddingPx = with(LocalDensity.current) { 8.dp.toPx() }
    var viewportHeight by remember { mutableIntStateOf(value = 0) }
    var bodyTopInColumn by remember { mutableFloatStateOf(value = 0f) }
    var bodyHeight by remember { mutableIntStateOf(value = 0) }
    val isBodyVisible by remember(key1 = outerScrollState, key2 = hasBody, key3 = useOuterScroll) {
        derivedStateOf {
            when {
                !hasBody -> false
                !useOuterScroll -> true
                else -> {
                    val bodyTopInViewport = (topPaddingPx + bodyTopInColumn) - outerScrollState.value
                    val bodyBottomInViewport = bodyTopInViewport + bodyHeight
                    (viewportHeight > 0) &&
                        (bodyHeight > 0) &&
                        (bodyTopInViewport < viewportHeight) &&
                        (bodyBottomInViewport > 0f)
                }
            }
        }
    }
    LaunchedEffect(key1 = isBodyVisible) {
        onBodyVisibilityChange?.invoke(isBodyVisible)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size -> viewportHeight = size.height },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    other = if (useOuterScroll) {
                        Modifier.verticalScroll(state = outerScrollState)
                    } else {
                        Modifier
                    },
                )
                .padding(top = 8.dp),
        ) {
            if (!error.isNullOrBlank()) {
                PayloadErrorBanner(
                    error = error,
                    palette = palette,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            MinimalHeadersSection(
                label = label,
                headers = headers,
                searchQuery = searchQuery,
                collapsible = true,
                defaultExpanded = !hasBody,
                expandedOverride = headersExpanded,
                onToggleExpanded = { headersExpanded = !headersExpanded },
                maxExpandedHeight = null,
                palette = palette,
                onCopySingle = { k, v ->
                    onIntent(InspectorIntent.CopyText(label = k, text = v))
                },
            )
            MinimalBodySection(
                label = label,
                rawBody = body,
                searchQuery = searchQuery,
                palette = palette,
                onCopy = { text ->
                    onIntent(InspectorIntent.CopyText(label = "$label Body", text = text))
                },
                onCopyNode = { nodeLabel, nodeValue ->
                    onIntent(InspectorIntent.CopyText(label = nodeLabel, text = nodeValue))
                },
                onNavigateToTab = onNavigateToTab,
                rawVisibleCharCount = rawVisibleCharCount,
                onRawPaginationChange = onRawPaginationChange,
                activeMatchIndex = activeMatchIndex,
                matchNavNonce = matchNavNonce,
                onLoadingChange = onLoadingChange,
                onTreeMatchCountChange = onTreeMatchCountChange,
                onTreePaginationChange = onTreePaginationChange,
                onTreeFlatteningChange = onTreeFlatteningChange,
                treeLoadMoreTrigger = treeLoadMoreTrigger,
                treeExpandAllTrigger = treeExpandAllTrigger,
                autoPaginate = autoPaginate,
                onViewModeChange = onViewModeChange,
                isHydratingBody = isHydratingBody,
                isLoadingBodies = isLoadingBodies,
                fillAvailableHeight = !useOuterScroll,
                modifier = (if (!useOuterScroll) {
                    Modifier.weight(weight = 1f)
                } else {
                    Modifier.fillMaxWidth()
                }).onGloballyPositioned { coords ->
                    bodyTopInColumn = coords.positionInParent().y
                    bodyHeight = coords.size.height
                },
                bodyListState = bodyListState,
                showScrollbar = showBodyScrollbar,
                pageLimitsOverride = pageLimitsOverride,
                compactJsonState = compactJsonState,
                isScrolling = isScrolling,
            )
        }
    }
}

@Preview(name = "PayloadTabScreen — Light", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun PayloadTabScreenLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PayloadTabScreen(
            label = "Response",
            headers = mapOf("Content-Type" to "application/json; charset=UTF-8"),
            body = """{"status":true,"items":[1,2,3]}""",
            error = null,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            onIntent = {},
            onNavigateToTab = {},
        )
    }
}
