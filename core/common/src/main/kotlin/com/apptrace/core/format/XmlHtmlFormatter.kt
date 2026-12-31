package com.apptrace.core.format

import java.io.StringReader
import java.io.StringWriter
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.stream.StreamResult
import javax.xml.transform.stream.StreamSource

/**
 * Pretty-formats XML or HTML payloads with proper indents (2 spaces per tag depth level).
 * Safe fallback guarantees zero crashes on malformed markup or unclosed tags.
 */
object XmlHtmlFormatter {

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
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, if (trimmed.startsWith("<?xml")) "no" else "yes")
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")

            val reader = StringReader(trimmed)
            val writer = StringWriter()
            transformer.transform(StreamSource(reader), StreamResult(writer))
            writer.toString().trim()
        }.getOrElse {
            formatFallbackMarkup(trimmed)
        }
    }

    /** Fast regex-based indent formatter for HTML/XML snippets when XSLT transformer fails. */
    private fun formatFallbackMarkup(raw: String): String {
        val result = StringBuilder()
        var indent = 0
        val tokens = raw.replace("><", ">\n<").split("\n")

        for (token in tokens) {
            val t = token.trim()
            if (t.isEmpty()) continue
            if (t.startsWith("</")) {
                indent = (indent - 1).coerceAtLeast(0)
            }
            repeat(indent * 2) { result.append(' ') }
            result.append(t).append('\n')
            if (t.startsWith("<") && !t.startsWith("</") && !t.startsWith("<?") && !t.startsWith("<!") && !t.endsWith("/>") && !t.contains("</")) {
                indent++
            }
        }
        return result.toString().trimEnd()
    }
}
