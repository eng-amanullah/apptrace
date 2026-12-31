package com.apptrace.core.format

import java.io.StringReader
import java.io.StringWriter
import java.util.Locale
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.stream.StreamResult
import javax.xml.transform.stream.StreamSource

/**
 * Pretty-formats XML or HTML payloads with proper indents (2 spaces per tag depth level).
 * Safe fallback guarantees zero crashes on malformed markup or unclosed tags.
 */
object XmlHtmlFormatter {

    private val HTML_VOID_TAGS = setOf(
        "area",
        "base",
        "br",
        "col",
        "embed",
        "hr",
        "img",
        "input",
        "link",
        "meta",
        "param",
        "source",
        "track",
        "wbr",
    )
    private val TAG_BOUNDARY_REGEX = Regex(pattern = ">\\s*<")
    private val TAG_NAME_REGEX = Regex(pattern = "^<([A-Za-z][A-Za-z0-9:-]*)")

    /**
     * Formats [raw] markup with clean indents if it contains valid XML/HTML tags,
     * or returns [raw] unchanged if formatting is unneeded or malformed.
     */
    fun format(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val trimmed = raw.trim()
        if (!trimmed.startsWith("<")) return raw

        return runCatching {
            val factory = TransformerFactory.newInstance()
            runCatching {
                factory.setAttribute("indent-number", 2)
            }
            val transformer = factory.newTransformer()
            transformer.setOutputProperty(OutputKeys.INDENT, "yes")
            transformer.setOutputProperty(
                OutputKeys.OMIT_XML_DECLARATION,
                if (trimmed.startsWith("<?xml")) "no" else "yes",
            )
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")

            val reader = StringReader(trimmed)
            val writer = StringWriter()
            transformer.transform(StreamSource(reader), StreamResult(writer))
            writer.toString().trim()
        }.getOrElse {
            formatFallbackMarkup(trimmed)
        }
    }

    /** Fast line-based indent formatter for HTML/XML snippets when XSLT transformer fails. */
    private fun formatFallbackMarkup(raw: String): String {
        val result = StringBuilder()
        var indent = 0
        val tokens = TAG_BOUNDARY_REGEX.replace(input = raw, replacement = ">\n<").split("\n")

        for (token in tokens) {
            val t = token.trim()
            if (t.isEmpty()) continue
            if (t.startsWith("</")) {
                indent = (indent - 1).coerceAtLeast(minimumValue = 0)
            }
            repeat(indent * 2) { result.append(' ') }
            result.append(t).append('\n')
            val isOpeningTag = t.startsWith("<") &&
                !t.startsWith("</") &&
                !t.startsWith("<?") &&
                !t.startsWith("<!") &&
                !t.endsWith("/>") &&
                !t.contains("</")
            if (isOpeningTag && !isHtmlVoidTag(tagToken = t)) {
                indent++
            }
        }
        return result.toString().trimEnd()
    }

    private fun isHtmlVoidTag(tagToken: String): Boolean {
        val tagName = TAG_NAME_REGEX.find(input = tagToken)
            ?.groupValues
            ?.getOrNull(index = 1)
            ?.lowercase(locale = Locale.US)
            ?: return false
        return tagName in HTML_VOID_TAGS
    }
}
