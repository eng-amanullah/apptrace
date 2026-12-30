package com.apptrace.core.ui

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.components.buildJsonBodySummaryMeta
import com.apptrace.core.ui.components.collectCommonJsonContainerPaths
import com.apptrace.core.ui.components.findAllTextMatchOffsets
import com.apptrace.core.ui.components.highlightTextSearch
import com.apptrace.core.ui.components.isLikelyJsonBody
import com.apptrace.core.ui.components.parseCommonJsonIfValid
import com.apptrace.core.ui.components.tryFormatCommonPrettyJson
import com.apptrace.core.ui.theme.AppTracePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommonJsonHelpersTest {

    @Test
    fun parseCommonJsonIfValidHandlesObjectsArraysAndInvalidInput() {
        assertNull(parseCommonJsonIfValid(null))
        assertNull(parseCommonJsonIfValid("   "))
        assertNull(parseCommonJsonIfValid("plain text"))
        assertNull(parseCommonJsonIfValid("{broken"))

        assertNotNull(parseCommonJsonIfValid("""{"a":1}"""))
        assertNotNull(parseCommonJsonIfValid("""[1,2,3]"""))
    }

    @Test
    fun tryFormatCommonPrettyJsonFormatsValidJsonOnly() {
        assertNull(tryFormatCommonPrettyJson("not json"))

        val formatted = tryFormatCommonPrettyJson("""{"a":1,"b":[2,3]}""")
        assertNotNull(formatted)
        assertTrue(formatted!!.contains("\n"))
        assertTrue(formatted.contains("\"a\": 1"))
    }

    @Test
    fun collectCommonJsonContainerPathsCollectsNestedObjectsAndArrays() {
        val parsed = parseCommonJsonIfValid("""{"user":{"name":"Amina"},"items":[{"id":1},{}],"empty":[]}""")!!
        val paths = mutableListOf<String>()
        collectCommonJsonContainerPaths(element = parsed, path = "$", out = paths)

        assertEquals(listOf("$", "$.user", "$.items", "$.items[0]"), paths)
    }

    @Test
    fun collectCommonJsonContainerPathsRespectsMaxPathsForLargePayloads() {
        val items = (0 until 100).joinToString(separator = ",") { """{"id":$it}""" }
        val largeJson = """{"items":[$items]}"""
        assertTrue(largeJson.length > 500)
        val parsed = parseCommonJsonIfValid(largeJson)!!
        val limited = mutableListOf<String>()
        collectCommonJsonContainerPaths(element = parsed, path = "$", out = limited, maxPaths = 10)
        assertEquals(10, limited.size)
    }

    @Test
    fun isLikelyJsonBodyDetectsLeadingBraceOrBracket() {
        assertFalse(isLikelyJsonBody(null))
        assertFalse(isLikelyJsonBody("   "))
        assertFalse(isLikelyJsonBody("plain text"))
        assertTrue(isLikelyJsonBody("""  {"a":1}"""))
        assertTrue(isLikelyJsonBody("\n[1,2,3]"))
    }

    @Test
    fun buildJsonBodySummaryMetaFormatsAllStates() {
        val obj = parseCommonJsonIfValid("""{"a":1,"b":2}""")
        val arr = parseCommonJsonIfValid("""[1,2,3]""")
        val largeLen = AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS + 5_000

        assertEquals("Empty", buildJsonBodySummaryMeta(rawBodyLength = 0, parsedJson = null, isLoading = false))
        assertTrue(buildJsonBodySummaryMeta(rawBodyLength = 128, parsedJson = null, isLoading = true).contains("Parsing"))
        assertTrue(buildJsonBodySummaryMeta(rawBodyLength = 13, parsedJson = obj, isLoading = false).endsWith("2 keys"))
        assertTrue(buildJsonBodySummaryMeta(rawBodyLength = 7, parsedJson = arr, isLoading = false).endsWith("3 objects"))
        assertTrue(buildJsonBodySummaryMeta(rawBodyLength = largeLen, parsedJson = arr, isLoading = false).contains("KB"))
    }

    @Test
    fun findAllTextMatchOffsetsAndHighlightSearchWork() {
        val text = """{"name":"Alice","Name":"Bob"}"""
        val offsets = findAllTextMatchOffsets(text = text, query = "name")
        assertEquals(2, offsets.size)

        val compactOffsets = findAllTextMatchOffsets(text = text, query = "\"name\" : \"Alice\"")
        assertEquals(1, compactOffsets.size)
        assertEquals(1, compactOffsets[0])

        assertTrue(findAllTextMatchOffsets(text = text, query = "   ").isEmpty())

        val highlighted = highlightTextSearch(
            text = "alpha beta alpha",
            query = "alpha",
            palette = AppTracePalette.Light,
            activeMatchIndex = 0,
        )
        assertEquals("alpha beta alpha", highlighted.text)
        assertEquals(2, highlighted.spanStyles.size)
    }
}
