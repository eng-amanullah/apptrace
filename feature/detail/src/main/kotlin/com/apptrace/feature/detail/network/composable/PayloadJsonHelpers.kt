package com.apptrace.feature.detail.network.composable

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.components.appendJsonHighlighted
import com.apptrace.core.ui.components.collectCommonJsonContainerPaths
import com.apptrace.core.ui.components.commonPrettyJsonFormatter
import com.apptrace.core.ui.components.findAllTextMatchOffsets
import com.apptrace.core.ui.components.highlightTextSearch
import com.apptrace.core.ui.components.parseCommonJsonIfValid
import com.apptrace.core.ui.theme.AppTracePalette
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Delegates payload JSON parsing, path collection, and search highlighting to `:core:ui`
 * so Classic and Simple share a single implementation.
 */
internal fun AnnotatedString.Builder.appendHighlighted(
    text: String,
    baseColor: Color,
    query: String,
    palette: AppTracePalette,
    bold: Boolean = false,
    isActiveMatch: Boolean = false,
) = appendJsonHighlighted(
    text = text,
    baseColor = baseColor,
    query = query,
    palette = palette,
    bold = bold,
    isActiveMatch = isActiveMatch,
)

internal fun collectContainerPaths(
    element: JsonElement,
    path: String,
    out: MutableList<String>,
    maxPaths: Int = AppTraceConstants.JSON_TREE_MAX_COLLECT_PATHS,
) = collectCommonJsonContainerPaths(
    element = element,
    path = path,
    out = out,
    maxPaths = maxPaths,
)

internal fun parseJsonIfValid(raw: String?): JsonElement? = parseCommonJsonIfValid(raw = raw)

internal val prettyJsonFormatter: Json = commonPrettyJsonFormatter

internal fun findAllMatchOffsets(
    text: String,
    query: String,
    maxMatches: Int = AppTraceConstants.RAW_SEARCH_MAX_MATCHES,
): IntArray = findAllTextMatchOffsets(
    text = text,
    query = query,
    maxMatches = maxMatches,
)

internal fun highlightSearch(
    text: String,
    query: String,
    palette: AppTracePalette,
    activeMatchIndex: Int = -1,
    activeCharOffset: Int = -1,
): AnnotatedString = highlightTextSearch(
    text = text,
    query = query,
    palette = palette,
    activeMatchIndex = activeMatchIndex,
    activeCharOffset = activeCharOffset,
)
