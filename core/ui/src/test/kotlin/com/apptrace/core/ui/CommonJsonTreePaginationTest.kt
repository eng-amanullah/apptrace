package com.apptrace.core.ui

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.common.computeNextBodyVisibleChars
import com.apptrace.core.ui.components.JsonTreeLazyRow
import com.apptrace.core.ui.components.MAX_JSON_TREE_DEPTH
import com.apptrace.core.ui.components.clearLargeJsonCache
import com.apptrace.core.ui.components.collectCommonJsonContainerPaths
import com.apptrace.core.ui.components.computeChunkPageLimit
import com.apptrace.core.ui.components.computeNextTreePageLimit
import com.apptrace.core.ui.components.flattenJsonTreeRows
import com.apptrace.core.ui.components.isLikelyObjectArray
import com.apptrace.core.ui.components.jsonCacheKeyFor
import com.apptrace.core.ui.components.largeJsonCacheSize
import com.apptrace.core.ui.components.parseCommonJsonIfValid
import com.apptrace.core.ui.components.shouldAutoFetchShowMore
import com.apptrace.core.ui.components.splitTextIntoRawChunks
import com.apptrace.core.ui.components.tryFormatCommonPrettyJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommonJsonTreePaginationTest {

    @Test
    fun computeNextTreePageLimitRampsSmoothlyAndCompletesLargeArrayFast() {
        var shown = 50
        val total = 7_500
        var ticks = 0
        while (shown < total) {
            val next = computeNextTreePageLimit(shown = shown, total = total, pageSize = 50)
            assertTrue("Expected forward progress from $shown", next > shown)
            assertTrue("Expected clamp to $total", next <= total)
            shown = next
            ticks++
        }
        assertEquals(total, shown)
        assertTrue("Expected 7500 items to finish in <= 5 ticks, took $ticks", ticks <= 5)

        // Small array (120 items) finishes in a single tick.
        assertEquals(120, computeNextTreePageLimit(shown = 50, total = 120, pageSize = 50))
    }

    @Test
    fun computeNextTreePageLimitClampsEdgeCases() {
        assertEquals(10, computeNextTreePageLimit(shown = 10, total = 10, pageSize = 50))
        assertEquals(10, computeNextTreePageLimit(shown = 20, total = 10, pageSize = 50))
        assertEquals(400, computeNextTreePageLimit(shown = -5, total = 500, pageSize = 50))
        assertEquals(120, computeNextTreePageLimit(shown = 100, total = 120, pageSize = 50))
    }

    @Test
    fun computeNextBodyVisibleCharsRampsOneMegabyteFast() {
        var shown = 40_000
        val total = 1_000_000
        var ticks = 0
        while (shown < total) {
            val next = computeNextBodyVisibleChars(shown = shown, total = total)
            assertTrue("Expected forward progress from $shown", next > shown)
            assertTrue("Expected clamp to $total", next <= total)
            shown = next
            ticks++
        }
        assertEquals(total, shown)
        assertTrue("Expected 1 MB editor body to finish in <= 6 ticks, took $ticks", ticks <= 6)
        assertEquals(10, computeNextBodyVisibleChars(shown = 10, total = 10))
    }

    @Test
    fun flattenJsonTreeRowsPaginatesAndGuardsDeepNesting() {
        val items = (0 until 120).joinToString(separator = ",") { """{"id":$it}""" }
        val root = parseCommonJsonIfValid("""{"items":[$items]}""")!!
        val rows = mutableListOf<JsonTreeLazyRow>()

        val completed = flattenJsonTreeRows(
            keyName = null,
            element = root,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = rows,
        )
        assertTrue(completed)
        val showMore = rows.filterIsInstance<JsonTreeLazyRow.ShowMore>().single()
        assertEquals(AppTraceConstants.JSON_TREE_PAGE_SIZE, showMore.shown)
        assertEquals(120, showMore.total)

        // Build 200-level deeply nested JSON object to verify no StackOverflowError.
        var nested: kotlinx.serialization.json.JsonElement = JsonPrimitive("leaf")
        repeat(times = 200) {
            nested = JsonObject(mapOf("n" to nested))
        }
        val deepRows = mutableListOf<JsonTreeLazyRow>()
        val deepOk = flattenJsonTreeRows(
            keyName = null,
            element = nested,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = deepRows,
            maxDepth = MAX_JSON_TREE_DEPTH,
        )
        assertTrue(deepOk)
        assertTrue(deepRows.any { it is JsonTreeLazyRow.Primitive && it.element.content.contains("max depth") })

        val deepPaths = mutableListOf<String>()
        collectCommonJsonContainerPaths(element = nested, path = "$", out = deepPaths, maxPaths = 1000, maxDepth = 32)
        assertEquals(32, deepPaths.size)
    }

    @Test
    fun flattenJsonTreeRowsRespectsCollapsedNodesAndMaxRows() {
        val root = parseCommonJsonIfValid("""{"a":{"x":1,"y":2},"b":[1,2,3]}""")!!
        val collapsedRows = mutableListOf<JsonTreeLazyRow>()
        flattenJsonTreeRows(
            keyName = null,
            element = root,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = mapOf("$.a" to true, "$.b" to true),
            pageLimits = emptyMap(),
            out = collapsedRows,
        )
        // Expected: root start, a start (collapsed), b start (collapsed), root end.
        assertEquals(4, collapsedRows.size)

        val cappedRows = mutableListOf<JsonTreeLazyRow>()
        val completed = flattenJsonTreeRows(
            keyName = null,
            element = root,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = cappedRows,
            maxRows = 2,
        )
        assertEquals(false, completed)
        assertEquals(2, cappedRows.size)
    }

    @Test
    fun jsonCacheKeyForDistinguishesSamplesAcrossLargePayload() {
        val base = "a".repeat(2_000)
        val same = "a".repeat(2_000)
        val diffQuarter = base.substring(0, 500) + "X" + base.substring(501)
        val diffThreeQuarter = base.substring(0, 1_500) + "Y" + base.substring(1_501)
        val diffEnd = base.substring(0, 1_999) + "Z"

        val baseKey = jsonCacheKeyFor(base)
        assertEquals(baseKey, jsonCacheKeyFor(same))
        assertNotEquals(baseKey, jsonCacheKeyFor(diffQuarter))
        assertNotEquals(baseKey, jsonCacheKeyFor(diffThreeQuarter))
        assertNotEquals(baseKey, jsonCacheKeyFor(diffEnd))
    }

    @Test
    fun tryFormatCommonPrettyJsonRespectsMaxCharsGuard() {
        val compact = """{"a":1,"b":[2,3]}"""
        assertNotNull(tryFormatCommonPrettyJson(raw = compact, maxChars = 100))
        assertNull(tryFormatCommonPrettyJson(raw = compact, maxChars = 5))
        assertNull(tryFormatCommonPrettyJson(raw = "", maxChars = 100))
    }

    @Test
    fun splitTextIntoRawChunksPreservesExactTextAndOffsets() {
        assertTrue(splitTextIntoRawChunks("").isEmpty())

        val text = buildString {
            repeat(times = 30) { idx ->
                append("line-$idx-0123456789abcdef0123456789abcdef\n")
            }
        }
        val chunks = splitTextIntoRawChunks(text = text, chunkSize = 100, lookahead = 50)
        assertTrue(chunks.size > 1)
        assertEquals(text, chunks.joinToString(separator = "") { it.second })

        var expectedOffset = 0
        chunks.forEach { (offset, chunk) ->
            assertEquals(expectedOffset, offset)
            expectedOffset += chunk.length
        }
        assertEquals(text.length, expectedOffset)

        // Forced split with no newlines.
        val noNewline = "x".repeat(250)
        val forced = splitTextIntoRawChunks(text = noNewline, chunkSize = 100, lookahead = 20)
        assertEquals(listOf(0, 100, 200), forced.map { it.first })
        assertEquals(noNewline, forced.joinToString(separator = "") { it.second })

        // Small boundary cases.
        assertEquals(listOf(0 to "hi"), splitTextIntoRawChunks(text = "hi", chunkSize = 100, lookahead = 20))
        val exact = "a".repeat(100)
        assertEquals(listOf(0 to exact), splitTextIntoRawChunks(text = exact, chunkSize = 100, lookahead = 20))
    }

    @Test
    fun flattenJsonTreeRowsHandlesSmallAndEmptyContainers() {
        val emptyObj = parseCommonJsonIfValid("{}")!!
        val emptyObjRows = mutableListOf<JsonTreeLazyRow>()
        assertTrue(
            flattenJsonTreeRows(
                keyName = null,
                element = emptyObj,
                path = "$",
                depth = 0,
                isLast = true,
                collapsedNodes = emptyMap(),
                pageLimits = emptyMap(),
                out = emptyObjRows,
            ),
        )
        assertEquals(1, emptyObjRows.size)
        assertTrue(emptyObjRows.none { it is JsonTreeLazyRow.ShowMore })

        val emptyArr = parseCommonJsonIfValid("[]")!!
        val emptyArrRows = mutableListOf<JsonTreeLazyRow>()
        flattenJsonTreeRows(
            keyName = null,
            element = emptyArr,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = emptyArrRows,
        )
        assertEquals(1, emptyArrRows.size)

        val small = parseCommonJsonIfValid("""{"ok":true,"n":1}""")!!
        val smallRows = mutableListOf<JsonTreeLazyRow>()
        flattenJsonTreeRows(
            keyName = null,
            element = small,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = smallRows,
        )
        // Expected: root start, "ok", "n", root end.
        assertEquals(4, smallRows.size)
        assertTrue(smallRows.none { it is JsonTreeLazyRow.ShowMore })
    }

    @Test
    fun bigCatalogJsonAndOneMegabyteRawPayloadStayFastAndBounded() {
        val itemCount = 7_500
        val bigJson = buildString(capacity = itemCount * 96) {
            append("""{"total":$itemCount,"items":[""")
            for (i in 0 until itemCount) {
                if (i > 0) append(',')
                append("""{"id":"ITEM-$i","name":"Product $i","price":${(i % 900) + 99},"active":${i % 2 == 0}}""")
            }
            append("]}")
        }
        assertTrue("Expected > 500 KB payload, got ${bigJson.length}", bigJson.length > 500_000)

        // Pretty-print guard must skip oversized payload immediately.
        assertNull(tryFormatCommonPrettyJson(raw = bigJson))

        val parsed = parseCommonJsonIfValid(bigJson)
        assertNotNull(parsed)

        // Initial page should contain ShowMore for the 7,500-item array.
        val initialRows = mutableListOf<JsonTreeLazyRow>()
        flattenJsonTreeRows(
            keyName = null,
            element = parsed!!,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = initialRows,
        )
        val showMore = initialRows.filterIsInstance<JsonTreeLazyRow.ShowMore>().single()
        assertEquals(AppTraceConstants.JSON_TREE_PAGE_SIZE, showMore.shown)
        assertEquals(itemCount, showMore.total)

        // Full expanded flatten of all 7,500 items should produce no ShowMore rows.
        val fullRows = mutableListOf<JsonTreeLazyRow>()
        flattenJsonTreeRows(
            keyName = null,
            element = parsed,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = mapOf("$.items" to itemCount),
            out = fullRows,
        )
        assertTrue(fullRows.none { it is JsonTreeLazyRow.ShowMore })
        assertTrue(fullRows.size > itemCount * 5)

        // Container path collector must remain capped at 500.
        val paths = mutableListOf<String>()
        collectCommonJsonContainerPaths(element = parsed, path = "$", out = paths)
        assertEquals(500, paths.size)

        // Cache key stability for empty, boundary, and big payloads.
        assertEquals(jsonCacheKeyFor(""), jsonCacheKeyFor(""))
        assertNotEquals(jsonCacheKeyFor("a"), jsonCacheKeyFor("b"))
        assertEquals(jsonCacheKeyFor("x".repeat(256)), jsonCacheKeyFor("x".repeat(256)))
        assertNotEquals(jsonCacheKeyFor("x".repeat(256)), jsonCacheKeyFor("x".repeat(257)))
        assertEquals(jsonCacheKeyFor(bigJson), jsonCacheKeyFor(bigJson))

        // 1 MB+ raw chunking preserves exact text and monotonic offsets.
        val bigRaw = buildString(capacity = 1_100_000) {
            repeat(times = 22_000) { idx ->
                append("row-$idx: payload-value-0123456789abcdef0123456789\n")
            }
        }
        assertTrue(bigRaw.length > 1_000_000)
        val chunks = splitTextIntoRawChunks(text = bigRaw)
        assertTrue(chunks.size > 1_000)
        var offset = 0
        chunks.forEach { (start, chunk) ->
            assertEquals(offset, start)
            offset += chunk.length
        }
        assertEquals(bigRaw.length, offset)
    }

    @Test
    fun emitContainerEndFalseSkipsContainerEndRowsWithoutFilteringCopy() {
        val root = parseCommonJsonIfValid("""{"a":{"x":1},"b":[1,2]}""")!!
        val withEnd = mutableListOf<JsonTreeLazyRow>()
        val withoutEnd = mutableListOf<JsonTreeLazyRow>()
        flattenJsonTreeRows(
            keyName = null,
            element = root,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = withEnd,
            emitContainerEnd = true,
        )
        flattenJsonTreeRows(
            keyName = null,
            element = root,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = emptyMap(),
            pageLimits = emptyMap(),
            out = withoutEnd,
            emitContainerEnd = false,
        )
        assertTrue(withEnd.any { it is JsonTreeLazyRow.ContainerEnd })
        assertTrue(withoutEnd.none { it is JsonTreeLazyRow.ContainerEnd })
        assertEquals(
            withEnd.count { it !is JsonTreeLazyRow.ContainerEnd },
            withoutEnd.size,
        )
    }

    @Test
    fun isLikelyObjectArraySamplesPrefixWithoutFullScan() {
        val empty = JsonArray(emptyList())
        assertEquals(false, isLikelyObjectArray(array = empty))

        val objectsOnly = JsonArray(List(size = 100) { JsonObject(mapOf("id" to JsonPrimitive(it))) })
        assertTrue(isLikelyObjectArray(array = objectsOnly, sampleLimit = 32))

        val mixedEarly = JsonArray(listOf(JsonObject(emptyMap()), JsonPrimitive(1)))
        assertEquals(false, isLikelyObjectArray(array = mixedEarly, sampleLimit = 32))

        // Non-object beyond sampleLimit is intentionally ignored so huge arrays stay O(1).
        val latePrimitive = JsonArray(
            List(size = 40) { idx ->
                if (idx == 39) JsonPrimitive("tail") else JsonObject(emptyMap())
            },
        )
        assertTrue(isLikelyObjectArray(array = latePrimitive, sampleLimit = 32))
    }

    @Test
    fun onDemandChunkHelpersStayBoundedAndLazy() {
        assertEquals(150, computeChunkPageLimit(shown = 50, total = 10_000, pageSize = 50))
        assertEquals(120, computeChunkPageLimit(shown = 50, total = 120, pageSize = 50))
        assertEquals(10, computeChunkPageLimit(shown = 10, total = 10, pageSize = 50))

        assertEquals(false, shouldAutoFetchShowMore(rowIndex = 500, lastVisibleItemIndex = 20, prefetchItems = 12))
        assertTrue(shouldAutoFetchShowMore(rowIndex = 32, lastVisibleItemIndex = 20, prefetchItems = 12))
        assertTrue(shouldAutoFetchShowMore(rowIndex = 15, lastVisibleItemIndex = 20, prefetchItems = 12))
        assertEquals(false, shouldAutoFetchShowMore(rowIndex = 0, lastVisibleItemIndex = -1, prefetchItems = 12))

        clearLargeJsonCache()
        assertEquals(0, largeJsonCacheSize())
    }
}
