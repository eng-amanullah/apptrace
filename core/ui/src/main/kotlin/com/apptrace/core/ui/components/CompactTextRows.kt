package com.apptrace.core.ui.components

internal const val TEXT_ROW_NODE: Byte = 0
internal const val TEXT_ROW_NODE_WITH_COMMA: Byte = 1
internal const val TEXT_ROW_CLOSE_OBJECT: Byte = 2
internal const val TEXT_ROW_CLOSE_OBJECT_WITH_COMMA: Byte = 3
internal const val TEXT_ROW_CLOSE_ARRAY: Byte = 4
internal const val TEXT_ROW_CLOSE_ARRAY_WITH_COMMA: Byte = 5

/**
 * Compact flat row projection for formatted collapsible JSON Text view backed by [CompactJsonTreeIndex].
 * Stores ~6 bytes per row so multi-megabyte payloads render closing braces and trailing commas cleanly.
 */
class CompactTextRows internal constructor(
    val nodeIndices: IntArray,
    val rowKinds: ByteArray,
    val depths: ByteArray,
) {
    val size: Int get() = nodeIndices.size

    fun nodeIndex(rowIndex: Int): Int = nodeIndices[rowIndex]
    fun kind(rowIndex: Int): Byte = rowKinds[rowIndex]
    fun depth(rowIndex: Int): Int = depths[rowIndex].toInt() and 0xFF
}
