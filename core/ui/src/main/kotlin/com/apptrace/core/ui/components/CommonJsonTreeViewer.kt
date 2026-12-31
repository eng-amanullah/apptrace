package com.apptrace.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.rememberDelayedShimmerVisibility
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.lang.ref.SoftReference

/** Shared pretty-printing JSON instance reused across detail, mock, and DB screens. */
val commonPrettyJsonFormatter: Json = Json { prettyPrint = true }

/** Threshold above which JSON parsing moves off the main thread with shimmer feedback. */
const val ASYNC_JSON_SYNC_THRESHOLD_CHARS = AppTraceConstants.ASYNC_JSON_SYNC_THRESHOLD_CHARS

/** Result of parsing and pretty-printing a JSON payload asynchronously. */
data class AsyncJsonState(
    val isLoading: Boolean,
    val parsed: JsonElement? = null,
    val pretty: String? = null,
)

private val smallParsedJsonCache = object : LinkedHashMap<String, AsyncJsonState>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AsyncJsonState>?): Boolean {
        return size > AppTraceConstants.JSON_TREE_CACHE_MAX_STRONG_ENTRIES
    }
}

private val largeParsedJsonCache =
    object : LinkedHashMap<String, SoftReference<AsyncJsonState>>(16, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, SoftReference<AsyncJsonState>>?,
        ): Boolean {
            return size > AppTraceConstants.JSON_TREE_CACHE_MAX_SOFT_ENTRIES
        }
    }

private fun getCachedJsonState(key: String): AsyncJsonState? =
    synchronized(smallParsedJsonCache) {
        smallParsedJsonCache[key]?.let { return it }
        val softRef = largeParsedJsonCache[key] ?: return null
        val state = softRef.get()
        if (state == null) {
            largeParsedJsonCache.remove(key)
        }
        state
    }

private fun putCachedJsonState(key: String, rawLength: Int, state: AsyncJsonState) {
    synchronized(smallParsedJsonCache) {
        if (rawLength <= AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS) {
            smallParsedJsonCache[key] = state
        } else {
            largeParsedJsonCache[key] = SoftReference(state)
        }
    }
}

/** Releases soft-referenced AST entries for oversized JSON payloads under memory pressure. */
internal fun clearLargeJsonCache() {
    synchronized(smallParsedJsonCache) {
        largeParsedJsonCache.clear()
    }
}

/** Returns current entry count in the large soft-reference cache (for unit testing). */
internal fun largeJsonCacheSize(): Int =
    synchronized(smallParsedJsonCache) { largeParsedJsonCache.size }

/**
 * O(1) cache key that avoids hashing multi-megabyte JSON strings on the main thread
 * during every recomposition while sampling evenly across the payload to avoid collisions.
 */
internal fun jsonCacheKeyFor(raw: String): String {
    val len = raw.length
    if (len <= 256) return "$len:${raw.hashCode()}"
    var h1 = len * 31
    var h2 = len
    val sliceLen = 32
    val maxStart = len - sliceLen
    for (i in 0 until 5) {
        val start = ((maxStart.toLong() * i) / 4L).toInt()
        for (j in 0 until sliceLen) {
            val ch = raw[start + j].code
            h1 = 31 * h1 + ch
            h2 = h2 * 131 + ch + i
        }
    }
    return "$len:$h1:$h2"
}

/**
 * Parses and pretty-prints [raw] synchronously when small (`<= 2 KB`), returns immediately
 * from an 8-entry in-memory LRU cache when previously parsed, and parses on
 * [Dispatchers.Default] for large uncached payloads so tab switches stay instant.
 */
@Suppress("ProduceStateDoesNotAssignValue")
@Composable
fun rememberAsyncJsonState(raw: String?): AsyncJsonState {
    if (raw.isNullOrBlank()) {
        return AsyncJsonState(isLoading = false)
    }
    val key = jsonCacheKeyFor(raw = raw)
    val cached = getCachedJsonState(key = key)
    if (cached != null) {
        return cached
    }
    val isSmall = raw.length <= ASYNC_JSON_SYNC_THRESHOLD_CHARS
    val initial = if (isSmall) {
        val parsed = parseCommonJsonIfValid(raw = raw)
        val pretty = parsed?.let {
            runCatching {
                commonPrettyJsonFormatter.encodeToString(
                    serializer = JsonElement.serializer(),
                    value = it,
                )
            }.getOrNull()
        }
        AsyncJsonState(isLoading = false, parsed = parsed, pretty = pretty).also {
            putCachedJsonState(key = key, rawLength = raw.length, state = it)
        }
    } else {
        AsyncJsonState(isLoading = true)
    }
    return produceState(initialValue = initial, key1 = key) {
        if (!isSmall) {
            val computed = withContext(context = Dispatchers.Default) {
                val parsed = parseCommonJsonIfValid(raw = raw)
                // Skip allocating multi-MB pretty strings for large payloads (> 50 KB)
                // since JSON renders in Tree mode; keeps open/back transitions instant.
                val pretty = if (
                    parsed != null &&
                    raw.length <= AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS
                ) {
                    runCatching {
                        commonPrettyJsonFormatter.encodeToString(
                            serializer = JsonElement.serializer(),
                            value = parsed,
                        )
                    }.getOrNull()
                } else {
                    null
                }
                AsyncJsonState(isLoading = false, parsed = parsed, pretty = pretty)
            }
            putCachedJsonState(key = key, rawLength = raw.length, state = computed)
            value = computed
        } else {
            value = initial
        }
    }.value
}

/** Smooth pulsing skeleton displayed while large JSON payloads parse off the main thread. */
@Composable
fun CommonJsonShimmer(
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    lineCount: Int = 8,
    delayMillis: Long = 150L,
) {
    if (!rememberDelayedShimmerVisibility(delayMillis = delayMillis)) return
    val transition = rememberInfiniteTransition(label = "json_shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "json_shimmer_alpha",
    )
    val barColor = palette.outlineVariant.copy(alpha = alpha)
    val fractions = listOf(0.45f, 0.82f, 0.68f, 0.90f, 0.56f, 0.76f, 0.62f, 0.40f)

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        repeat(times = lineCount) { idx ->
            val indent = when (idx % 4) {
                0 -> 0.dp
                1 -> 14.dp
                2 -> 28.dp
                else -> 14.dp
            }
            Box(
                modifier = Modifier
                    .padding(start = indent)
                    .fillMaxWidth(fraction = fractions[idx % fractions.size])
                    .height(height = 12.dp)
                    .clip(shape = RoundedCornerShape(size = 4.dp))
                    .background(color = barColor),
            )
        }
    }
}

/** Parses [raw] into a [JsonElement] when it starts with `{` or `[` and is valid JSON. */
fun parseCommonJsonIfValid(raw: String?): JsonElement? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (!(trimmed.startsWith(prefix = "{") || trimmed.startsWith(prefix = "["))) return null
    return try {
        commonPrettyJsonFormatter.decodeFromString(
            deserializer = JsonElement.serializer(),
            string = trimmed,
        )
    } catch (_: OutOfMemoryError) {
        clearLargeJsonCache()
        null
    } catch (_: Throwable) {
        null
    }
}

/**
 * Returns pretty-printed JSON if [raw] is valid JSON and within [maxChars],
 * or `null` otherwise so oversized payloads cannot stall or OOM callers.
 */
fun tryFormatCommonPrettyJson(
    raw: String?,
    maxChars: Int = AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS,
): String? {
    if (raw.isNullOrBlank() || raw.length > maxChars) return null
    val parsed = parseCommonJsonIfValid(raw = raw) ?: return null
    return runCatching {
        commonPrettyJsonFormatter.encodeToString(
            serializer = JsonElement.serializer(),
            value = parsed,
        )
    }.getOrNull()
}

/** Returns true when [rawBody] begins with `{` or `[` after trimming leading whitespace. */
fun isLikelyJsonBody(rawBody: String?): Boolean {
    if (rawBody.isNullOrBlank()) return false
    val trimmed = rawBody.trimStart()
    return trimmed.startsWith(char = '{') || trimmed.startsWith(char = '[')
}

/** Builds a concise byte-size and root key/item count summary shared by Classic and Simple viewers. */
fun buildJsonBodySummaryMeta(
    rawBodyLength: Int,
    parsedJson: JsonElement?,
    isLoading: Boolean,
): String {
    val byteSize = rawBodyLength.toLong().coerceAtLeast(minimumValue = 0L)
    val sizeStr = AppTraceFormat.bytes(size = byteSize)
    return when {
        isLoading -> "$sizeStr • Parsing…"
        parsedJson is JsonObject -> "$sizeStr • ${parsedJson.size} keys"
        parsedJson is JsonArray -> "$sizeStr • ${parsedJson.size} objects"
        byteSize > 0L -> sizeStr
        else -> "Empty"
    }
}

/** Collects collapsible object/array node paths inside [element], capped by [maxPaths] and [maxDepth]. */
fun collectCommonJsonContainerPaths(
    element: JsonElement,
    path: String,
    out: MutableList<String>,
    maxPaths: Int = AppTraceConstants.JSON_TREE_MAX_COLLECT_PATHS,
    depth: Int = 0,
    maxDepth: Int = 64,
) {
    if (out.size >= maxPaths || depth >= maxDepth) return
    when (element) {
        is JsonObject -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEach { (k, v) ->
                    if (out.size >= maxPaths) return
                    collectCommonJsonContainerPaths(
                        element = v,
                        path = "$path.$k",
                        out = out,
                        maxPaths = maxPaths,
                        depth = depth + 1,
                        maxDepth = maxDepth,
                    )
                }
            }
        }
        is JsonArray -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEachIndexed { idx, v ->
                    if (out.size >= maxPaths) return
                    collectCommonJsonContainerPaths(
                        element = v,
                        path = "$path[$idx]",
                        out = out,
                        maxPaths = maxPaths,
                        depth = depth + 1,
                        maxDepth = maxDepth,
                    )
                }
            }
        }
        else -> Unit
    }
}

/** Returns true when all container nodes inside [element] are expanded. */
fun isAllJsonContainersExpanded(
    element: JsonElement,
    collapsedNodes: Map<String, Boolean>,
): Boolean {
    val paths = mutableListOf<String>()
    collectCommonJsonContainerPaths(element = element, path = "$", out = paths)
    if (paths.isEmpty()) return true
    return paths.all { path -> collapsedNodes[path] != true }
}

/** Toggles all container nodes inside [element] between expanded and collapsed states. */
fun toggleAllJsonContainersExpansion(
    element: JsonElement,
    collapsedNodes: MutableMap<String, Boolean>,
) {
    val paths = mutableListOf<String>()
    collectCommonJsonContainerPaths(element = element, path = "$", out = paths)
    if (paths.isEmpty()) return
    val currentlyAllExpanded = paths.all { path -> collapsedNodes[path] != true }
    collapsedNodes.clear()
    paths.forEach { path ->
        collapsedNodes[path] = currentlyAllExpanded
    }
}

/**
 * Shared **Tree / Raw** (or **Tree / Edit**) segmented toggle matching the Details → Response tab.
 */
@Composable
fun CommonJsonModeToggle(
    showTree: Boolean,
    palette: AppTracePalette,
    onSelectTree: (isTree: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    rawLabel: String = "Raw",
    treeLabel: String = "Tree",
) {
    Row(modifier = modifier.clip(shape = RoundedCornerShape(size = 8.dp))) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 8.dp,
                bottomStart = 8.dp,
                topEnd = 0.dp,
                bottomEnd = 0.dp,
            ),
            color = if (showTree) palette.primary else palette.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (showTree) palette.primary else palette.outlineVariant,
            ),
            modifier = Modifier.clickable { onSelectTree(true) },
        ) {
            Text(
                text = treeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (showTree) palette.onPrimary else palette.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = 0.dp,
                bottomStart = 0.dp,
                topEnd = 8.dp,
                bottomEnd = 8.dp,
            ),
            color = if (!showTree) palette.primary else palette.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (!showTree) palette.primary else palette.outlineVariant,
            ),
            modifier = Modifier.clickable { onSelectTree(false) },
        ) {
            Text(
                text = rawLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (!showTree) palette.onPrimary else palette.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Shared collapsible JSON tree viewer used across Response, Request, and Mock screens.
 */
@Composable
fun CommonJsonTreeView(
    element: JsonElement,
    collapsedNodes: MutableMap<String, Boolean>,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        CommonJsonTreeNode(
            keyName = null,
            element = element,
            path = "$",
            depth = 0,
            collapsedNodes = collapsedNodes,
            palette = palette,
        )
    }
}

@Composable
private fun CommonJsonTreeNode(
    keyName: String?,
    element: JsonElement,
    path: String,
    depth: Int,
    collapsedNodes: MutableMap<String, Boolean>,
    palette: AppTracePalette,
    arrayIndex: Int? = null,
) {
    val indentPadding = JSON_TREE_INDENT_STEP * depth
    when (element) {
        is JsonObject -> {
            val count = element.size
            val isEmpty = count == 0
            val defaultCollapsed = count > 20 || (depth >= 2 && element.isNotEmpty())
            val isCollapsed = collapsedNodes[path] ?: defaultCollapsed
            val summary = if (count == 1) {
                stringResource(id = R.string.apptrace_json_key_singular)
            } else {
                stringResource(id = R.string.apptrace_db_keys_count, count)
            }
            val label = buildAnnotatedString {
                when {
                    keyName != null -> {
                        pushStyle(SpanStyle(color = palette.success))
                        append(text = "\"$keyName\"")
                        pop()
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
            }
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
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
                    .padding(start = indentPadding, top = 2.dp, bottom = 2.dp),
            )
            if (!isEmpty && !isCollapsed) {
                val limit = 50
                var shown = 0
                for ((k, v) in element.entries) {
                    if (shown >= limit) break
                    CommonJsonTreeNode(
                        keyName = k,
                        element = v,
                        path = "$path.$k",
                        depth = depth + 1,
                        collapsedNodes = collapsedNodes,
                        palette = palette,
                    )
                    shown++
                }
                if (count > limit) {
                    Text(
                        text = "… (${count - limit} more keys)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .jsonTreeIndentGuides(depth = depth + 1, palette = palette)
                            .padding(start = indentPadding + JSON_TREE_INDENT_STEP, top = 2.dp, bottom = 2.dp),
                    )
                }
            }
        }
        is JsonArray -> {
            val count = element.size
            val isEmpty = count == 0
            val isObjectArray = isLikelyObjectArray(array = element)
            val defaultCollapsed = count > 20 || (depth >= 2 && element.isNotEmpty())
            val isCollapsed = collapsedNodes[path] ?: defaultCollapsed
            val summary = when {
                isObjectArray && count == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
                isObjectArray -> stringResource(id = R.string.apptrace_json_objects_count, count)
                count == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
                else -> stringResource(id = R.string.apptrace_db_items_count, count)
            }
            val label = buildAnnotatedString {
                when {
                    keyName != null -> {
                        pushStyle(SpanStyle(color = palette.success))
                        append(text = "\"$keyName\"")
                        pop()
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
            }
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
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
                    .padding(start = indentPadding, top = 2.dp, bottom = 2.dp),
            )
            if (!isEmpty && !isCollapsed) {
                val limit = 50.coerceAtMost(maximumValue = count)
                for (idx in 0 until limit) {
                    CommonJsonTreeNode(
                        keyName = null,
                        element = element[idx],
                        path = "$path[$idx]",
                        depth = depth + 1,
                        collapsedNodes = collapsedNodes,
                        palette = palette,
                        arrayIndex = idx,
                    )
                }
                if (count > limit) {
                    Text(
                        text = "… (${count - limit} more items)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .jsonTreeIndentGuides(depth = depth + 1, palette = palette)
                            .padding(start = indentPadding + JSON_TREE_INDENT_STEP, top = 2.dp, bottom = 2.dp),
                    )
                }
            }
        }
        is JsonNull -> {
            val label = buildAnnotatedString {
                if (keyName != null) {
                    pushStyle(SpanStyle(color = palette.success))
                    append(text = "\"$keyName\"")
                    pop()
                    pushStyle(SpanStyle(color = palette.onSurface))
                    append(text = ": ")
                    pop()
                } else if (arrayIndex != null) {
                    pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                    append(text = "[$arrayIndex] ")
                    pop()
                }
                pushStyle(SpanStyle(color = palette.error, fontWeight = FontWeight.SemiBold))
                append(text = "null")
                pop()
            }
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .jsonTreeIndentGuides(depth = depth, palette = palette)
                    .padding(start = indentPadding, top = 2.dp, bottom = 2.dp),
            )
        }
        is JsonPrimitive -> {
            val isBool = !element.isString && (element.content == "true" || element.content == "false")
            val valueColor = when {
                element.isString -> palette.primary
                isBool -> palette.primary
                else -> palette.warning
            }
            val label = buildAnnotatedString {
                if (keyName != null) {
                    pushStyle(SpanStyle(color = palette.success))
                    append(text = "\"$keyName\"")
                    pop()
                    pushStyle(SpanStyle(color = palette.onSurface))
                    append(text = ": ")
                    pop()
                } else if (arrayIndex != null) {
                    pushStyle(SpanStyle(color = palette.onSurfaceVariant))
                    append(text = "[$arrayIndex] ")
                    pop()
                }
                pushStyle(
                    SpanStyle(
                        color = valueColor,
                        fontWeight = if (isBool) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                )
                append(text = if (element.isString) "\"${element.content}\"" else element.content)
                pop()
            }
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .jsonTreeIndentGuides(depth = depth, palette = palette)
                    .padding(start = indentPadding, top = 2.dp, bottom = 2.dp),
            )
        }
    }
}

private const val VIEW_PREVIEW_JSON =
    """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dabda827434","name":"BD20008376"},"place":[{"id":"latitude","name":"23.8305781"},{"id":"longitude","name":"90.4148962"}]}"""

@Preview(name = "CommonJsonTreeView — Light", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CommonJsonTreeViewLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val sample = remember { Json.parseToJsonElement(string = VIEW_PREVIEW_JSON) }
        val collapsedNodes = remember { mutableStateMapOf<String, Boolean>() }
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = jsonTreeContainerColor(palette = LocalAppTracePalette.current),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            CommonJsonTreeView(
                element = sample,
                collapsedNodes = collapsedNodes,
                palette = LocalAppTracePalette.current,
                modifier = Modifier.padding(all = 12.dp),
            )
        }
    }
}

@Preview(name = "CommonJsonTreeView — Dark", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CommonJsonTreeViewDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val sample = remember { Json.parseToJsonElement(string = VIEW_PREVIEW_JSON) }
        val collapsedNodes = remember { mutableStateMapOf<String, Boolean>() }
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = jsonTreeContainerColor(palette = LocalAppTracePalette.current),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            CommonJsonTreeView(
                element = sample,
                collapsedNodes = collapsedNodes,
                palette = LocalAppTracePalette.current,
                modifier = Modifier.padding(all = 12.dp),
            )
        }
    }
}
