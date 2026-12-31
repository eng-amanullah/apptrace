package com.apptrace.core.ui.model

import com.apptrace.core.common.constants.AppTraceConstants

/** Supported response body formats in the inline and full-screen mock rule editors. */
enum class MockBodyFormat(
    val label: String,
    val mimeType: String,
) {
    JSON(label = AppTraceConstants.LABEL_JSON, mimeType = AppTraceConstants.MIME_JSON),
    TEXT(label = AppTraceConstants.LABEL_TEXT, mimeType = AppTraceConstants.MIME_PLAIN_TEXT),
    XML(label = AppTraceConstants.LABEL_XML, mimeType = AppTraceConstants.MIME_XML),
    HTML(label = AppTraceConstants.LABEL_HTML, mimeType = AppTraceConstants.MIME_HTML),
    BASE64(label = AppTraceConstants.LABEL_BASE64, mimeType = AppTraceConstants.MIME_OCTET_STREAM),
    EMPTY(label = AppTraceConstants.LABEL_EMPTY, mimeType = ""),
}
