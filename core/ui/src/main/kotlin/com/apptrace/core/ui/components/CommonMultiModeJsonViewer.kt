package com.apptrace.core.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable multi-mode JSON Viewer component supporting Tree, Text, and Table views
 * with floating top-right Expand/Collapse All and Copy All overlay actions.
 */
@Composable
fun CommonMultiModeJsonViewer(
    jsonText: String,
    palette: AppTracePalette = LocalAppTracePalette.current,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    title: String? = null,
    stateKey: String = "",
    initialMode: CommonJsonViewerMode = CommonJsonViewerMode.TREE,
    useMaxHeightCap: Boolean = true,
    showScrollbar: Boolean = true,
    onCopy: ((text: String) -> Unit)? = null,
    onCopyNode: ((label: String, value: String) -> Unit)? = null,
) {
    val effectiveKey = stateKey.ifEmpty { jsonText.length.toString() }
    var selectedMode by rememberSaveable(effectiveKey) {
        mutableStateOf(value = initialMode)
    }
    var defaultCollapsed by rememberSaveable(effectiveKey) {
        mutableStateOf(value = false)
    }
    val collapsedOverrides = remember(effectiveKey) {
        mutableStateMapOf<Int, Boolean>()
    }
    val compactState = rememberCompactJsonTreeState(
        raw = jsonText,
        parseSmallSynchronously = true,
    )
    val currentIndex = compactState.index
    val isJsonParsable = currentIndex != null
    val overridesSnapshot by remember(currentIndex, collapsedOverrides) {
        derivedStateOf { collapsedOverrides.toMap() }
    }
    val areAllExpanded = remember(currentIndex, defaultCollapsed, overridesSnapshot) {
        currentIndex?.areAllContainersExpanded(
            defaultCollapsed = defaultCollapsed,
            overrides = overridesSnapshot,
        ) ?: false
    }
    val headerTitle = title
        ?: rememberCompactJsonSummary(index = currentIndex)
        ?: stringResource(id = R.string.apptrace_json_label)

    Column(modifier = modifier.fillMaxWidth()) {
        CommonJsonViewerHeader(
            selectedMode = selectedMode,
            palette = palette,
            onModeSelect = { selectedMode = it },
            title = headerTitle,
            middleLabel = stringResource(id = R.string.apptrace_json_mode_text),
            isJsonParsable = isJsonParsable,
            hasRawText = jsonText.isNotBlank(),
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (compactState.isLoading) {
            CommonJsonShimmer(palette = palette, lineCount = 6)
        } else if (currentIndex != null) {
            Box(modifier = Modifier.fillMaxWidth()) {
                when (selectedMode) {
                    CommonJsonViewerMode.TREE -> {
                        CommonCompactJsonTreeList(
                            index = currentIndex,
                            defaultCollapsed = defaultCollapsed,
                            collapsedOverrides = collapsedOverrides,
                            searchQuery = "",
                            palette = palette,
                            isStreaming = !compactState.isComplete,
                            useMaxHeightCap = useMaxHeightCap,
                            showScrollbar = showScrollbar,
                            onCopyNode = onCopyNode,
                        )
                    }
                    CommonJsonViewerMode.RAW -> {
                        CommonCompactJsonTextList(
                            index = currentIndex,
                            defaultCollapsed = defaultCollapsed,
                            collapsedOverrides = collapsedOverrides,
                            searchQuery = "",
                            palette = palette,
                            isStreaming = !compactState.isComplete,
                            useMaxHeightCap = useMaxHeightCap,
                            showScrollbar = showScrollbar,
                            onCopyNode = onCopyNode,
                        )
                    }
                    CommonJsonViewerMode.TABLE -> {
                        CommonCompactJsonTableList(
                            index = currentIndex,
                            defaultCollapsed = defaultCollapsed,
                            collapsedOverrides = collapsedOverrides,
                            palette = palette,
                            showScrollbar = showScrollbar,
                            useMaxHeightCap = useMaxHeightCap,
                            onCopy = onCopy,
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
                    onCopyAll = { onCopy?.invoke(jsonText) },
                    modifier = Modifier
                        .align(alignment = Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp),
                )
            }
        }
    }
}

private const val MULTI_MODE_PREVIEW_JSON =
    """{"appVersion":"5.0.23-android","retryCount":0,"isDebug":true,"channel":{"id":"376a7dabda827434","name":"BD20008376"}}"""

@Preview(name = "CommonMultiModeJsonViewer — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun CommonMultiModeJsonViewerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonMultiModeJsonViewer(
            jsonText = MULTI_MODE_PREVIEW_JSON,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "CommonMultiModeJsonViewer — Dark", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun CommonMultiModeJsonViewerDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonMultiModeJsonViewer(
            jsonText = MULTI_MODE_PREVIEW_JSON,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
