package com.apptrace.core.common.constants

/**
 * Centralized constants shared across AppTrace modules.
 */
object AppTraceConstants {
    const val DEFAULT_MAX_LOGS = 500
    const val DEFAULT_PAGE_SIZE = 100
    const val DEFAULT_PAGE_PREFETCH_THRESHOLD = 20
    const val DB_TABLE_PAGE_SIZE = 100
    const val PREFERENCE_DETAILS_MAX_INLINE_LINES = 8
    const val DEFAULT_MAX_BODY_LENGTH = Int.MAX_VALUE
    const val DEFAULT_ANR_THRESHOLD_MS = 180_000L
    const val SLOW_REQUEST_THRESHOLD_MS = 1_000L
    const val DEFAULT_LOG_RETENTION_MINUTES = 1_440
    const val DEFAULT_MOCK_STATUS_CODE = 200
    const val LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS = 50_000
    const val ASYNC_JSON_SYNC_THRESHOLD_CHARS = 2_048
    const val JSON_TREE_PAGE_SIZE = 100
    const val JSON_TREE_OBJECT_ARRAY_SAMPLE_SIZE = 32
    const val JSON_TREE_SCROLL_PREFETCH_ITEMS = 12
    const val JSON_TREE_CACHE_MAX_STRONG_ENTRIES = 8
    const val JSON_TREE_CACHE_MAX_SOFT_ENTRIES = 8
    const val JSON_TREE_MAX_COLLECT_PATHS = 500
    const val COMPACT_JSON_BLOCK_SIZE = 16_384
    const val COMPACT_JSON_CHUNK_PROGRESS_BYTES = 2_097_152
    const val COMPACT_JSON_CHUNK_YIELD_MS = 0L
    const val JSON_PREVIEW_VALUE_MAX_CHARS = 24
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
    const val MIME_PLAIN_TEXT = "text/plain"
    const val MIME_XML = "application/xml"
    const val MIME_HTML = "text/html"
    const val MIME_OCTET_STREAM = "application/octet-stream"
    const val MIME_MULTIPART_FORM_DATA = "multipart/form-data"
    const val MIME_TEXT_ANY = "text/*"
    const val MIME_ANY = "*/*"
    const val HTTP_METHOD_ALL = "ALL"
    const val HTTP_METHOD_GET = "GET"
    const val HTTP_METHOD_POST = "POST"
    const val HTTP_METHOD_ANY = "ANY"

    const val EXTRA_FROM_BUBBLE = "apptrace_from_bubble"
    const val CURL_DATABASE_NAME = "apptrace_curl_history.db"
    const val EXPORTS_DIR_NAME = "apptrace_exports"
    const val FILE_PROVIDER_SUFFIX = ".apptrace.fileprovider"
    const val EXTERNAL_BACKUP_VERSION = 1
    const val EXTERNAL_BACKUP_FILE_PREFIX = "AppTrace_"
    const val EXTERNAL_BACKUP_FILE_SUFFIX = "_backup.json"
    const val EXTERNAL_BACKUP_DEFAULT_FOLDER = "AppTrace"

    const val LABEL_URL = "URL"
    const val LABEL_SSL = "SSL"
    const val LABEL_CURL = "cURL"
    const val LABEL_JSON = "JSON"
    const val LABEL_TEXT = "Text"
    const val LABEL_XML = "XML"
    const val LABEL_HTML = "HTML"
    const val LABEL_BASE64 = "Base64"
    const val LABEL_EMPTY = "Empty"
    const val LABEL_LEAK = "LEAK"
    const val LABEL_LIVE = "LIVE"
    const val LABEL_CACHE_DIR = "cacheDir"
    const val LABEL_FILES_DIR = "filesDir"
    const val LABEL_BIOMETRIC_PROMPT = "BiometricPrompt"
    const val LABEL_FLAG_KEY_PLACEHOLDER = "flag_key"
    const val META_MAIN_THREAD_WATCHDOG = "Main Thread Watchdog"
    const val DEFAULT_MOCK_STATUS_TEXT = "200"
    const val DEFAULT_MOCK_DELAY_TEXT = "0"
    const val EXPORT_SUBJECT_SUMMARY = "App Trace Summary"
    const val EXPORT_SUBJECT_SESSION_LOG = "App Trace Session Log"
    const val EXPORT_SUBJECT_HAR = "App Trace HAR Archive"

    const val DEFAULT_INTERFACE_ID = "classic"

    val HTTP_METHODS = listOf(HTTP_METHOD_ALL, HTTP_METHOD_GET, HTTP_METHOD_POST, "PUT", "PATCH", "DELETE")
    val MOCK_HTTP_METHODS = listOf(HTTP_METHOD_GET, HTTP_METHOD_POST, "PUT", "PATCH", "DELETE", HTTP_METHOD_ANY)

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

    // WebView Toolkit constants
    const val WEBVIEW_MAX_CONSOLE_ENTRIES = 500
    const val WEBVIEW_MAX_NETWORK_ENTRIES = 500
    const val WEBVIEW_MAX_NAVIGATION_ENTRIES = 200
    const val WEBVIEW_MAX_BRIDGE_EVENTS = 300
    const val WEBVIEW_MAX_PERMISSION_EVENTS = 200
    const val WEBVIEW_MAX_FILE_EVENTS = 200
    const val WEBVIEW_MAX_MOCK_HISTORY = 200
    const val WEBVIEW_MAX_PAYLOAD_CHARS = 32_768
    const val WEBVIEW_JS_BRIDGE_CHANNEL = "__AppTraceWebViewBridge"
    const val WEBVIEW_MOCK_STUDIO_PLUGIN_CLASS = "com.apptrace.feature.mockstudio.MockWebsiteStudioPlugin"

    // Mock Website Studio constants
    const val MOCK_STUDIO_DIR_NAME = "apptrace_mock_sites"
    const val MOCK_STUDIO_VIRTUAL_HOST = "appassets.androidplatform.net"
    const val MOCK_STUDIO_VIRTUAL_PATH_PREFIX = "/mock-site/"
    const val MOCK_STUDIO_MAX_ZIP_ENTRIES = 1_000
    const val MOCK_STUDIO_MAX_ZIP_UNCOMPRESSED_BYTES = 52_428_800L
    const val MOCK_STUDIO_MAX_ASSET_BYTES = 10_485_760L
    const val MOCK_STUDIO_MAX_HTML_BYTES = 2_097_152L
    const val MOCK_STUDIO_DEFAULT_ENTRY_FILE = "index.html"
    const val MOCK_STUDIO_URL_IMPORT_TIMEOUT_SECONDS = 15L
}
