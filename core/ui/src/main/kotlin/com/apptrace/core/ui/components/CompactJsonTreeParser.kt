package com.apptrace.core.ui.components

import com.apptrace.core.common.constants.AppTraceConstants
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield

private const val BLOCK_SIZE = AppTraceConstants.COMPACT_JSON_BLOCK_SIZE
private const val BLOCK_MASK = BLOCK_SIZE - 1
private const val BLOCK_SHIFT = 14

private const val EXPECT_VALUE = 0
private const val EXPECT_KEY_OR_END = 1
private const val EXPECT_COLON = 2
private const val EXPECT_COMMA_OR_END = 3
private const val EXPECT_ARRAY_VALUE_OR_END = 4

/**
 * Iterative, zero-recursion, chunk-streaming JSON parser that builds a [CompactJsonTreeIndex]
 * directly over [raw] without creating `JsonElement` AST objects or per-row path strings.
 */
object CompactJsonTreeParser {

    /**
     * Synchronously parses [raw] into a [CompactJsonTreeState] without suspending or `runBlocking`.
     * Intended for small payloads (under `ASYNC_JSON_SYNC_THRESHOLD_CHARS`) and Compose previews.
     */
    fun parseSync(
        raw: String,
        maxDepth: Int = MAX_JSON_TREE_DEPTH,
    ): CompactJsonTreeState = parseCore(
        raw = raw,
        maxDepth = maxDepth,
        progressStepBytes = Int.MAX_VALUE,
        onChunk = { _, _ -> },
    )

    /**
     * Streams [raw] into compact index chunks, invoking [onProgress] periodically with live
     * snapshots so callers can display progress bars and render rows before parsing completes.
     */
    suspend fun parseStreaming(
        raw: String,
        maxDepth: Int = MAX_JSON_TREE_DEPTH,
        progressStepBytes: Int = AppTraceConstants.COMPACT_JSON_CHUNK_PROGRESS_BYTES,
        yieldMillis: Long = AppTraceConstants.COMPACT_JSON_CHUNK_YIELD_MS,
        onProgress: suspend (CompactJsonTreeState) -> Unit = {},
    ): CompactJsonTreeState = parseCore(
        raw = raw,
        maxDepth = maxDepth,
        progressStepBytes = progressStepBytes,
        onChunk = { pos, snapshot ->
            currentCoroutineContext().ensureActive()
            onProgress(
                CompactJsonTreeState(
                    isLoading = true,
                    isComplete = false,
                    bytesProcessed = pos.coerceAtMost(maximumValue = raw.length),
                    totalBytes = raw.length,
                    index = snapshot,
                ),
            )
            if (yieldMillis > 0L) {
                delay(timeMillis = yieldMillis)
            } else {
                yield()
            }
        },
    )

    private inline fun parseCore(
        raw: String,
        maxDepth: Int,
        progressStepBytes: Int,
        onChunk: (pos: Int, snapshot: CompactJsonTreeIndex) -> Unit,
    ): CompactJsonTreeState {
        val totalLen = raw.length
        if (totalLen == 0) {
            return CompactJsonTreeState(isLoading = false, isComplete = true, isInvalidJson = true)
        }
        val builder = CompactNodeBuilder(raw = raw)
        var pos = skipWhitespace(raw = raw, from = 0, len = totalLen)
        if (pos >= totalLen || (raw[pos] != '{' && raw[pos] != '[')) {
            return CompactJsonTreeState(
                isLoading = false,
                isComplete = true,
                isInvalidJson = true,
                bytesProcessed = totalLen,
                totalBytes = totalLen,
            )
        }

        val safeStep = progressStepBytes.coerceAtLeast(minimumValue = 4_096)
        var nextEmitAt = safeStep

        // Explicit container stack (avoids JVM StackOverflowError on deeply nested JSON).
        val containerNodes = IntArrayBuilderStack(initial = 32)
        val containerTypes = ByteArrayBuilderStack(initial = 32)
        val containerCounts = IntArrayBuilderStack(initial = 32)
        val containerAllObjects = BooleanArrayBuilderStack(initial = 32)

        var state = EXPECT_VALUE
        var pendingKeyStart = -1
        var pendingKeyLen = 0
        var pendingKeyEscaped = false

        try {
            while (true) {
                pos = skipWhitespace(raw = raw, from = pos, len = totalLen)
                if (pos >= totalLen) {
                    if (containerNodes.isEmpty() && state == EXPECT_COMMA_OR_END) break
                    return invalidState(totalLen = totalLen)
                }

                // Emit intermediate chunk progress while streaming huge payloads, and stop
                // immediately if the caller coroutine is cancelled (e.g. user pressed Back).
                if (progressStepBytes != Int.MAX_VALUE && pos >= nextEmitAt) {
                    val snapshot = builder.snapshot(
                        openNodes = containerNodes.toArray(),
                        openCounts = containerCounts.toArray(),
                    )
                    onChunk(pos, snapshot)
                    nextEmitAt = pos + safeStep
                }

                val ch = raw[pos]
                when (state) {
                    EXPECT_KEY_OR_END -> {
                        if (ch == '}') {
                            if (!containerNodes.isEmpty() && containerCounts.peek() > 0) {
                                return invalidState(totalLen = totalLen)
                            }
                            pos++
                            if (!closeContainer(
                                    builder = builder,
                                    expectedType = COMPACT_NODE_OBJECT,
                                    containerNodes = containerNodes,
                                    containerTypes = containerTypes,
                                    containerCounts = containerCounts,
                                    containerAllObjects = containerAllObjects,
                                )
                            ) {
                                return invalidState(totalLen = totalLen)
                            }
                            if (containerNodes.isEmpty()) {
                                pos = skipWhitespace(raw = raw, from = pos, len = totalLen)
                                if (pos != totalLen) return invalidState(totalLen = totalLen)
                                break
                            }
                            state = EXPECT_COMMA_OR_END
                        } else if (ch == '"') {
                            val strEnd = scanStringEnd(raw = raw, openQuotePos = pos, len = totalLen)
                            if (strEnd < 0) return invalidState(totalLen = totalLen)
                            pendingKeyStart = pos + 1
                            pendingKeyLen = strEnd - (pos + 1)
                            pendingKeyEscaped = hasBackslash(raw = raw, start = pendingKeyStart, length = pendingKeyLen)
                            pos = strEnd + 1
                            state = EXPECT_COLON
                        } else {
                            return invalidState(totalLen = totalLen)
                        }
                    }

                    EXPECT_COLON -> {
                        if (ch != ':') return invalidState(totalLen = totalLen)
                        pos++
                        state = EXPECT_VALUE
                    }

                    EXPECT_ARRAY_VALUE_OR_END -> {
                        if (ch == ']') {
                            pos++
                            if (!closeContainer(
                                    builder = builder,
                                    expectedType = COMPACT_NODE_ARRAY,
                                    containerNodes = containerNodes,
                                    containerTypes = containerTypes,
                                    containerCounts = containerCounts,
                                    containerAllObjects = containerAllObjects,
                                )
                            ) {
                                return invalidState(totalLen = totalLen)
                            }
                            if (containerNodes.isEmpty()) {
                                pos = skipWhitespace(raw = raw, from = pos, len = totalLen)
                                if (pos != totalLen) return invalidState(totalLen = totalLen)
                                break
                            }
                            state = EXPECT_COMMA_OR_END
                        } else {
                            state = EXPECT_VALUE
                            continue
                        }
                    }

                    EXPECT_COMMA_OR_END -> {
                        if (containerNodes.isEmpty()) {
                            return invalidState(totalLen = totalLen)
                        }
                        val parentType = containerTypes.peek()
                        when (ch) {
                            ',' -> {
                                pos++
                                state = if (parentType == COMPACT_NODE_OBJECT) {
                                    EXPECT_KEY_OR_END
                                } else {
                                    EXPECT_VALUE
                                }
                            }
                            '}' -> {
                                pos++
                                if (!closeContainer(
                                        builder = builder,
                                        expectedType = COMPACT_NODE_OBJECT,
                                        containerNodes = containerNodes,
                                        containerTypes = containerTypes,
                                        containerCounts = containerCounts,
                                        containerAllObjects = containerAllObjects,
                                    )
                                ) {
                                    return invalidState(totalLen = totalLen)
                                }
                                if (containerNodes.isEmpty()) {
                                    pos = skipWhitespace(raw = raw, from = pos, len = totalLen)
                                    if (pos != totalLen) return invalidState(totalLen = totalLen)
                                    break
                                }
                            }
                            ']' -> {
                                pos++
                                if (!closeContainer(
                                        builder = builder,
                                        expectedType = COMPACT_NODE_ARRAY,
                                        containerNodes = containerNodes,
                                        containerTypes = containerTypes,
                                        containerCounts = containerCounts,
                                        containerAllObjects = containerAllObjects,
                                    )
                                ) {
                                    return invalidState(totalLen = totalLen)
                                }
                                if (containerNodes.isEmpty()) {
                                    pos = skipWhitespace(raw = raw, from = pos, len = totalLen)
                                    if (pos != totalLen) return invalidState(totalLen = totalLen)
                                    break
                                }
                            }
                            else -> return invalidState(totalLen = totalLen)
                        }
                    }

                    EXPECT_VALUE -> {
                        val depth = containerNodes.size
                        val isArrayChild = !containerNodes.isEmpty() && containerTypes.peek() == COMPACT_NODE_ARRAY
                        val childIndex = if (isArrayChild) containerCounts.peek() else -1
                        val encodedKeyStart = when {
                            isArrayChild -> -(childIndex + 2)
                            pendingKeyStart >= 0 -> pendingKeyStart
                            else -> -1
                        }
                        val encodedKeyLen = if (isArrayChild) 0 else pendingKeyLen
                        val keyEscapedFlag = if (!isArrayChild && pendingKeyEscaped) FLAG_HAS_ESCAPES else 0

                        // Increment parent count when adding a child.
                        if (!containerNodes.isEmpty()) {
                            containerCounts.incrementTop()
                        }

                        // Clear object-array flag if this array element isn't an object.
                        if (isArrayChild && ch != '{') {
                            containerAllObjects.setTop(value = false)
                        }

                        // Guard deep nesting without throwing StackOverflowError.
                        if (depth >= maxDepth && (ch == '{' || ch == '[')) {
                            val skipEnd = skipBalancedContainer(raw = raw, start = pos, len = totalLen)
                            if (skipEnd < 0) return invalidState(totalLen = totalLen)
                            builder.add(
                                typeAndFlags = COMPACT_NODE_MAX_DEPTH.toInt() or keyEscapedFlag,
                                depth = depth.coerceAtMost(maximumValue = 255),
                                keyStart = encodedKeyStart,
                                keyLen = encodedKeyLen,
                                valStart = pos,
                                valLenOrCount = skipEnd - pos,
                            )
                            pos = skipEnd
                            pendingKeyStart = -1
                            pendingKeyLen = 0
                            pendingKeyEscaped = false
                            state = EXPECT_COMMA_OR_END
                            continue
                        }

                        when (ch) {
                            '{' -> {
                                val nodeIdx = builder.add(
                                    typeAndFlags = COMPACT_NODE_OBJECT.toInt() or keyEscapedFlag,
                                    depth = depth.coerceAtMost(maximumValue = 255),
                                    keyStart = encodedKeyStart,
                                    keyLen = encodedKeyLen,
                                    valStart = pos,
                                    valLenOrCount = 0,
                                )
                                containerNodes.push(value = nodeIdx)
                                containerTypes.push(value = COMPACT_NODE_OBJECT)
                                containerCounts.push(value = 0)
                                containerAllObjects.push(value = false)
                                pos++
                                pendingKeyStart = -1
                                pendingKeyLen = 0
                                pendingKeyEscaped = false
                                state = EXPECT_KEY_OR_END
                            }

                            '[' -> {
                                val nodeIdx = builder.add(
                                    typeAndFlags = COMPACT_NODE_ARRAY.toInt() or keyEscapedFlag,
                                    depth = depth.coerceAtMost(maximumValue = 255),
                                    keyStart = encodedKeyStart,
                                    keyLen = encodedKeyLen,
                                    valStart = pos,
                                    valLenOrCount = 0,
                                )
                                containerNodes.push(value = nodeIdx)
                                containerTypes.push(value = COMPACT_NODE_ARRAY)
                                containerCounts.push(value = 0)
                                containerAllObjects.push(value = true)
                                pos++
                                pendingKeyStart = -1
                                pendingKeyLen = 0
                                pendingKeyEscaped = false
                                state = EXPECT_ARRAY_VALUE_OR_END
                            }

                            '"' -> {
                                val strEnd = scanStringEnd(raw = raw, openQuotePos = pos, len = totalLen)
                                if (strEnd < 0) return invalidState(totalLen = totalLen)
                                val valStart = pos + 1
                                val valLen = strEnd - valStart
                                val valEscapedFlag = if (hasBackslash(raw = raw, start = valStart, length = valLen)) {
                                    FLAG_HAS_ESCAPES
                                } else {
                                    0
                                }
                                builder.add(
                                    typeAndFlags = COMPACT_NODE_STRING.toInt() or keyEscapedFlag or valEscapedFlag,
                                    depth = depth.coerceAtMost(maximumValue = 255),
                                    keyStart = encodedKeyStart,
                                    keyLen = encodedKeyLen,
                                    valStart = valStart,
                                    valLenOrCount = valLen,
                                )
                                pos = strEnd + 1
                                pendingKeyStart = -1
                                pendingKeyLen = 0
                                pendingKeyEscaped = false
                                state = EXPECT_COMMA_OR_END
                            }

                            't' -> {
                                if (!raw.startsWith(prefix = "true", startIndex = pos)) {
                                    return invalidState(totalLen = totalLen)
                                }
                                builder.add(
                                    typeAndFlags = COMPACT_NODE_BOOLEAN.toInt() or FLAG_BOOL_TRUE or keyEscapedFlag,
                                    depth = depth.coerceAtMost(maximumValue = 255),
                                    keyStart = encodedKeyStart,
                                    keyLen = encodedKeyLen,
                                    valStart = pos,
                                    valLenOrCount = 4,
                                )
                                pos += 4
                                pendingKeyStart = -1
                                pendingKeyLen = 0
                                pendingKeyEscaped = false
                                state = EXPECT_COMMA_OR_END
                            }

                            'f' -> {
                                if (!raw.startsWith(prefix = "false", startIndex = pos)) {
                                    return invalidState(totalLen = totalLen)
                                }
                                builder.add(
                                    typeAndFlags = COMPACT_NODE_BOOLEAN.toInt() or keyEscapedFlag,
                                    depth = depth.coerceAtMost(maximumValue = 255),
                                    keyStart = encodedKeyStart,
                                    keyLen = encodedKeyLen,
                                    valStart = pos,
                                    valLenOrCount = 5,
                                )
                                pos += 5
                                pendingKeyStart = -1
                                pendingKeyLen = 0
                                pendingKeyEscaped = false
                                state = EXPECT_COMMA_OR_END
                            }

                            'n' -> {
                                if (!raw.startsWith(prefix = "null", startIndex = pos)) {
                                    return invalidState(totalLen = totalLen)
                                }
                                builder.add(
                                    typeAndFlags = COMPACT_NODE_NULL.toInt() or keyEscapedFlag,
                                    depth = depth.coerceAtMost(maximumValue = 255),
                                    keyStart = encodedKeyStart,
                                    keyLen = encodedKeyLen,
                                    valStart = pos,
                                    valLenOrCount = 4,
                                )
                                pos += 4
                                pendingKeyStart = -1
                                pendingKeyLen = 0
                                pendingKeyEscaped = false
                                state = EXPECT_COMMA_OR_END
                            }

                            else -> {
                                if (ch == '-' || ch in '0'..'9') {
                                    val numEnd = scanNumberEnd(raw = raw, start = pos, len = totalLen)
                                    if (numEnd <= pos) return invalidState(totalLen = totalLen)
                                    builder.add(
                                        typeAndFlags = COMPACT_NODE_NUMBER.toInt() or keyEscapedFlag,
                                        depth = depth.coerceAtMost(maximumValue = 255),
                                        keyStart = encodedKeyStart,
                                        keyLen = encodedKeyLen,
                                        valStart = pos,
                                        valLenOrCount = numEnd - pos,
                                    )
                                    pos = numEnd
                                    pendingKeyStart = -1
                                    pendingKeyLen = 0
                                    pendingKeyEscaped = false
                                    state = EXPECT_COMMA_OR_END
                                } else {
                                    return invalidState(totalLen = totalLen)
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: OutOfMemoryError) {
            clearLargeJsonCache()
            return invalidState(totalLen = totalLen)
        }

        val finalIndex = builder.snapshot(openNodes = IntArray(0), openCounts = IntArray(0))
        return CompactJsonTreeState(
            isLoading = false,
            isComplete = true,
            isInvalidJson = false,
            bytesProcessed = totalLen,
            totalBytes = totalLen,
            index = finalIndex,
        )
    }

    private fun invalidState(totalLen: Int): CompactJsonTreeState =
        CompactJsonTreeState(
            isLoading = false,
            isComplete = true,
            isInvalidJson = true,
            bytesProcessed = totalLen,
            totalBytes = totalLen,
            index = null,
        )

    private fun closeContainer(
        builder: CompactNodeBuilder,
        expectedType: Byte,
        containerNodes: IntArrayBuilderStack,
        containerTypes: ByteArrayBuilderStack,
        containerCounts: IntArrayBuilderStack,
        containerAllObjects: BooleanArrayBuilderStack,
    ): Boolean {
        if (containerNodes.isEmpty() || containerTypes.peek() != expectedType) return false
        val nodeIdx = containerNodes.pop()
        containerTypes.pop()
        val count = containerCounts.pop()
        val allObjects = containerAllObjects.pop()
        builder.closeContainer(
            nodeIndex = nodeIdx,
            childCount = count,
            isObjectArray = (expectedType == COMPACT_NODE_ARRAY) && count > 0 && allObjects,
        )
        return true
    }

    private fun skipWhitespace(raw: String, from: Int, len: Int): Int {
        var i = from
        while (i < len) {
            val ch = raw[i]
            if (ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t') {
                i++
            } else {
                break
            }
        }
        return i
    }

    private fun scanStringEnd(raw: String, openQuotePos: Int, len: Int): Int {
        var i = openQuotePos + 1
        while (i < len) {
            val ch = raw[i]
            if (ch == '\\') {
                i += 2
            } else if (ch == '"') {
                return i
            } else {
                i++
            }
        }
        return -1
    }

    private fun hasBackslash(raw: String, start: Int, length: Int): Boolean {
        val end = start + length
        for (i in start until end) {
            if (raw[i] == '\\') return true
        }
        return false
    }

    private fun scanNumberEnd(raw: String, start: Int, len: Int): Int {
        var i = start
        if (i < len && raw[i] == '-') i++
        if (i >= len || raw[i] !in '0'..'9') return -1
        if (raw[i] == '0') {
            i++
        } else {
            while (i < len && raw[i] in '0'..'9') i++
        }
        if (i < len && raw[i] == '.') {
            i++
            if (i >= len || raw[i] !in '0'..'9') return -1
            while (i < len && raw[i] in '0'..'9') i++
        }
        if (i < len && (raw[i] == 'e' || raw[i] == 'E')) {
            i++
            if (i < len && (raw[i] == '+' || raw[i] == '-')) i++
            if (i >= len || raw[i] !in '0'..'9') return -1
            while (i < len && raw[i] in '0'..'9') i++
        }
        return i
    }

    private fun skipBalancedContainer(raw: String, start: Int, len: Int): Int {
        var i = start
        var depth = 0
        var inString = false
        while (i < len) {
            val ch = raw[i]
            if (inString) {
                if (ch == '\\') {
                    i += 2
                    continue
                }
                if (ch == '"') inString = false
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{', '[' -> depth++
                    '}', ']' -> {
                        depth--
                        if (depth == 0) return i + 1
                    }
                }
            }
            i++
        }
        return -1
    }
}

private class CompactNodeBuilder(private val raw: String) {
    private val typeFlagsBlocks = ArrayList<ByteArray>()
    private val depthBlocks = ArrayList<ByteArray>()
    private val keyStartBlocks = ArrayList<IntArray>()
    private val keyLenBlocks = ArrayList<IntArray>()
    private val valStartBlocks = ArrayList<IntArray>()
    private val valLenOrCountBlocks = ArrayList<IntArray>()
    private val skipToBlocks = ArrayList<IntArray>()
    private var size = 0

    fun add(
        typeAndFlags: Int,
        depth: Int,
        keyStart: Int,
        keyLen: Int,
        valStart: Int,
        valLenOrCount: Int,
    ): Int {
        val idx = size
        val block = idx ushr BLOCK_SHIFT
        val offset = idx and BLOCK_MASK
        if (block >= typeFlagsBlocks.size) {
            typeFlagsBlocks.add(ByteArray(BLOCK_SIZE))
            depthBlocks.add(ByteArray(BLOCK_SIZE))
            keyStartBlocks.add(IntArray(BLOCK_SIZE))
            keyLenBlocks.add(IntArray(BLOCK_SIZE))
            valStartBlocks.add(IntArray(BLOCK_SIZE))
            valLenOrCountBlocks.add(IntArray(BLOCK_SIZE))
            skipToBlocks.add(IntArray(BLOCK_SIZE))
        }
        typeFlagsBlocks[block][offset] = typeAndFlags.toByte()
        depthBlocks[block][offset] = depth.toByte()
        keyStartBlocks[block][offset] = keyStart
        keyLenBlocks[block][offset] = keyLen
        valStartBlocks[block][offset] = valStart
        valLenOrCountBlocks[block][offset] = valLenOrCount
        skipToBlocks[block][offset] = idx + 1
        size = idx + 1
        return idx
    }

    fun closeContainer(nodeIndex: Int, childCount: Int, isObjectArray: Boolean) {
        val block = nodeIndex ushr BLOCK_SHIFT
        val offset = nodeIndex and BLOCK_MASK
        valLenOrCountBlocks[block][offset] = childCount
        skipToBlocks[block][offset] = size
        if (isObjectArray) {
            typeFlagsBlocks[block][offset] = (typeFlagsBlocks[block][offset].toInt() or FLAG_OBJECT_ARRAY).toByte()
        }
    }

    fun snapshot(openNodes: IntArray, openCounts: IntArray): CompactJsonTreeIndex =
        CompactJsonTreeIndex(
            raw = raw,
            nodeCount = size,
            typeFlagsBlocks = typeFlagsBlocks.toList(),
            depthBlocks = depthBlocks.toList(),
            keyStartBlocks = keyStartBlocks.toList(),
            keyLenBlocks = keyLenBlocks.toList(),
            valStartBlocks = valStartBlocks.toList(),
            valLenOrCountBlocks = valLenOrCountBlocks.toList(),
            skipToBlocks = skipToBlocks.toList(),
            openContainerIndices = openNodes,
            openChildCounts = openCounts,
        )
}

private class IntArrayBuilderStack(initial: Int) {
    private var data = IntArray(initial)
    var size = 0
        private set

    fun isEmpty(): Boolean = size == 0
    fun push(value: Int) {
        if (size == data.size) data = data.copyOf(newSize = data.size * 2)
        data[size++] = value
    }
    fun pop(): Int = data[--size]
    fun peek(): Int = data[size - 1]
    fun incrementTop() {
        data[size - 1]++
    }
    fun toArray(): IntArray = data.copyOf(newSize = size)
}

private class ByteArrayBuilderStack(initial: Int) {
    private var data = ByteArray(initial)
    private var size = 0

    fun push(value: Byte) {
        if (size == data.size) data = data.copyOf(newSize = data.size * 2)
        data[size++] = value
    }
    fun pop(): Byte = data[--size]
    fun peek(): Byte = data[size - 1]
}

private class BooleanArrayBuilderStack(initial: Int) {
    private var data = BooleanArray(initial)
    private var size = 0

    fun push(value: Boolean) {
        if (size == data.size) data = data.copyOf(newSize = data.size * 2)
        data[size++] = value
    }
    fun pop(): Boolean = data[--size]
    fun setTop(value: Boolean) {
        data[size - 1] = value
    }
}
