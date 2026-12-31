package com.apptrace.core.ui.components

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.isHtmlCandidate
import com.apptrace.core.format.Base64PayloadCodec
import com.apptrace.core.format.XmlHtmlFormatter
import com.apptrace.core.ui.model.MockBodyFormat
import com.apptrace.core.ui.model.MockBodyFormatSwitchResult

private val EXCESS_BLANK_LINES_REGEX = Regex(pattern = "\\n{3,}")
private val TRAILING_SPACES_REGEX = Regex(pattern = "[ \\t]+$", option = RegexOption.MULTILINE)
private val BASE64_WHITESPACE_REGEX = Regex(pattern = "\\s+")

/** Detects the best matching [MockBodyFormat] for a raw mock response payload. */
fun detectMockBodyFormat(raw: String): MockBodyFormat {
    val trimmed = raw.trimStart()
    return when {
        trimmed.isBlank() -> MockBodyFormat.EMPTY
        trimmed.startsWith(char = '{') || trimmed.startsWith(char = '[') -> MockBodyFormat.JSON
        trimmed.isHtmlCandidate() -> MockBodyFormat.HTML
        trimmed.startsWith(char = '<') -> MockBodyFormat.XML
        else -> MockBodyFormat.TEXT
    }
}

/**
 * Formats [raw] according to [format]:
 * - [MockBodyFormat.JSON]: pretty-printed JSON when valid and within the size limit.
 * - [MockBodyFormat.XML] / [MockBodyFormat.HTML]: 2-space indented markup when within the size limit.
 * - [MockBodyFormat.TEXT]: normalized line endings, stripped BOM, trimmed trailing spaces, collapsed blank lines.
 * - [MockBodyFormat.EMPTY]: empty string.
 */
fun formatMockBody(
    raw: String,
    format: MockBodyFormat,
): String = when (format) {
    MockBodyFormat.EMPTY -> ""
    MockBodyFormat.JSON -> if (raw.isBlank()) raw else (tryFormatCommonPrettyJson(raw = raw) ?: raw)
    MockBodyFormat.XML, MockBodyFormat.HTML -> {
        if (raw.isBlank() || raw.length > AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS) {
            raw
        } else {
            XmlHtmlFormatter.format(raw = raw)
        }
    }
    MockBodyFormat.TEXT -> if (raw.isBlank()) raw else formatPlainText(raw = raw)
    MockBodyFormat.BASE64 -> stripBase64Whitespace(raw = raw)
}

/**
 * Decodes a Base64 string (optionally prefixed with `data:<mime>;base64,`) into bytes,
 * or returns `null` when invalid. Used by mock editors for live validation and byte-size display.
 */
fun decodeMockBase64(raw: String): ByteArray? = Base64PayloadCodec.decodeOrNull(raw = raw)

/**
 * Auto-formats multi-character insertions (pastes) in the active [format] without
 * interfering with single-character typing.
 */
fun formatMockBodyOnPaste(
    previous: String,
    updated: String,
    format: MockBodyFormat,
): String {
    if (format == MockBodyFormat.EMPTY || format == MockBodyFormat.BASE64) return updated
    if (updated.length - previous.length <= 1) return updated
    if (updated.length > AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS) return updated
    return formatMockBody(raw = updated, format = format)
}

/**
 * Computes the next editor state when the user taps a format pill in a mock editor.
 * - Selecting [MockBodyFormat.JSON] restores valid JSON (or the last saved JSON) and formats it automatically.
 * - Selecting [MockBodyFormat.TEXT], [MockBodyFormat.XML], or [MockBodyFormat.HTML] clears the input when
 *   switching from another format, or formats the current text when re-selecting the active format.
 * - Selecting [MockBodyFormat.EMPTY] clears the input and sets HTTP status to `204`.
 */
fun resolveMockBodyFormatSwitch(
    previousFormat: MockBodyFormat,
    targetFormat: MockBodyFormat,
    currentBody: String,
    currentStatus: String,
    lastJsonBody: String,
    lastNonEmptyStatus: String,
): MockBodyFormatSwitchResult {
    val updatedLastJson = if (previousFormat == MockBodyFormat.JSON && currentBody.isNotBlank()) {
        currentBody
    } else {
        lastJsonBody
    }
    val updatedLastStatus = if (
        previousFormat != MockBodyFormat.EMPTY &&
        currentStatus.isNotBlank() &&
        currentStatus != "204"
    ) {
        currentStatus
    } else {
        lastNonEmptyStatus
    }

    if (targetFormat == MockBodyFormat.EMPTY) {
        return MockBodyFormatSwitchResult(
            format = targetFormat,
            body = "",
            status = "204",
            lastJsonBody = updatedLastJson,
            lastNonEmptyStatus = updatedLastStatus,
        )
    }

    val restoredStatus = if (previousFormat == MockBodyFormat.EMPTY && currentStatus == "204") {
        updatedLastStatus
    } else {
        currentStatus
    }

    val nextBody = when (targetFormat) {
        MockBodyFormat.JSON -> {
            val formattedCurrent = if (currentBody.isNotBlank()) {
                tryFormatCommonPrettyJson(raw = currentBody)
            } else {
                null
            }
            when {
                previousFormat == MockBodyFormat.JSON -> {
                    formattedCurrent ?: currentBody.ifBlank { "{}" }
                }
                formattedCurrent != null -> formattedCurrent
                updatedLastJson.isNotBlank() -> formatMockBody(
                    raw = updatedLastJson,
                    format = MockBodyFormat.JSON,
                )
                else -> "{}"
            }
        }
        MockBodyFormat.TEXT, MockBodyFormat.XML, MockBodyFormat.HTML, MockBodyFormat.BASE64 -> {
            if (targetFormat == previousFormat) {
                formatMockBody(raw = currentBody, format = targetFormat)
            } else {
                ""
            }
        }
        else -> ""
    }

    val nextLastJson = if (targetFormat == MockBodyFormat.JSON && nextBody.isNotBlank()) {
        nextBody
    } else {
        updatedLastJson
    }

    return MockBodyFormatSwitchResult(
        format = targetFormat,
        body = nextBody,
        status = restoredStatus,
        lastJsonBody = nextLastJson,
        lastNonEmptyStatus = updatedLastStatus,
    )
}

private fun stripBase64Whitespace(raw: String): String =
    if (raw.isBlank()) "" else BASE64_WHITESPACE_REGEX.replace(input = raw.trim(), replacement = "")

private fun formatPlainText(raw: String): String {
    val normalized = raw
        .removePrefix(prefix = "\uFEFF")
        .replace(oldValue = "\r\n", newValue = "\n")
        .replace(oldChar = '\r', newChar = '\n')
    val trimmedLines = TRAILING_SPACES_REGEX.replace(input = normalized, replacement = "")
    val collapsedBlanks = EXCESS_BLANK_LINES_REGEX.replace(input = trimmedLines, replacement = "\n\n")
    return collapsedBlanks.trim('\n')
}
