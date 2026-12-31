package com.apptrace.core.ui.components

import com.apptrace.core.ui.model.MockBodyFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for mock body format detection, formatting, paste handling, and format switching. */
class MockBodyFormatHelperTest {

    @Test
    fun detectMockBodyFormat_recognizesAllFormats() {
        assertEquals(MockBodyFormat.EMPTY, detectMockBodyFormat(raw = "   "))
        assertEquals(MockBodyFormat.JSON, detectMockBodyFormat(raw = "{\"a\":1}"))
        assertEquals(MockBodyFormat.JSON, detectMockBodyFormat(raw = "[1,2]"))
        assertEquals(MockBodyFormat.HTML, detectMockBodyFormat(raw = "<!DOCTYPE html><html></html>"))
        assertEquals(MockBodyFormat.HTML, detectMockBodyFormat(raw = "<html><body>hi</body></html>"))
        assertEquals(MockBodyFormat.XML, detectMockBodyFormat(raw = "<root><item>1</item></root>"))
        assertEquals(MockBodyFormat.TEXT, detectMockBodyFormat(raw = "plain response"))
    }

    @Test
    fun formatMockBody_formatsJsonXmlHtmlTextAndEmpty() {
        val json = formatMockBody(raw = """{"a":1,"b":true}""", format = MockBodyFormat.JSON)
        assertTrue(json.contains("\n    \"a\": 1"))

        val xml = formatMockBody(raw = "<root><item>1</item></root>", format = MockBodyFormat.XML)
        assertTrue(xml.contains("\n  <item>1</item>"))

        val html = formatMockBody(
            raw = "<!DOCTYPE html><html><body><br><p>Hi</p></body></html>",
            format = MockBodyFormat.HTML,
        )
        assertTrue(html.contains("\n  <body>"))
        assertTrue(html.contains("\n    <br>\n    <p>Hi</p>"))

        val text = formatMockBody(
            raw = "\uFEFFLine 1   \r\n\r\n\r\n\r\nLine 2\t \rLine 3\n\n",
            format = MockBodyFormat.TEXT,
        )
        assertEquals("Line 1\n\nLine 2\nLine 3", text)

        assertEquals("", formatMockBody(raw = "ignored", format = MockBodyFormat.EMPTY))
    }

    @Test
    fun formatMockBodyOnPaste_formatsMultiCharPasteOnly() {
        assertEquals(
            "{\"a\":1}",
            formatMockBodyOnPaste(
                previous = "{\"a\":1",
                updated = "{\"a\":1}",
                format = MockBodyFormat.JSON,
            ),
        )
        val pastedJson = formatMockBodyOnPaste(
            previous = "",
            updated = "{\"a\":1,\"b\":2}",
            format = MockBodyFormat.JSON,
        )
        assertTrue(pastedJson.contains("\n    \"a\": 1"))

        val pastedXml = formatMockBodyOnPaste(
            previous = "",
            updated = "<root><a>1</a></root>",
            format = MockBodyFormat.XML,
        )
        assertTrue(pastedXml.contains("\n  <a>1</a>"))
    }

    @Test
    fun resolveMockBodyFormatSwitch_clearsInputForTextXmlHtml() {
        listOf(MockBodyFormat.TEXT, MockBodyFormat.XML, MockBodyFormat.HTML).forEach { target ->
            val result = resolveMockBodyFormatSwitch(
                previousFormat = MockBodyFormat.JSON,
                targetFormat = target,
                currentBody = """{"a":1}""",
                currentStatus = "200",
                lastJsonBody = "",
                lastNonEmptyStatus = "200",
            )
            assertEquals(target, result.format)
            assertEquals("", result.body)
            assertEquals("""{"a":1}""", result.lastJsonBody)
        }
    }

    @Test
    fun resolveMockBodyFormatSwitch_restoresAndFormatsJsonAfterClearing() {
        val toXml = resolveMockBodyFormatSwitch(
            previousFormat = MockBodyFormat.JSON,
            targetFormat = MockBodyFormat.XML,
            currentBody = """{"status":"ok","code":200}""",
            currentStatus = "200",
            lastJsonBody = "",
            lastNonEmptyStatus = "200",
        )
        assertEquals("", toXml.body)

        val backToJson = resolveMockBodyFormatSwitch(
            previousFormat = MockBodyFormat.XML,
            targetFormat = MockBodyFormat.JSON,
            currentBody = toXml.body,
            currentStatus = toXml.status,
            lastJsonBody = toXml.lastJsonBody,
            lastNonEmptyStatus = toXml.lastNonEmptyStatus,
        )
        assertEquals(MockBodyFormat.JSON, backToJson.format)
        assertTrue(backToJson.body.contains("\n    \"status\": \"ok\""))
    }

    @Test
    fun resolveMockBodyFormatSwitch_reselectingSameFormat_formatsInsteadOfClearing() {
        val xmlResult = resolveMockBodyFormatSwitch(
            previousFormat = MockBodyFormat.XML,
            targetFormat = MockBodyFormat.XML,
            currentBody = "<root><a>1</a></root>",
            currentStatus = "200",
            lastJsonBody = "",
            lastNonEmptyStatus = "200",
        )
        assertEquals(MockBodyFormat.XML, xmlResult.format)
        assertTrue(xmlResult.body.contains("\n  <a>1</a>"))

        val textResult = resolveMockBodyFormatSwitch(
            previousFormat = MockBodyFormat.TEXT,
            targetFormat = MockBodyFormat.TEXT,
            currentBody = "hello  \r\n\r\n\r\nworld",
            currentStatus = "200",
            lastJsonBody = "",
            lastNonEmptyStatus = "200",
        )
        assertEquals("hello\n\nworld", textResult.body)
    }

    @Test
    fun resolveMockBodyFormatSwitch_emptySets204AndRestoresStatusOnReturn() {
        val toEmpty = resolveMockBodyFormatSwitch(
            previousFormat = MockBodyFormat.JSON,
            targetFormat = MockBodyFormat.EMPTY,
            currentBody = """{"a":1}""",
            currentStatus = "201",
            lastJsonBody = "",
            lastNonEmptyStatus = "200",
        )
        assertEquals("", toEmpty.body)
        assertEquals("204", toEmpty.status)
        assertEquals("201", toEmpty.lastNonEmptyStatus)

        val toText = resolveMockBodyFormatSwitch(
            previousFormat = MockBodyFormat.EMPTY,
            targetFormat = MockBodyFormat.TEXT,
            currentBody = toEmpty.body,
            currentStatus = toEmpty.status,
            lastJsonBody = toEmpty.lastJsonBody,
            lastNonEmptyStatus = toEmpty.lastNonEmptyStatus,
        )
        assertEquals("", toText.body)
        assertEquals("201", toText.status)
    }

    @Test
    fun decodeMockBase64_supportsDataUriWhitespaceAndRejectsMalformed() {
        val decoded = decodeMockBase64(raw = "data:image/png;base64, aVZCT\n1IwMEs= ")
        org.junit.Assert.assertArrayEquals(
            "iVBOR00K".toByteArray(Charsets.US_ASCII),
            decoded,
        )
        org.junit.Assert.assertNull(decodeMockBase64(raw = "abc"))
        org.junit.Assert.assertNull(decodeMockBase64(raw = "!!!!"))
        assertEquals("", formatMockBody(raw = "   ", format = MockBodyFormat.BASE64))
        assertEquals("aGVsbG8=", formatMockBody(raw = " aGVs\n bG8= ", format = MockBodyFormat.BASE64))
        assertEquals(
            " aGVs\n bG8=",
            formatMockBodyOnPaste(previous = "", updated = " aGVs\n bG8=", format = MockBodyFormat.BASE64),
        )
    }
}
