package com.apptrace.core.ui

import com.apptrace.core.ui.components.CompactJsonTreeParser
import com.apptrace.core.ui.components.TEXT_ROW_CLOSE_ARRAY
import com.apptrace.core.ui.components.TEXT_ROW_CLOSE_OBJECT
import com.apptrace.core.ui.components.TEXT_ROW_CLOSE_OBJECT_WITH_COMMA
import com.apptrace.core.ui.components.TEXT_ROW_NODE
import com.apptrace.core.ui.components.TEXT_ROW_NODE_WITH_COMMA
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for Text-mode row projection, inline collapsed previews, and search matching
 * over [com.apptrace.core.ui.components.CompactJsonTreeIndex].
 */
class CompactJsonTextRowsTest {

    @Test
    fun `buildTextRows emits closing braces and trailing commas accurately when expanded`() = runBlocking {
        val raw = """{"status":true,"items":[{"id":"POQ-1","price":10},{"id":"POQ-2"}]}"""
        val state = CompactJsonTreeParser.parseStreaming(raw = raw, yieldMillis = 0L)
        val index = requireNotNull(state.index)

        val rows = index.buildTextRows(defaultCollapsed = false, overrides = emptyMap())
        val kinds = rows.rowKinds.toList()

        assertEquals(
            listOf(
                TEXT_ROW_NODE, // {
                TEXT_ROW_NODE_WITH_COMMA, // "status": true,
                TEXT_ROW_NODE, // "items": [
                TEXT_ROW_NODE, // {
                TEXT_ROW_NODE_WITH_COMMA, // "id": "POQ-1",
                TEXT_ROW_NODE, // "price": 10
                TEXT_ROW_CLOSE_OBJECT_WITH_COMMA, // },
                TEXT_ROW_NODE, // {
                TEXT_ROW_NODE, // "id": "POQ-2"
                TEXT_ROW_CLOSE_OBJECT, // }
                TEXT_ROW_CLOSE_ARRAY, // ]
                TEXT_ROW_CLOSE_OBJECT, // }
            ),
            kinds,
        )
    }

    @Test
    fun `buildTextRows collapses object with comma and skips inner closing brace`() = runBlocking {
        val raw = """{"items":[{"id":"POQ-1","name":"Plan"},{"id":"POQ-2"}]}"""
        val state = CompactJsonTreeParser.parseStreaming(raw = raw, yieldMillis = 0L)
        val index = requireNotNull(state.index)

        // node 0: root, node 1: items array, node 2: items[0] object
        val rows = index.buildTextRows(defaultCollapsed = false, overrides = mapOf(2 to true))
        val kinds = rows.rowKinds.toList()

        assertEquals(
            listOf(
                TEXT_ROW_NODE, // {
                TEXT_ROW_NODE, // "items": [
                TEXT_ROW_NODE_WITH_COMMA, // { "id": "POQ-1", … 2 keys },
                TEXT_ROW_NODE, // {
                TEXT_ROW_NODE, // "id": "POQ-2"
                TEXT_ROW_CLOSE_OBJECT, // }
                TEXT_ROW_CLOSE_ARRAY, // ]
                TEXT_ROW_CLOSE_OBJECT, // }
            ),
            kinds,
        )
    }

    @Test
    fun `firstPrimitivePreview returns truncated key value preview for objects only`() = runBlocking {
        val raw = """{"items":[{"id":"ABCDEFGHIJKLMNOPQRSTUVWXYZ123456"},{"nested":{}}],"empty":{}}"""
        val state = CompactJsonTreeParser.parseStreaming(raw = raw, yieldMillis = 0L)
        val index = requireNotNull(state.index)

        // node 2: first item object with long string id
        val preview = index.firstPrimitivePreview(containerIndex = 2, maxValueChars = 10)
        assertEquals("\"id\": \"ABCDEFGHIJ…\"", preview)

        // node 1: array -> null
        assertNull(index.firstPrimitivePreview(containerIndex = 1))

        // node 4: object whose first child is nested container -> null
        assertNull(index.firstPrimitivePreview(containerIndex = 4))
    }

    @Test
    fun `findMatchingTextRowIndices skips closing brace rows`() = runBlocking {
        val raw = """{"items":[{"id":"POQ-1"},{"id":"POQ-2"}]}"""
        val state = CompactJsonTreeParser.parseStreaming(raw = raw, yieldMillis = 0L)
        val index = requireNotNull(state.index)
        val rows = index.buildTextRows(defaultCollapsed = false, overrides = emptyMap())

        val matches = index.findMatchingTextRowIndices(query = "POQ-2", textRows = rows)
        assertEquals(1, matches.size)
        val matchedRow = matches[0]
        assertTrue(
            rows.kind(matchedRow) == TEXT_ROW_NODE ||
                rows.kind(matchedRow) == TEXT_ROW_NODE_WITH_COMMA,
        )
        assertEquals("POQ-2", index.rawPrimitiveValue(rows.nodeIndex(matchedRow)))
    }
}
