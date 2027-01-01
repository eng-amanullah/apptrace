package com.apptrace.core.ui

import com.apptrace.core.ui.components.COMPACT_NODE_ARRAY
import com.apptrace.core.ui.components.COMPACT_NODE_BOOLEAN
import com.apptrace.core.ui.components.COMPACT_NODE_MAX_DEPTH
import com.apptrace.core.ui.components.COMPACT_NODE_NULL
import com.apptrace.core.ui.components.COMPACT_NODE_NUMBER
import com.apptrace.core.ui.components.COMPACT_NODE_OBJECT
import com.apptrace.core.ui.components.COMPACT_NODE_STRING
import com.apptrace.core.ui.components.CompactJsonTreeParser
import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.core.ui.components.MAX_JSON_TREE_DEPTH
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactJsonTreeParserTest {

    @Test
    fun parsesObjectsArraysPrimitivesAndEscapesAccurately() = runBlocking {
        val json = """{"str":"hi \"there\"\n\u0041","num":-12.5e+2,"ok":true,"off":false,"empty":null,"arr":[{"id":1},{"id":2}],"mixed":[{"id":1},2]}"""
        val state = CompactJsonTreeParser.parseStreaming(raw = json, yieldMillis = 0L)

        assertTrue(state.isComplete)
        assertFalse(state.isInvalidJson)
        val idx = state.index!!
        assertEquals(COMPACT_NODE_OBJECT, idx.nodeType(0))
        assertEquals(7, idx.childCount(0))

        // Key/value checks
        assertEquals("str", idx.keyName(1))
        assertEquals(COMPACT_NODE_STRING, idx.nodeType(1))
        assertEquals("hi \"there\"\nA", idx.rawPrimitiveValue(1))

        assertEquals("num", idx.keyName(2))
        assertEquals(COMPACT_NODE_NUMBER, idx.nodeType(2))
        assertEquals("-12.5e+2", idx.rawPrimitiveValue(2))

        assertEquals("ok", idx.keyName(3))
        assertEquals(COMPACT_NODE_BOOLEAN, idx.nodeType(3))
        assertEquals("true", idx.rawPrimitiveValue(3))

        assertEquals("off", idx.keyName(4))
        assertEquals("false", idx.rawPrimitiveValue(4))

        assertEquals("empty", idx.keyName(5))
        assertEquals(COMPACT_NODE_NULL, idx.nodeType(5))
        assertEquals("null", idx.rawPrimitiveValue(5))

        // Object array detection
        assertEquals("arr", idx.keyName(6))
        assertEquals(COMPACT_NODE_ARRAY, idx.nodeType(6))
        assertEquals(2, idx.childCount(6))
        assertTrue(idx.isObjectArray(6))
        assertEquals(0, idx.arrayIndex(7))
        assertEquals(1, idx.arrayIndex(9))

        val mixedIdx = idx.skipTo(6)
        assertEquals("mixed", idx.keyName(mixedIdx))
        assertFalse(idx.isObjectArray(mixedIdx))
    }

    @Test
    fun handlesEmptyContainersAndRejectsInvalidJson() = runBlocking {
        val emptyObj = CompactJsonTreeParser.parseStreaming(raw = "  {}  ", yieldMillis = 0L)
        assertFalse(emptyObj.isInvalidJson)
        assertEquals(1, emptyObj.index!!.nodeCount)
        assertEquals(0, emptyObj.index.childCount(0))

        val emptyArr = CompactJsonTreeParser.parseStreaming(raw = "[]", yieldMillis = 0L)
        assertFalse(emptyArr.isInvalidJson)
        assertEquals(1, emptyArr.index!!.nodeCount)
        assertFalse(emptyArr.index.isObjectArray(0))

        val invalidSamples = listOf(
            "",
            "   ",
            "plain text",
            "{broken",
            "[1,]",
            """{"a":1,}""",
            """{"a":1} trailing""",
            """{"a":"unterminated}""",
        )
        invalidSamples.forEach { sample ->
            val result = CompactJsonTreeParser.parseStreaming(raw = sample, yieldMillis = 0L)
            assertTrue("Expected invalid for '$sample'", result.isInvalidJson)
            assertNull(result.index)
        }
    }

    @Test
    fun guardsDeepNestingWithoutStackOverflow() = runBlocking {
        val depth = 200
        val deepJson = buildString {
            repeat(times = depth) { append("""{"n":""") }
            append(""""leaf"""")
            repeat(times = depth) { append('}') }
        }
        val state = CompactJsonTreeParser.parseStreaming(
            raw = deepJson,
            maxDepth = MAX_JSON_TREE_DEPTH,
            yieldMillis = 0L,
        )
        assertFalse(state.isInvalidJson)
        val idx = state.index!!
        val hasMaxDepthNode = (0 until idx.nodeCount).any { idx.nodeType(it) == COMPACT_NODE_MAX_DEPTH }
        assertTrue(hasMaxDepthNode)
    }

    @Test
    fun collapseSkipSearchAndExpandAllWorkCorrectly() = runBlocking {
        val json = """{"a":{"x":1,"y":"Alpha"},"b":[10,20,30],"c":"alpha"}"""
        val idx = CompactJsonTreeParser.parseStreaming(raw = json, yieldMillis = 0L).index!!

        // Identity mapping when expanded.
        assertNull(idx.buildVisibleNodeIndices(defaultCollapsed = false, overrides = emptyMap()))
        assertTrue(idx.areAllContainersExpanded(defaultCollapsed = false, overrides = emptyMap()))

        // Collapse "a" (node 1) -> skips nodes 2 and 3.
        val afterCollapseA = idx.buildVisibleNodeIndices(
            defaultCollapsed = false,
            overrides = mapOf(1 to true),
        )!!
        assertFalse(afterCollapseA.contains(2))
        assertFalse(afterCollapseA.contains(3))
        assertFalse(idx.areAllContainersExpanded(defaultCollapsed = false, overrides = mapOf(1 to true)))

        // Default collapsed -> only root visible.
        val onlyRoot = idx.buildVisibleNodeIndices(defaultCollapsed = true, overrides = emptyMap())!!
        assertEquals(1, onlyRoot.size)
        assertEquals(0, onlyRoot[0])

        // Case-insensitive search across all visible nodes vs collapsed view.
        val allMatches = idx.findMatchingRowIndices(query = "ALPHA", visibleIndices = null)
        assertEquals(2, allMatches.size)
        val collapsedMatches = idx.findMatchingRowIndices(query = "ALPHA", visibleIndices = afterCollapseA)
        assertEquals(1, collapsedMatches.size)
    }

    @Test
    fun streamingProgressEmitsMonotonicSnapshotsAndCompletesLargeCatalog() = runBlocking {
        val itemCount = 5_000
        val largeJson = buildString(capacity = itemCount * 160) {
            append("""{"status":true,"items":[""")
            for (i in 0 until itemCount) {
                if (i > 0) append(',')
                append("""{"id":"ITEM-$i","sku":"DEMO-$i","price":${(i % 500) + 10},"active":${i % 2 == 0},"tags":["a","b"]}""")
            }
            append("""],"totalCount":$itemCount}""")
        }
        val snapshots = mutableListOf<CompactJsonTreeState>()
        val finalState = CompactJsonTreeParser.parseStreaming(
            raw = largeJson,
            progressStepBytes = 65_536,
            yieldMillis = 0L,
            onProgress = { snap ->
                assertTrue(snap.isLoading)
                assertFalse(snap.isComplete)
                assertNotNull(snap.index)
                val snapIdx = snap.index!!
                // Every container's skipTo must be clamped safely within snapshot nodeCount.
                for (i in 0 until snapIdx.nodeCount) {
                    assertTrue(snapIdx.skipTo(i) <= snapIdx.nodeCount)
                }
                snapshots.add(snap)
            },
        )
        assertTrue("Expected multiple streaming progress snapshots", snapshots.size >= 3)
        var prevBytes = -1
        snapshots.forEach { snap ->
            assertTrue(snap.bytesProcessed >= prevBytes)
            prevBytes = snap.bytesProcessed
        }
        assertTrue(finalState.isComplete)
        assertFalse(finalState.isInvalidJson)
        assertEquals(largeJson.length, finalState.bytesProcessed)
        assertEquals(largeJson.length, finalState.totalBytes)
        val finalIdx = finalState.index!!
        assertEquals(3, finalIdx.childCount(0))
        // node 1 is "status", node 2 is "items"
        assertEquals("items", finalIdx.keyName(2))
        assertEquals(itemCount, finalIdx.childCount(2))
        assertTrue(finalIdx.isObjectArray(2))
    }

    @Test
    fun parseStreamingStopsImmediatelyWhenCancelled() = runBlocking {
        val largeJson = buildString {
            append("""{"items":[""")
            repeat(times = 2_000) { i ->
                if (i > 0) append(',')
                append("""{"id":$i,"name":"Item number $i for cancellation verification"}""")
            }
            append("]}")
        }
        var progressCount = 0
        var cancelled = false
        try {
            coroutineScope {
                CompactJsonTreeParser.parseStreaming(
                    raw = largeJson,
                    progressStepBytes = 8_192,
                    yieldMillis = 0L,
                    onProgress = {
                        progressCount++
                        if (progressCount == 2) {
                            this@coroutineScope.cancel(message = "User navigated back")
                        }
                    },
                )
            }
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue("Expected parser to throw CancellationException immediately", cancelled)
        assertEquals(2, progressCount)
    }

    @Test
    fun parseSyncMatchesParseStreaming() = runBlocking {
        val sample = """{"ok":true,"count":3,"items":[{"id":1,"name":"alpha"},{"id":2,"name":"beta"}]}"""
        val syncState = CompactJsonTreeParser.parseSync(raw = sample)
        val streamState = CompactJsonTreeParser.parseStreaming(raw = sample, yieldMillis = 0L)

        assertTrue(syncState.isComplete)
        assertEquals(streamState.isInvalidJson, syncState.isInvalidJson)
        assertEquals(streamState.index?.nodeCount, syncState.index?.nodeCount)
        assertEquals(sample.length, syncState.bytesProcessed)
        assertEquals(sample.length, syncState.totalBytes)
    }
}
