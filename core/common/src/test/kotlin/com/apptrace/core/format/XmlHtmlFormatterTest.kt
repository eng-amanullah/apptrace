package com.apptrace.core.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for [XmlHtmlFormatter] XML and HTML pretty-printing behavior. */
class XmlHtmlFormatterTest {

    @Test
    fun format_blankAndNull_returnsEmpty() {
        assertEquals("", XmlHtmlFormatter.format(raw = null))
        assertEquals("", XmlHtmlFormatter.format(raw = "   "))
    }

    @Test
    fun format_plainText_returnsUnchanged() {
        val text = "Hello plain text"
        assertEquals(text, XmlHtmlFormatter.format(raw = text))
    }

    @Test
    fun format_xml_indentsNestedElements() {
        val raw = "<root><item id=\"1\"><name>App</name></item></root>"
        val formatted = XmlHtmlFormatter.format(raw = raw)
        assertTrue(formatted.contains("\n"))
        assertTrue(formatted.contains("  <item"))
        assertTrue(formatted.contains("<name>App</name>"))
    }

    @Test
    fun format_htmlWithVoidTags_keepsSiblingIndentationAligned() {
        val raw = "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><title>Demo</title></head><body><h1>Hi</h1><br><p>Body</p><img src=\"a.png\"><p>After</p></body></html>"
        val formatted = XmlHtmlFormatter.format(raw = raw)
        val lines = formatted.lines()
        val brLine = lines.firstOrNull { it.trim() == "<br>" }
        val pAfterBr = lines.firstOrNull { it.trim() == "<p>Body</p>" }
        val imgLine = lines.firstOrNull { it.trim() == "<img src=\"a.png\">" }
        val pAfterImg = lines.firstOrNull { it.trim() == "<p>After</p>" }
        val titleLine = lines.firstOrNull { it.trim() == "<title>Demo</title>" }
        val metaLine = lines.firstOrNull { it.trim() == "<meta charset=\"utf-8\">" }
        assertEquals(metaLine?.indexOf('<'), titleLine?.indexOf('<'))
        assertEquals(brLine?.indexOf('<'), pAfterBr?.indexOf('<'))
        assertEquals(imgLine?.indexOf('<'), pAfterImg?.indexOf('<'))
    }
}
