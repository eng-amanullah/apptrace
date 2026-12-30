package com.apptrace.feature.detail.network.composable

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.feature.detail.network.model.EditableHeaderRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayHeaderParserTest {

    @Test
    fun parseHeaderLinesHandlesColonsWhitespaceAndInvalidLines() {
        val raw = """
            Accept: application/json
            X-Trace: abc:123:xyz
            invalid-line-without-colon
            
              Content-Type : text/plain  
        """.trimIndent()

        val parsed = parseHeaderLines(raw)
        assertEquals(3, parsed.size)
        assertEquals("application/json", parsed["Accept"])
        assertEquals("abc:123:xyz", parsed["X-Trace"])
        assertEquals("text/plain", parsed["Content-Type"])
    }

    @Test
    fun isLargeReplayBodyGuardsTextEditorThreshold() {
        assertEquals(false, isLargeReplayBody(null))
        assertEquals(false, isLargeReplayBody("a".repeat(MAX_INLINE_REPLAY_BODY_CHARS)))
        assertEquals(true, isLargeReplayBody("a".repeat(MAX_INLINE_REPLAY_BODY_CHARS + 1)))
    }

    @Test
    fun shouldExpandReplayHeadersByDefaultCollapsesLargeHeaderLists() {
        assertTrue(shouldExpandReplayHeadersByDefault(headerCount = 0))
        assertTrue(shouldExpandReplayHeadersByDefault(headerCount = DEFAULT_EXPANDED_REPLAY_HEADERS_LIMIT))
        assertFalse(shouldExpandReplayHeadersByDefault(headerCount = DEFAULT_EXPANDED_REPLAY_HEADERS_LIMIT + 1))
        assertFalse(shouldExpandReplayHeadersByDefault(headerCount = 30))
    }

    @Test
    fun shouldHydrateReplayBodySkipsLargeAndExistingBodies() {
        val small = """{"ok":true}"""
        val large = "x".repeat(MAX_INLINE_REPLAY_BODY_CHARS + 1)

        assertEquals(true, shouldHydrateReplayBody(hydrated = small, currentBody = ""))
        assertEquals(false, shouldHydrateReplayBody(hydrated = large, currentBody = ""))
        assertEquals(false, shouldHydrateReplayBody(hydrated = small, currentBody = "custom"))
        assertEquals(false, shouldHydrateReplayBody(hydrated = "", currentBody = ""))
        assertEquals(false, shouldHydrateReplayBody(hydrated = null, currentBody = ""))
    }

    @Test
    fun formatReplayBodySafelyProtectsAgainstExpansionCrash() {
        val smallJson = """{"a":1,"b":[2,3]}"""
        val formatted = formatReplayBodySafely(smallJson)
        assertTrue(formatted.contains("\n"))
        assertTrue(formatted.length <= MAX_INLINE_REPLAY_BODY_CHARS)

        val invalid = "{broken"
        assertEquals(invalid, formatReplayBodySafely(invalid))

        val hugeMinified = "[" + (0 until 10_000).joinToString(",") { "$it" } + "]"
        assertTrue(hugeMinified.length > MAX_PRETTY_REPLAY_BODY_CHARS)
        assertEquals(hugeMinified, formatReplayBodySafely(hugeMinified))

        // Nested array just under MAX_PRETTY_REPLAY_BODY_CHARS whose pretty-printed output exceeds MAX_INLINE_REPLAY_BODY_CHARS.
        val depth = 2_000
        val denseNested = "[".repeat(depth) + "1" + "]".repeat(depth)
        assertTrue(denseNested.length <= MAX_PRETTY_REPLAY_BODY_CHARS)
        val safeNested = formatReplayBodySafely(denseNested)
        assertTrue(safeNested.length <= MAX_INLINE_REPLAY_BODY_CHARS)
    }

    @Test
    fun isReplayFormChangedDetectsAllMutations() {
        val origHeaders = linkedMapOf("Accept" to "application/json", "X-Id" to "1")
        val sameRows = listOf(
            EditableHeaderRow(id = 1, key = "Accept", value = "application/json"),
            EditableHeaderRow(id = 2, key = "X-Id", value = "1"),
        )
        assertFalse(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "post",
                currentUrl = "https://example.com",
                originalUrl = "https://example.com",
                currentHeaders = sameRows,
                originalHeaders = origHeaders,
                currentBody = """{"a":1}""",
                originalBody = """{"a":1}""",
                isLargeBody = false,
                useOriginalLargeBody = false,
            ),
        )
        assertTrue(
            isReplayFormChanged(
                currentMethod = "PUT",
                originalMethod = "post",
                currentUrl = "https://example.com",
                originalUrl = "https://example.com",
                currentHeaders = sameRows,
                originalHeaders = origHeaders,
                currentBody = """{"a":1}""",
                originalBody = """{"a":1}""",
                isLargeBody = false,
                useOriginalLargeBody = false,
            ),
        )
        assertTrue(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "post",
                currentUrl = "https://example.com/other",
                originalUrl = "https://example.com",
                currentHeaders = sameRows,
                originalHeaders = origHeaders,
                currentBody = """{"a":1}""",
                originalBody = """{"a":1}""",
                isLargeBody = false,
                useOriginalLargeBody = false,
            ),
        )
        assertTrue(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "post",
                currentUrl = "https://example.com",
                originalUrl = "https://example.com",
                currentHeaders = sameRows.drop(1),
                originalHeaders = origHeaders,
                currentBody = """{"a":1}""",
                originalBody = """{"a":1}""",
                isLargeBody = false,
                useOriginalLargeBody = false,
            ),
        )
        assertTrue(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "post",
                currentUrl = "https://example.com",
                originalUrl = "https://example.com",
                currentHeaders = sameRows,
                originalHeaders = origHeaders,
                currentBody = "",
                originalBody = "x".repeat(MAX_INLINE_REPLAY_BODY_CHARS + 10),
                isLargeBody = true,
                useOriginalLargeBody = false,
            ),
        )
        assertFalse(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "post",
                currentUrl = "https://example.com",
                originalUrl = "https://example.com",
                currentHeaders = sameRows,
                originalHeaders = origHeaders,
                currentBody = "",
                originalBody = "x".repeat(MAX_INLINE_REPLAY_BODY_CHARS + 10),
                isLargeBody = true,
                useOriginalLargeBody = true,
            ),
        )
    }

    @Test
    fun restoreRedactedReplayHeadersRestoresCaseInsensitively() {
        val redacted = mapOf(
            "authorization" to AppTraceConstants.REDACTED_PLACEHOLDER,
            "Accept" to "application/json",
            "X-Api-Key" to AppTraceConstants.REDACTED_PLACEHOLDER,
        )
        val original = mapOf(
            "Authorization" to "Bearer secret-token",
            "Accept" to "application/json",
            "x-api-key" to AppTraceConstants.REDACTED_PLACEHOLDER,
        )
        val restored = restoreRedactedReplayHeaders(headers = redacted, originalHeaders = original)
        assertEquals("Bearer secret-token", restored["authorization"])
        assertEquals("application/json", restored["Accept"])
        assertEquals(AppTraceConstants.REDACTED_PLACEHOLDER, restored["X-Api-Key"])
    }

    @Test
    fun handlesSmallAndBigHeaderSetsAndOneMegabyteBodies() {
        // Small / empty cases.
        assertTrue(parseHeaderLines("").isEmpty())
        assertEquals(mapOf("Accept" to "application/json"), parseHeaderLines("Accept: application/json"))
        assertFalse(isLargeReplayBody(""))
        assertFalse(isLargeReplayBody("{}"))
        assertEquals("{}", formatReplayBodySafely("{}"))
        assertTrue(shouldHydrateReplayBody(hydrated = "{}", currentBody = ""))

        // Big header set (50 headers).
        val bigHeadersMap = linkedMapOf<String, String>().apply {
            repeat(times = 50) { idx -> put("X-Header-$idx", "value-$idx") }
        }
        val bigHeaderRaw = bigHeadersMap.entries.joinToString("\n") { (k, v) -> "$k: $v" }
        assertEquals(bigHeadersMap, parseHeaderLines(bigHeaderRaw))

        val rows = bigHeadersMap.entries.mapIndexed { idx, (k, v) ->
            EditableHeaderRow(id = idx.toLong(), key = k, value = v)
        }
        val oneMbJson = """{"items":[""" + (0 until 20_000).joinToString(",") { """{"id":$it,"v":"abcdefghij"}""" } + "]}"
        assertTrue(oneMbJson.length > 500_000)
        assertTrue(isLargeReplayBody(oneMbJson))
        assertFalse(shouldHydrateReplayBody(hydrated = oneMbJson, currentBody = ""))
        assertEquals(oneMbJson, formatReplayBodySafely(oneMbJson))

        assertFalse(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "POST",
                currentUrl = "https://example.com/big",
                originalUrl = "https://example.com/big",
                currentHeaders = rows,
                originalHeaders = bigHeadersMap,
                currentBody = "",
                originalBody = oneMbJson,
                isLargeBody = true,
                useOriginalLargeBody = true,
            ),
        )

        val mutatedRows = rows.toMutableList().apply {
            this[lastIndex] = this[lastIndex].copy(value = "changed")
        }
        assertTrue(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "POST",
                currentUrl = "https://example.com/big",
                originalUrl = "https://example.com/big",
                currentHeaders = mutatedRows,
                originalHeaders = bigHeadersMap,
                currentBody = "",
                originalBody = oneMbJson,
                isLargeBody = true,
                useOriginalLargeBody = true,
            ),
        )

        assertTrue(
            isReplayFormChanged(
                currentMethod = "POST",
                originalMethod = "POST",
                currentUrl = "https://example.com/big",
                originalUrl = "https://example.com/big",
                currentHeaders = rows,
                originalHeaders = bigHeadersMap,
                currentBody = """{"custom":true}""",
                originalBody = oneMbJson,
                isLargeBody = true,
                useOriginalLargeBody = false,
            ),
        )
    }
}
