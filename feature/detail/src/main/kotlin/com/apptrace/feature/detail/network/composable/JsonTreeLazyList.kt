package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.components.CommonJsonTreeLazyList
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Compatibility wrapper forwarding to the shared [CommonJsonTreeLazyList] in `:core:ui`.
 */
@Composable
fun JsonTreeLazyList(
    element: JsonElement,
    collapsedNodes: MutableMap<String, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    useMaxHeightCap: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    loadMoreTrigger: Int = 0,
    expandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    enabled: Boolean = true,
    onPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    onMatchCountChange: ((count: Int) -> Unit)? = null,
    onCopyNode: ((String) -> Unit)? = null,
) {
    CommonJsonTreeLazyList(
        element = element,
        collapsedNodes = collapsedNodes,
        searchQuery = searchQuery,
        palette = palette,
        modifier = modifier,
        useMaxHeightCap = useMaxHeightCap,
        listState = listState,
        activeMatchIndex = activeMatchIndex,
        matchNavNonce = matchNavNonce,
        loadMoreTrigger = loadMoreTrigger,
        expandAllTrigger = expandAllTrigger,
        autoPaginate = autoPaginate,
        enabled = enabled,
        onPaginationChange = onPaginationChange,
        onMatchCountChange = onMatchCountChange,
        onCopyNode = onCopyNode?.let { callback -> { _, value -> callback(value) } },
    )
}

@Preview(name = "JsonTreeLazyList — Light", showBackground = true, widthDp = 360, heightDp = 220)
@Composable
private fun JsonTreeLazyListLightPreview() {
    val sample = remember {
        Json.parseToJsonElement(string = """{"id":1,"name":"App Trace","active":true,"tags":["qa","dev"]}""")
    }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        JsonTreeLazyList(
            element = sample,
            collapsedNodes = collapsed,
            searchQuery = "name",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "JsonTreeLazyList — Dark", showBackground = true, widthDp = 360, heightDp = 220)
@Composable
private fun JsonTreeLazyListDarkPreview() {
    val sample = remember {
        Json.parseToJsonElement(string = """{"id":1,"name":"App Trace","active":false,"tags":["qa","dev"]}""")
    }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        JsonTreeLazyList(
            element = sample,
            collapsedNodes = collapsed,
            searchQuery = "qa",
            palette = LocalAppTracePalette.current,
        )
    }
}
