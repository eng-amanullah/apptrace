package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.components.JSON_TREE_INDENT_STEP
import com.apptrace.core.ui.components.jsonTreeContainerColor
import com.apptrace.core.ui.components.jsonTreeIndentGuides
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Recursive JSON tree node renderer styled with vertical indent guides, green keys,
 * cobalt/periwinkle string values, and collapsible count summaries.
 */
@Composable
fun JsonTreeNode(
    keyName: String?,
    element: JsonElement,
    path: String,
    depth: Int,
    @Suppress("UNUSED_PARAMETER") isLast: Boolean,
    collapsedNodes: MutableMap<String, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    arrayIndex: Int? = null,
) {
    val indent = JSON_TREE_INDENT_STEP * depth

    when (element) {
        is JsonObject -> {
            val count = element.size
            val defaultCollapsed = count > 20
            val isCollapsed = collapsedNodes[path] ?: defaultCollapsed
            val summary = if (count == 1) {
                stringResource(id = R.string.apptrace_json_key_singular)
            } else {
                stringResource(id = R.string.apptrace_db_keys_count, count)
            }
            val isEmpty = count == 0

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .jsonTreeIndentGuides(depth = depth, palette = palette)
                    .then(
                        other = if (!isEmpty) {
                            Modifier.clickable { collapsedNodes[path] = !isCollapsed }
                        } else {
                            Modifier
                        },
                    )
                    .padding(start = indent, top = 2.dp, bottom = 2.dp),
            ) {
                Text(
                    text = buildAnnotatedString {
                        when {
                            keyName != null -> {
                                appendHighlighted(
                                    text = "\"$keyName\"",
                                    baseColor = palette.success,
                                    query = searchQuery,
                                    palette = palette,
                                    bold = false,
                                )
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = ": ")
                                if (isEmpty) {
                                    append(text = "{}")
                                    pop()
                                } else {
                                    pop()
                                    pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                    append(text = "{ $summary }")
                                    pop()
                                }
                            }
                            arrayIndex != null -> {
                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                append(text = if (isEmpty) "[$arrayIndex] {}" else "[$arrayIndex] { $summary }")
                                pop()
                            }
                            isEmpty -> {
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = "{}")
                                pop()
                            }
                            else -> {
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = "{ ")
                                pop()
                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                append(text = summary)
                                pop()
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = " }")
                                pop()
                            }
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurface,
                )
            }

            if (!isEmpty && !isCollapsed) {
                val pageSize = 50
                var visibleCount by remember(key1 = path, key2 = count) {
                    mutableIntStateOf(value = pageSize)
                }
                val effectiveCount = visibleCount.coerceAtMost(maximumValue = count)
                val entries = remember(key1 = element, key2 = effectiveCount) {
                    element.entries.take(n = effectiveCount)
                }
                entries.forEachIndexed { idx, (k, v) ->
                    JsonTreeNode(
                        keyName = k,
                        element = v,
                        path = "$path.$k",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                    )
                }
                if (effectiveCount < count) {
                    Text(
                        text = stringResource(id = R.string.apptrace_payload_tap_load_more, effectiveCount, count),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .jsonTreeIndentGuides(depth = depth + 1, palette = palette)
                            .clickable { visibleCount += pageSize }
                            .padding(start = indent + JSON_TREE_INDENT_STEP, top = 4.dp, bottom = 4.dp),
                    )
                }
            }
        }

        is JsonArray -> {
            val count = element.size
            val isObjectArray = count > 0 && element.all { it is JsonObject }
            val defaultCollapsed = count > 20
            val isCollapsed = collapsedNodes[path] ?: defaultCollapsed
            val summary = when {
                isObjectArray && count == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
                isObjectArray -> stringResource(id = R.string.apptrace_json_objects_count, count)
                count == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
                else -> stringResource(id = R.string.apptrace_db_items_count, count)
            }
            val isEmpty = count == 0

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .jsonTreeIndentGuides(depth = depth, palette = palette)
                    .then(
                        other = if (!isEmpty) {
                            Modifier.clickable { collapsedNodes[path] = !isCollapsed }
                        } else {
                            Modifier
                        },
                    )
                    .padding(start = indent, top = 2.dp, bottom = 2.dp),
            ) {
                Text(
                    text = buildAnnotatedString {
                        when {
                            keyName != null -> {
                                appendHighlighted(
                                    text = "\"$keyName\"",
                                    baseColor = palette.success,
                                    query = searchQuery,
                                    palette = palette,
                                    bold = false,
                                )
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = ": ")
                                if (isEmpty) {
                                    append(text = "[]")
                                    pop()
                                } else {
                                    pop()
                                    pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                    append(text = "[$summary]")
                                    pop()
                                }
                            }
                            arrayIndex != null -> {
                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                append(text = if (isEmpty) "[$arrayIndex] []" else "[$arrayIndex] [$summary]")
                                pop()
                            }
                            isEmpty -> {
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = "[]")
                                pop()
                            }
                            else -> {
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = "[")
                                pop()
                                pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                                append(text = summary)
                                pop()
                                pushStyle(SpanStyle(color = palette.onSurface))
                                append(text = "]")
                                pop()
                            }
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurface,
                )
            }

            if (!isEmpty && !isCollapsed) {
                val pageSize = 50
                var visibleCount by remember(key1 = path, key2 = count) {
                    mutableIntStateOf(value = pageSize)
                }
                val effectiveCount = visibleCount.coerceAtMost(maximumValue = count)
                for (idx in 0 until effectiveCount) {
                    JsonTreeNode(
                        keyName = null,
                        element = element[idx],
                        path = "$path[$idx]",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                        arrayIndex = idx,
                    )
                }
                if (effectiveCount < count) {
                    Text(
                        text = stringResource(id = R.string.apptrace_payload_tap_load_more, effectiveCount, count),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .jsonTreeIndentGuides(depth = depth + 1, palette = palette)
                            .clickable { visibleCount += pageSize }
                            .padding(start = indent + JSON_TREE_INDENT_STEP, top = 4.dp, bottom = 4.dp),
                    )
                }
            }
        }

        is JsonPrimitive -> {
            val isBool = !element.isString && (element.content == "true" || element.content == "false")
            val valueColor = when {
                element is JsonNull -> palette.error
                element.isString -> palette.primary
                isBool -> palette.primary
                else -> palette.warning
            }
            val boldVal = element is JsonNull || isBool
            val valueText = if (element.isString) "\"${element.content}\"" else element.content

            Text(
                text = buildAnnotatedString {
                    if (keyName != null) {
                        appendHighlighted(
                            text = "\"$keyName\"",
                            baseColor = palette.success,
                            query = searchQuery,
                            palette = palette,
                            bold = false,
                        )
                        pushStyle(SpanStyle(color = palette.onSurface))
                        append(text = ": ")
                        pop()
                    } else if (arrayIndex != null) {
                        pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                        append(text = "[$arrayIndex] ")
                        pop()
                    }
                    appendHighlighted(
                        text = valueText,
                        baseColor = valueColor,
                        query = searchQuery,
                        palette = palette,
                        bold = boldVal,
                    )
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .jsonTreeIndentGuides(depth = depth, palette = palette)
                    .padding(start = indent, top = 2.dp, bottom = 2.dp),
            )
        }
    }
}

private const val NODE_PREVIEW_JSON =
    """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dabda827434","name":"BD20008376"},"place":[{"id":"latitude","name":"23.8305781"},{"id":"longitude","name":"90.4148962"}]}"""

@Preview(name = "JsonTreeNode — Light", showBackground = true, widthDp = 360)
@Composable
private fun JsonTreeNodeLightPreview() {
    val sample = remember { Json.parseToJsonElement(string = NODE_PREVIEW_JSON) }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = jsonTreeContainerColor(palette = palette),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Column(modifier = Modifier.padding(all = 12.dp)) {
                JsonTreeNode(
                    keyName = null,
                    element = sample,
                    path = "$",
                    depth = 0,
                    isLast = true,
                    collapsedNodes = collapsed,
                    searchQuery = "",
                    palette = palette,
                )
            }
        }
    }
}

@Preview(name = "JsonTreeNode — Dark", showBackground = true, widthDp = 360)
@Composable
private fun JsonTreeNodeDarkPreview() {
    val sample = remember { Json.parseToJsonElement(string = NODE_PREVIEW_JSON) }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = jsonTreeContainerColor(palette = palette),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Column(modifier = Modifier.padding(all = 12.dp)) {
                JsonTreeNode(
                    keyName = null,
                    element = sample,
                    path = "$",
                    depth = 0,
                    isLast = true,
                    collapsedNodes = collapsed,
                    searchQuery = "channel",
                    palette = palette,
                )
            }
        }
    }
}
