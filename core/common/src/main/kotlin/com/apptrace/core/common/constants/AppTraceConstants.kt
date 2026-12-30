package com.apptrace.core.common.constants

/**
 * Centralized constants shared across AppTrace modules.
 */
object AppTraceConstants {
    const val DEFAULT_MAX_LOGS = 500
    const val DEFAULT_PAGE_SIZE = 20
    const val DEFAULT_MAX_BODY_LENGTH = Int.MAX_VALUE
    const val DEFAULT_ANR_THRESHOLD_MS = 180_000L
    const val SLOW_REQUEST_THRESHOLD_MS = 1_000L
    const val DEFAULT_LOG_RETENTION_MINUTES = 1_440
    const val DEFAULT_MOCK_STATUS_CODE = 200
    const val LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS = 50_000
    const val ASYNC_JSON_SYNC_THRESHOLD_CHARS = 2_048
    const val JSON_TREE_PAGE_SIZE = 50
    const val JSON_TREE_MAX_COLLECT_PATHS = 500
    const val JSON_SEARCH_HIGHLIGHT_MAX_MATCHES = 200
    const val RAW_BODY_INITIAL_VISIBLE_CHARS = 6_000
    const val RAW_BODY_CHUNK_CHARS = 450
    const val RAW_BODY_CHUNK_SYNC_LIMIT_CHARS = 600
    const val RAW_BODY_CHUNK_NEWLINE_LOOKAHEAD_CHARS = 160
    const val RAW_BODY_AUTO_PAGINATE_STEP_MULTIPLIER = 4
    const val RAW_BODY_SEARCH_SYNC_LIMIT_CHARS = 24_000
    const val RAW_SEARCH_HIGHLIGHT_MAX_MATCHES = 500
    const val RAW_SEARCH_MAX_MATCHES = 2_000
    const val REDACTED_PLACEHOLDER = "••••••"

    const val HTTP_SCHEME_PREFIX = "http://"
    const val HTTPS_SCHEME_PREFIX = "https://"

    const val HEADER_CONTENT_TYPE = "content-type"
    const val MIME_JSON = "application/json"
    const val MIME_MARKDOWN = "text/markdown"
    const val HTTP_METHOD_GET = "GET"
    const val HTTP_METHOD_POST = "POST"
    const val HTTP_METHOD_ANY = "ANY"

    const val DEFAULT_INTERFACE_ID = "classic"

    val HTTP_METHODS = listOf("ALL", "GET", "POST", "PUT", "PATCH", "DELETE")
    val MOCK_HTTP_METHODS = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "ANY")

    val DEFAULT_REDACTED_HEADERS = setOf(
        "authorization",
        "cookie",
        "set-cookie",
        "x-api-key",
        "proxy-authorization",
    )

    val DEFAULT_REDACTED_QUERY_PARAMS = setOf(
        "token",
        "access_token",
        "auth_token",
        "secret",
        "password",
        "api_key",
        "apikey",
        "key",
        "auth",
        "signature",
        "sig",
    )

    val DEFAULT_REDACTED_JSON_FIELDS = setOf(
        "password",
        "pass",
        "secret",
        "token",
        "access_token",
        "refresh_token",
        "api_key",
        "apikey",
        "auth",
        "ssn",
        "credit_card",
        "card_number",
        "cvv",
        "cvv2",
        "pin",
    )

    val CORRELATION_HEADER_KEYS = setOf(
        "x-request-id",
        "x-transaction-id",
        "x-trace-id",
        "x-correlation-id",
        "traceparent",
    )
}
