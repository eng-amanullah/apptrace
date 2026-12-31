package com.apptrace.feature.db.tabledetail.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.components.CommonCompactJsonTableList
import com.apptrace.core.ui.components.CommonCompactJsonTextList
import com.apptrace.core.ui.components.CommonCompactJsonTreeList
import com.apptrace.core.ui.components.CommonJsonCardOverlayActions
import com.apptrace.core.ui.components.CommonJsonViewerHeader
import com.apptrace.core.ui.components.CommonJsonViewerMode
import com.apptrace.core.ui.components.CompactJsonTreeIndex
import com.apptrace.core.ui.components.CompactJsonTreeParser
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable inline JSON viewer card with Tree, Text, and Table modes and floating
 * top-right Expand/Collapse and Copy overlay actions for Database and Preference rows.
 */
@Composable
internal fun DbJsonValueViewer(
    compactIndex: CompactJsonTreeIndex,
    isComplete: Boolean,
    valueKey: String,
    fallbackTitle: String,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    headerLabel: String? = null,
    onCopyNode: ((label: String, value: String) -> Unit)? = null,
    maxHeight: Dp = 360.dp,
) {
    var selectedMode by rememberSaveable(valueKey) {
        mutableStateOf(value = CommonJsonViewerMode.TREE)
    }
    var defaultCollapsed by rememberSaveable(valueKey) {
        mutableStateOf(value = false)
    }
    val collapsedOverrides = remember(valueKey) {
        mutableStateMapOf<Int, Boolean>()
    }
    val overridesSnapshot by remember(compactIndex, collapsedOverrides) {
        derivedStateOf { collapsedOverrides.toMap() }
    }
    val areAllExpanded = remember(compactIndex, defaultCollapsed, overridesSnapshot) {
        compactIndex.areAllContainersExpanded(
            defaultCollapsed = defaultCollapsed,
            overrides = overridesSnapshot,
        )
    }
    val rootSummary = if (compactIndex.nodeCount > 0) {
        val isRootObj = compactIndex.isObject(index = 0)
        val rootCount = compactIndex.childCount(index = 0)
        val isRootObjArray = !isRootObj && compactIndex.isObjectArray(index = 0)
        when {
            isRootObj && rootCount == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
            isRootObj -> stringResource(id = R.string.apptrace_db_keys_count, rootCount)
            isRootObjArray && rootCount == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
            isRootObjArray -> stringResource(id = R.string.apptrace_json_objects_count, rootCount)
            rootCount == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
            else -> stringResource(id = R.string.apptrace_db_items_count, rootCount)
        }
    } else {
        null
    }
    val title = when {
        headerLabel != null && rootSummary != null -> "$headerLabel • $rootSummary"
        headerLabel != null -> headerLabel
        rootSummary != null -> rootSummary
        else -> fallbackTitle
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        CommonJsonViewerHeader(
            selectedMode = selectedMode,
            palette = palette,
            onModeSelect = { mode -> selectedMode = mode },
            title = title,
            middleLabel = stringResource(id = R.string.apptrace_json_mode_text),
            isJsonParsable = true,
            hasRawText = compactIndex.raw.isNotBlank(),
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            val cardModifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
            when (selectedMode) {
                CommonJsonViewerMode.TREE -> {
                    CommonCompactJsonTreeList(
                        index = compactIndex,
                        defaultCollapsed = defaultCollapsed,
                        collapsedOverrides = collapsedOverrides,
                        searchQuery = "",
                        palette = palette,
                        isStreaming = !isComplete,
                        useMaxHeightCap = false,
                        onCopyNode = onCopyNode,
                        modifier = cardModifier,
                    )
                }
                CommonJsonViewerMode.RAW -> {
                    CommonCompactJsonTextList(
                        index = compactIndex,
                        defaultCollapsed = defaultCollapsed,
                        collapsedOverrides = collapsedOverrides,
                        searchQuery = "",
                        palette = palette,
                        isStreaming = !isComplete,
                        useMaxHeightCap = false,
                        onCopyNode = onCopyNode,
                        modifier = cardModifier,
                    )
                }
                CommonJsonViewerMode.TABLE -> {
                    CommonCompactJsonTableList(
                        index = compactIndex,
                        defaultCollapsed = defaultCollapsed,
                        collapsedOverrides = collapsedOverrides,
                        palette = palette,
                        onCopy = { onCopy() },
                        modifier = cardModifier,
                    )
                }
            }

            CommonJsonCardOverlayActions(
                showExpandCollapse = true,
                areAllExpanded = areAllExpanded,
                enabled = true,
                palette = palette,
                onToggleExpandCollapse = {
                    defaultCollapsed = areAllExpanded
                    collapsedOverrides.clear()
                },
                onCopyAll = onCopy,
                modifier = Modifier
                    .align(alignment = Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp),
            )
        }
    }
}

private const val DB_JSON_PREVIEW_SAMPLE =
    """{"userId":"BD20008376","roles":["admin","editor"],"active":true}"""

@Preview(name = "DbJsonValueViewer — Light", showBackground = true, widthDp = 390)
@Composable
private fun DbJsonValueViewerLightPreview() {
    val index by produceState<CompactJsonTreeIndex?>(initialValue = null) {
        value = CompactJsonTreeParser.parseStreaming(raw = DB_JSON_PREVIEW_SAMPLE, yieldMillis = 0L).index
    }
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        index?.let { parsed ->
            DbJsonValueViewer(
                compactIndex = parsed,
                isComplete = true,
                valueKey = "preview_light",
                fallbackTitle = "JSON",
                headerLabel = "payload",
                palette = LocalAppTracePalette.current,
                onCopy = {},
                modifier = Modifier.padding(all = 12.dp),
            )
        }
    }
}

@Preview(name = "DbJsonValueViewer — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DbJsonValueViewerDarkPreview() {
    val index by produceState<CompactJsonTreeIndex?>(initialValue = null) {
        value = CompactJsonTreeParser.parseStreaming(raw = DB_JSON_PREVIEW_SAMPLE, yieldMillis = 0L).index
    }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        index?.let { parsed ->
            DbJsonValueViewer(
                compactIndex = parsed,
                isComplete = true,
                valueKey = "preview_dark",
                fallbackTitle = "JSON",
                headerLabel = "payload",
                palette = LocalAppTracePalette.current,
                onCopy = {},
                modifier = Modifier.padding(all = 12.dp),
            )
        }
    }
}
