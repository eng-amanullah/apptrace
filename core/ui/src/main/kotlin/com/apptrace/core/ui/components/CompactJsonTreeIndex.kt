package com.apptrace.core.ui.components

import com.apptrace.core.common.constants.AppTraceConstants

private const val BLOCK_SIZE = AppTraceConstants.COMPACT_JSON_BLOCK_SIZE
private const val BLOCK_MASK = BLOCK_SIZE - 1
private const val BLOCK_SHIFT = 14

internal const val COMPACT_NODE_OBJECT: Byte = 0
internal const val COMPACT_NODE_ARRAY: Byte = 1
internal const val COMPACT_NODE_STRING: Byte = 2
internal const val COMPACT_NODE_NUMBER: Byte = 3
internal const val COMPACT_NODE_BOOLEAN: Byte = 4
internal const val COMPACT_NODE_NULL: Byte = 5
internal const val COMPACT_NODE_MAX_DEPTH: Byte = 6

private const val TYPE_MASK = 0x07
internal const val FLAG_OBJECT_ARRAY = 0x08
internal const val FLAG_HAS_ESCAPES = 0x10
internal const val FLAG_BOOL_TRUE = 0x20

/**
 * Memory-compact, block-allocated representation of a parsed JSON tree backed directly by the
 * original [raw] JSON string. Uses ~22 bytes per node (no `JsonElement` AST or per-row path
 * strings), allowing multi-megabyte payloads to load completely on constrained Android heaps.
 */
class CompactJsonTreeIndex internal constructor(
    val raw: String,
    val nodeCount: Int,
    internal val typeFlagsBlocks: List<ByteArray>,
    internal val depthBlocks: List<ByteArray>,
    internal val keyStartBlocks: List<IntArray>,
    internal val keyLenBlocks: List<IntArray>,
    internal val valStartBlocks: List<IntArray>,
    internal val valLenOrCountBlocks: List<IntArray>,
    internal val skipToBlocks: List<IntArray>,
    internal val openContainerIndices: IntArray = IntArray(0),
    internal val openChildCounts: IntArray = IntArray(0),
) {
    fun nodeType(index: Int): Byte {
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        return (typeFlagsBlocks[block][offset].toInt() and TYPE_MASK).toByte()
    }

    fun isObjectArray(index: Int): Boolean {
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        return (typeFlagsBlocks[block][offset].toInt() and FLAG_OBJECT_ARRAY) != 0
    }

    fun hasEscapes(index: Int): Boolean {
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        return (typeFlagsBlocks[block][offset].toInt() and FLAG_HAS_ESCAPES) != 0
    }

    fun boolValue(index: Int): Boolean {
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        return (typeFlagsBlocks[block][offset].toInt() and FLAG_BOOL_TRUE) != 0
    }

    fun depth(index: Int): Int {
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        return depthBlocks[block][offset].toInt() and 0xFF
    }

    /**
     * Returns the object key name for [index], or `null` for the root node and array elements.
     */
    fun keyName(index: Int): String? {
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        val start = keyStartBlocks[block][offset]
        if (start < 0) return null
        val len = keyLenBlocks[block][offset]
        return if (hasEscapes(index = index)) {
            unescapeJsonRange(raw = raw, start = start, length = len)
        } else {
            raw.substring(startIndex = start, endIndex = start + len)
        }
    }

    /**
     * Returns the 0-based array index when [index] is a direct element of a JSON array,
     * or `null` otherwise. Encoded in negative `keyStart` slots (`-2 -> 0`, `-3 -> 1`, ...).
     */
    fun arrayIndex(index: Int): Int? {
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        val start = keyStartBlocks[block][offset]
        return if (start <= -2) -(start + 2) else null
    }

    fun isContainer(index: Int): Boolean {
        val type = nodeType(index = index)
        return type == COMPACT_NODE_OBJECT || type == COMPACT_NODE_ARRAY
    }

    /** Returns `true` when the node at [index] is a JSON object. */
    fun isObject(index: Int): Boolean = nodeType(index = index) == COMPACT_NODE_OBJECT

    fun childCount(index: Int): Int {
        if (openContainerIndices.isNotEmpty()) {
            for (i in openContainerIndices.indices) {
                if (openContainerIndices[i] == index) return openChildCounts[i]
            }
        }
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        return valLenOrCountBlocks[block][offset]
    }

    /**
     * Node index immediately following the entire subtree rooted at [index], enabling O(1) skips
     * over collapsed containers during visibility scans.
     */
    fun skipTo(index: Int): Int {
        if (openContainerIndices.isNotEmpty()) {
            for (i in openContainerIndices.indices) {
                if (openContainerIndices[i] == index) return nodeCount
            }
        }
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        return skipToBlocks[block][offset].coerceAtMost(maximumValue = nodeCount)
    }

    /** Returns the unescaped primitive value string for copying or display. */
    fun rawPrimitiveValue(index: Int): String {
        return when (nodeType(index = index)) {
            COMPACT_NODE_STRING -> {
                val block = index ushr BLOCK_SHIFT
                val offset = index and BLOCK_MASK
                val start = valStartBlocks[block][offset]
                val len = valLenOrCountBlocks[block][offset]
                if (hasEscapes(index = index)) {
                    unescapeJsonRange(raw = raw, start = start, length = len)
                } else {
                    raw.substring(startIndex = start, endIndex = start + len)
                }
            }
            COMPACT_NODE_NUMBER -> {
                val block = index ushr BLOCK_SHIFT
                val offset = index and BLOCK_MASK
                val start = valStartBlocks[block][offset]
                val len = valLenOrCountBlocks[block][offset]
                raw.substring(startIndex = start, endIndex = start + len)
            }
            COMPACT_NODE_BOOLEAN -> if (boolValue(index = index)) "true" else "false"
            COMPACT_NODE_NULL -> "null"
            COMPACT_NODE_MAX_DEPTH -> "… (max depth reached)"
            else -> ""
        }
    }

    /** Returns `true` when [query] matches the key or primitive value at [index] without allocating. */
    fun matchesQuery(index: Int, query: String): Boolean {
        if (query.isEmpty()) return false
        val block = index ushr BLOCK_SHIFT
        val offset = index and BLOCK_MASK
        val keyStart = keyStartBlocks[block][offset]
        if (keyStart >= 0) {
            val keyLen = keyLenBlocks[block][offset]
            if (containsIgnoreCaseRange(source = raw, start = keyStart, length = keyLen, query = query)) {
                return true
            }
        }
        return when (nodeType(index = index)) {
            COMPACT_NODE_STRING, COMPACT_NODE_NUMBER -> {
                val valStart = valStartBlocks[block][offset]
                val valLen = valLenOrCountBlocks[block][offset]
                containsIgnoreCaseRange(source = raw, start = valStart, length = valLen, query = query)
            }
            COMPACT_NODE_BOOLEAN -> {
                val text = if (boolValue(index = index)) "true" else "false"
                text.contains(other = query, ignoreCase = true)
            }
            COMPACT_NODE_NULL -> "null".contains(other = query, ignoreCase = true)
            else -> false
        }
    }

    /** Returns a compact visible row mapping, or `null` when all nodes are visible (identity map). */
    fun buildVisibleNodeIndices(
        defaultCollapsed: Boolean,
        overrides: Map<Int, Boolean>,
    ): IntArray? {
        if (nodeCount == 0) return IntArray(0)
        if (!defaultCollapsed && overrides.isEmpty()) return null
        val out = IntArrayBuilder(initialCapacity = if (defaultCollapsed) 32 else nodeCount.coerceAtMost(maximumValue = 4_096))
        var i = 0
        while (i < nodeCount) {
            out.add(value = i)
            if (isContainer(index = i)) {
                val isCollapsed = overrides[i] ?: defaultCollapsed
                i = if (isCollapsed) skipTo(index = i) else i + 1
            } else {
                i++
            }
        }
        return out.toArray()
    }

    /** Returns true when every container node is currently expanded. */
    fun areAllContainersExpanded(
        defaultCollapsed: Boolean,
        overrides: Map<Int, Boolean>,
    ): Boolean {
        if (nodeCount == 0) return true
        if (defaultCollapsed) {
            val maxScan = nodeCount.coerceAtMost(maximumValue = AppTraceConstants.JSON_TREE_MAX_COLLECT_PATHS)
            for (i in 0 until maxScan) {
                if (isContainer(index = i) && childCount(index = i) > 0 && overrides[i] != false) {
                    return false
                }
            }
            return true
        }
        return overrides.values.none { it }
    }

    /** Returns matching row indices within the currently visible tree rows. */
    fun findMatchingRowIndices(
        query: String,
        visibleIndices: IntArray?,
    ): IntArray {
        val clean = query.trim()
        if (clean.isEmpty() || nodeCount == 0) return IntArray(0)
        val out = IntArrayBuilder(initialCapacity = 32)
        if (visibleIndices == null) {
            for (i in 0 until nodeCount) {
                if (matchesQuery(index = i, query = clean)) {
                    out.add(value = i)
                }
            }
        } else {
            for (rowIdx in visibleIndices.indices) {
                if (matchesQuery(index = visibleIndices[rowIdx], query = clean)) {
                    out.add(value = rowIdx)
                }
            }
        }
        return out.toArray()
    }

    /** Returns `true` when [index] is a container still waiting for its closing token while streaming. */
    fun isOpenContainer(index: Int): Boolean {
        if (openContainerIndices.isEmpty()) return false
        for (i in openContainerIndices.indices) {
            if (openContainerIndices[i] == index) return true
        }
        return false
    }

    /**
     * Builds a short inline preview of an object's first primitive child (e.g. `"id": "POQ-88413"`)
     * for collapsed rows in formatted JSON Text view.
     */
    fun firstPrimitivePreview(
        containerIndex: Int,
        maxValueChars: Int = AppTraceConstants.JSON_PREVIEW_VALUE_MAX_CHARS,
    ): String? {
        if (nodeType(index = containerIndex) != COMPACT_NODE_OBJECT) return null
        if (childCount(index = containerIndex) <= 0) return null
        val firstChild = containerIndex + 1
        if (firstChild >= nodeCount || isContainer(index = firstChild)) return null
        val key = keyName(index = firstChild) ?: return null
        val nodeType = nodeType(index = firstChild)
        val rawVal = rawPrimitiveValue(index = firstChild)
        val truncatedVal = if (rawVal.length > maxValueChars) {
            "${rawVal.take(n = maxValueChars)}…"
        } else {
            rawVal
        }
        val formattedVal = if (nodeType == COMPACT_NODE_STRING) "\"$truncatedVal\"" else truncatedVal
        return "\"$key\": $formattedVal"
    }

    /**
     * Builds flat rows (including closing braces/brackets and trailing commas) for formatted
     * collapsible JSON Text view backed directly by this compact index.
     */
    fun buildTextRows(
        defaultCollapsed: Boolean,
        overrides: Map<Int, Boolean>,
    ): CompactTextRows {
        if (nodeCount == 0) {
            return CompactTextRows(
                nodeIndices = IntArray(0),
                rowKinds = ByteArray(0),
                depths = ByteArray(0),
            )
        }
        val initialCap = if (defaultCollapsed) 32 else nodeCount.coerceAtMost(maximumValue = 262_144)
        val outIndices = IntArrayBuilder(initialCapacity = initialCap)
        val outKinds = ByteArrayBuilder(initialCapacity = initialCap)
        val outDepths = ByteArrayBuilder(initialCapacity = initialCap)

        val closeNodes = IntArrayBuilder(initialCapacity = 32)
        val closeDepths = IntArrayBuilder(initialCapacity = 32)
        val closeEnds = IntArrayBuilder(initialCapacity = 32)
        val closeFlags = ByteArrayBuilder(initialCapacity = 32) // bit 0 = isObject, bit 1 = hasComma

        fun emitClosingRow() {
            val cNode = closeNodes.pop()
            val cDepth = closeDepths.pop()
            closeEnds.pop()
            val flags = closeFlags.pop().toInt()
            if (isOpenContainer(index = cNode)) return
            val isObj = (flags and 1) != 0
            val hasComma = (flags and 2) != 0
            val kind = when {
                isObj && hasComma -> TEXT_ROW_CLOSE_OBJECT_WITH_COMMA
                isObj -> TEXT_ROW_CLOSE_OBJECT
                hasComma -> TEXT_ROW_CLOSE_ARRAY_WITH_COMMA
                else -> TEXT_ROW_CLOSE_ARRAY
            }
            outIndices.add(value = cNode)
            outKinds.add(value = kind)
            outDepths.add(value = cDepth.toByte())
        }

        var i = 0
        while (i < nodeCount) {
            while (closeEnds.isNotEmpty() && i >= closeEnds.peek()) {
                emitClosingRow()
            }
            val nextSibling = skipTo(index = i)
            val hasNextSibling = closeEnds.isNotEmpty() && nextSibling < closeEnds.peek()
            val rowDepth = depth(index = i).toByte()
            if (isContainer(index = i)) {
                val count = childCount(index = i)
                val isCollapsed = overrides[i] ?: defaultCollapsed
                val isObj = nodeType(index = i) == COMPACT_NODE_OBJECT
                if (count == 0 || isCollapsed) {
                    outIndices.add(value = i)
                    outKinds.add(value = if (hasNextSibling) TEXT_ROW_NODE_WITH_COMMA else TEXT_ROW_NODE)
                    outDepths.add(value = rowDepth)
                    i = nextSibling
                } else {
                    outIndices.add(value = i)
                    outKinds.add(value = TEXT_ROW_NODE)
                    outDepths.add(value = rowDepth)
                    closeNodes.push(value = i)
                    closeDepths.push(value = depth(index = i))
                    closeEnds.push(value = nextSibling)
                    val flag = (if (isObj) 1 else 0) or (if (hasNextSibling) 2 else 0)
                    closeFlags.push(value = flag.toByte())
                    i++
                }
            } else {
                outIndices.add(value = i)
                outKinds.add(value = if (hasNextSibling) TEXT_ROW_NODE_WITH_COMMA else TEXT_ROW_NODE)
                outDepths.add(value = rowDepth)
                i++
            }
        }
        while (closeEnds.isNotEmpty()) {
            emitClosingRow()
        }
        return CompactTextRows(
            nodeIndices = outIndices.toArray(),
            rowKinds = outKinds.toArray(),
            depths = outDepths.toArray(),
        )
    }

    /** Returns matching row indices within [textRows] skipping synthetic closing brace rows. */
    fun findMatchingTextRowIndices(
        query: String,
        textRows: CompactTextRows,
    ): IntArray {
        val clean = query.trim()
        if (clean.isEmpty() || textRows.size == 0) return IntArray(0)
        val out = IntArrayBuilder(initialCapacity = 32)
        for (rowIdx in 0 until textRows.size) {
            val kind = textRows.kind(rowIndex = rowIdx)
            if (kind == TEXT_ROW_NODE || kind == TEXT_ROW_NODE_WITH_COMMA) {
                if (matchesQuery(index = textRows.nodeIndex(rowIndex = rowIdx), query = clean)) {
                    out.add(value = rowIdx)
                }
            }
        }
        return out.toArray()
    }
}

/**
 * Snapshot emitted while progressively indexing a JSON payload in background chunks.
 */
data class CompactJsonTreeState(
    val isLoading: Boolean = false,
    val isComplete: Boolean = true,
    val isInvalidJson: Boolean = false,
    val bytesProcessed: Int = 0,
    val totalBytes: Int = 0,
    val index: CompactJsonTreeIndex? = null,
) {
    val progress: Float
        get() = if (totalBytes <= 0) {
            if (isComplete) 1f else 0f
        } else {
            (bytesProcessed.toFloat() / totalBytes.toFloat()).coerceIn(minimumValue = 0f, maximumValue = 1f)
        }
}

private class IntArrayBuilder(initialCapacity: Int) {
    private var data = IntArray(initialCapacity.coerceAtLeast(minimumValue = 16))
    private var size = 0

    fun isNotEmpty(): Boolean = size > 0

    fun add(value: Int) {
        if (size == data.size) {
            data = data.copyOf(newSize = data.size * 2)
        }
        data[size++] = value
    }

    fun push(value: Int) = add(value = value)
    fun pop(): Int = data[--size]
    fun peek(): Int = data[size - 1]

    fun toArray(): IntArray = if (size == data.size) data else data.copyOf(newSize = size)
}

private class ByteArrayBuilder(initialCapacity: Int) {
    private var data = ByteArray(initialCapacity.coerceAtLeast(minimumValue = 16))
    private var size = 0

    fun add(value: Byte) {
        if (size == data.size) {
            data = data.copyOf(newSize = data.size * 2)
        }
        data[size++] = value
    }

    fun push(value: Byte) = add(value = value)
    fun pop(): Byte = data[--size]

    fun toArray(): ByteArray = if (size == data.size) data else data.copyOf(newSize = size)
}

internal fun containsIgnoreCaseRange(
    source: String,
    start: Int,
    length: Int,
    query: String,
): Boolean {
    val qLen = query.length
    if (qLen == 0) return true
    if (qLen > length) return false
    val firstLower = query[0].lowercaseChar()
    val firstUpper = query[0].uppercaseChar()
    val maxStart = start + length - qLen
    for (i in start..maxStart) {
        val ch = source[i]
        if (ch == firstLower || ch == firstUpper) {
            if (source.regionMatches(thisOffset = i, other = query, otherOffset = 0, length = qLen, ignoreCase = true)) {
                return true
            }
        }
    }
    return false
}

internal fun unescapeJsonRange(raw: String, start: Int, length: Int): String {
    val end = start + length
    val sb = StringBuilder(length)
    var i = start
    while (i < end) {
        val ch = raw[i]
        if (ch == '\\' && i + 1 < end) {
            val next = raw[i + 1]
            when (next) {
                '"' -> sb.append('"')
                '\\' -> sb.append('\\')
                '/' -> sb.append('/')
                'b' -> sb.append('\b')
                'f' -> sb.append('\u000C')
                'n' -> sb.append('\n')
                'r' -> sb.append('\r')
                't' -> sb.append('\t')
                'u' -> {
                    if (i + 5 < end) {
                        val hex = raw.substring(startIndex = i + 2, endIndex = i + 6)
                        val code = hex.toIntOrNull(radix = 16)
                        if (code != null) {
                            sb.append(code.toChar())
                            i += 6
                            continue
                        }
                    }
                    sb.append(next)
                }
                else -> sb.append(next)
            }
            i += 2
        } else {
            sb.append(ch)
            i++
        }
    }
    return sb.toString()
}
