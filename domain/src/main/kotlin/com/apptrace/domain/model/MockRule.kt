package com.apptrace.domain.model

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import kotlinx.serialization.Serializable
import java.util.Locale

/** API mock rule matched against outgoing HTTP requests. */
@Serializable
data class MockRule(
    val id: String,
    val method: String = AppTraceConstants.HTTP_METHOD_GET,
    val pathPattern: String,
    val statusCode: Int = AppTraceConstants.DEFAULT_MOCK_STATUS_CODE,
    val delayMs: Long = 0L,
    val responseBody: String = "{}",
    val responseHeaders: Map<String, String> = mapOf(
        AppTraceConstants.HEADER_CONTENT_TYPE to AppTraceConstants.MIME_JSON,
    ),
    val enabled: Boolean = true,
    val multipartFieldPattern: String? = null,
    val multipartFilenamePattern: String? = null,
    val multipartContentTypePattern: String? = null,
    val responseBodyBase64: Boolean = false,
) {
    /** Backwards-compatible 8-argument constructor for existing Java callers. */
    constructor(
        id: String,
        method: String,
        pathPattern: String,
        statusCode: Int,
        delayMs: Long,
        responseBody: String,
        responseHeaders: Map<String, String>,
        enabled: Boolean,
    ) : this(
        id = id,
        method = method,
        pathPattern = pathPattern,
        statusCode = statusCode,
        delayMs = delayMs,
        responseBody = responseBody,
        responseHeaders = responseHeaders,
        enabled = enabled,
        multipartFieldPattern = null,
        multipartFilenamePattern = null,
        multipartContentTypePattern = null,
        responseBodyBase64 = false,
    )

    /** Returns `true` when this rule requires matching at least one multipart request part. */
    val hasMultipartCriteria: Boolean
        get() = !multipartFieldPattern.isNullOrBlank() ||
            !multipartFilenamePattern.isNullOrBlank() ||
            !multipartContentTypePattern.isNullOrBlank()

    /** Number of configured multipart matching constraints, used to prefer specific rules. */
    val multipartSpecificity: Int
        get() = listOf(
            multipartFieldPattern,
            multipartFilenamePattern,
            multipartContentTypePattern,
        ).count { !it.isNullOrBlank() }

    fun matches(requestMethod: String, requestUrl: String): Boolean =
        matches(
            requestMethod = requestMethod,
            requestUrl = requestUrl,
            multipartParts = emptyList(),
        )

    /**
     * Matches [requestMethod], [requestUrl], and optional [multipartParts].
     * When multipart criteria are configured, at least one part must satisfy every non-blank constraint.
     */
    fun matches(
        requestMethod: String,
        requestUrl: String,
        multipartParts: List<MultipartPartMetadata>,
    ): Boolean {
        if (!enabled) return false
        val methodMatches = method.equalsIgnoreCase(other = AppTraceConstants.HTTP_METHOD_ANY) ||
            method.equalsIgnoreCase(other = requestMethod)
        if (!methodMatches || !requestUrl.containsIgnoreCase(other = pathPattern)) return false
        if (!hasMultipartCriteria) return true
        if (multipartParts.isEmpty()) return false
        val fieldNeed = multipartFieldPattern?.trim()?.takeIf { it.isNotEmpty() }
        val filenameNeed = multipartFilenamePattern?.trim()?.takeIf { it.isNotEmpty() }
        val mimeNeed = multipartContentTypePattern?.trim()?.takeIf { it.isNotEmpty() }
        return multipartParts.any { part ->
            val fieldOk = fieldNeed == null || (part.fieldName?.containsIgnoreCase(other = fieldNeed) == true)
            val filenameOk = filenameNeed == null || (part.filename?.containsIgnoreCase(other = filenameNeed) == true)
            val mimeOk = mimeNeed == null || (part.contentType?.containsIgnoreCase(other = mimeNeed) == true)
            fieldOk && filenameOk && mimeOk
        }
    }

    /** Returns `true` when [other] has identical normalized multipart matching constraints. */
    fun hasSameMultipartCriteriaAs(other: MockRule): Boolean =
        normalizePattern(value = multipartFieldPattern) == normalizePattern(value = other.multipartFieldPattern) &&
            normalizePattern(value = multipartFilenamePattern) == normalizePattern(value = other.multipartFilenamePattern) &&
            normalizePattern(value = multipartContentTypePattern) == normalizePattern(value = other.multipartContentTypePattern)

    private fun normalizePattern(value: String?): String =
        value?.trim()?.lowercase(locale = Locale.US).orEmpty()
}
