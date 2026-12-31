package com.apptrace.sample.data

import com.apptrace.sample.model.SampleBadgeTone
import com.apptrace.sample.model.SampleCategory
import com.apptrace.sample.model.SampleTestCaseSpec
import okhttp3.FormBody
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.nio.charset.StandardCharsets

/**
 * Single source of truth for every sample showcase test case and its authentic OkHttp request builder.
 */
object SampleTestCatalog {

    val allCases: List<SampleTestCaseSpec> = buildList {
        // 1. Network — REST Methods
        add(SampleTestCaseSpec("net_get", SampleCategory.NETWORK, "GET 200", SampleBadgeTone.SUCCESS, "REST GET JSON Payload", "/api/v2/users/profile • Tree / Raw / Table"))
        add(SampleTestCaseSpec("net_post", SampleCategory.NETWORK, "POST 201", SampleBadgeTone.INFO, "REST POST Body + Headers", "/api/v2/orders/checkout • cURL & JSON"))
        add(SampleTestCaseSpec("net_put", SampleCategory.NETWORK, "PUT 200", SampleBadgeTone.PRIMARY, "REST PUT Full Replace", "/api/v2/orders/99812 • Full object body"))
        add(SampleTestCaseSpec("net_patch", SampleCategory.NETWORK, "PATCH 200", SampleBadgeTone.INFO, "REST PATCH Partial Update", "/api/v2/orders/99812 • Merge patch"))
        add(SampleTestCaseSpec("net_delete", SampleCategory.NETWORK, "DELETE", SampleBadgeTone.ERROR, "REST DELETE Resource", "/api/v2/orders/99812 • Delete item"))
        add(SampleTestCaseSpec("net_head", SampleCategory.NETWORK, "HEAD 200", SampleBadgeTone.NEUTRAL, "REST HEAD Metadata Only", "/api/v2/users/profile • Headers, no body"))
        add(SampleTestCaseSpec("net_options", SampleCategory.NETWORK, "OPTIONS", SampleBadgeTone.NEUTRAL, "CORS Preflight OPTIONS", "/api/v2/users/profile • Allow headers"))

        // 2. Network — Multipart & Binary Media
        add(SampleTestCaseSpec("net_mp_img", SampleCategory.NETWORK, "MULTIPART", SampleBadgeTone.PRIMARY, "Multipart Upload (PNG Image)", "/api/v2/upload/avatar • Clean part summary"))
        add(SampleTestCaseSpec("net_mp_multi", SampleCategory.NETWORK, "MULTI-FILE", SampleBadgeTone.PRIMARY, "Multipart Multi-File Upload", "/api/v2/upload/multi • PNG + JPEG + PDF"))
        add(SampleTestCaseSpec("net_bin_png", SampleCategory.NETWORK, "PNG IMG", SampleBadgeTone.INFO, "Binary PNG Image Download", "/api/v2/media/avatar.png • image/png"))
        add(SampleTestCaseSpec("net_bin_jpg", SampleCategory.NETWORK, "JPEG IMG", SampleBadgeTone.INFO, "Binary JPEG Image Download", "/api/v2/media/photo.jpg • image/jpeg"))
        add(SampleTestCaseSpec("net_bin_pdf", SampleCategory.NETWORK, "PDF BIN", SampleBadgeTone.WARNING, "Binary PDF Document", "/api/v2/media/invoice.pdf • application/pdf"))

        // 3. Network — Protocols (GraphQL, gRPC, SOAP, JSON-RPC, SSE, NDJSON)
        add(SampleTestCaseSpec("net_gql_q", SampleCategory.NETWORK, "GRAPHQL Q", SampleBadgeTone.PRIMARY, "GraphQL Query", "/graphql/query • operationName + variables"))
        add(SampleTestCaseSpec("net_gql_m", SampleCategory.NETWORK, "GRAPHQL M", SampleBadgeTone.INFO, "GraphQL Mutation", "/graphql/mutation • createOrder"))
        add(SampleTestCaseSpec("net_grpc_ok", SampleCategory.NETWORK, "gRPC OK", SampleBadgeTone.SUCCESS, "gRPC Unary Frame (OK)", "/grpc.user.UserService/GetProfile • grpc-status=0"))
        add(SampleTestCaseSpec("net_grpc_err", SampleCategory.NETWORK, "gRPC ERROR", SampleBadgeTone.ERROR, "gRPC Unary Error", "/grpc.order.OrderService/Charge • UNAUTHENTICATED", expectsError = true))
        add(SampleTestCaseSpec("net_soap", SampleCategory.NETWORK, "SOAP XML", SampleBadgeTone.SUCCESS, "SOAP 1.2 XML Envelope", "/soap/billing • SOAPAction + XML"))
        add(SampleTestCaseSpec("net_rpc", SampleCategory.NETWORK, "JSON-RPC", SampleBadgeTone.INFO, "JSON-RPC 2.0 Call", "/rpc • method: getBalance"))
        add(SampleTestCaseSpec("net_sse", SampleCategory.NETWORK, "SSE", SampleBadgeTone.WARNING, "Server-Sent Events Stream", "/api/v2/stream/sse • text/event-stream"))
        add(SampleTestCaseSpec("net_ndjson", SampleCategory.NETWORK, "NDJSON", SampleBadgeTone.INFO, "Newline-Delimited JSON", "/api/v2/stream/ndjson • application/x-ndjson"))

        // 4. Network — Encodings & Formats
        add(SampleTestCaseSpec("net_form", SampleCategory.NETWORK, "FORM ENC", SampleBadgeTone.PRIMARY, "Form URL-Encoded Body", "/api/v2/auth/form • Unicode + Bengali"))
        add(SampleTestCaseSpec("net_url_enc", SampleCategory.NETWORK, "URL ENC", SampleBadgeTone.INFO, "Percent-Encoded Query Params", "/api/v2/search?q=hello%20world&name=%E0%A6%86%E0%A6%AE%E0%A6%BF"))
        add(SampleTestCaseSpec("net_b64", SampleCategory.NETWORK, "BASE64", SampleBadgeTone.PRIMARY, "Base64 Header & Body", "/api/v2/encoded/base64 • Encoded payload"))
        add(SampleTestCaseSpec("net_gzip", SampleCategory.NETWORK, "GZIP", SampleBadgeTone.SUCCESS, "Gzip-Compressed Response", "/api/v2/encoded/gzip • Auto-decompressed"))
        add(SampleTestCaseSpec("net_deflate", SampleCategory.NETWORK, "DEFLATE", SampleBadgeTone.SUCCESS, "Deflate-Compressed Response", "/api/v2/encoded/deflate • Auto-decompressed"))
        add(SampleTestCaseSpec("net_jwt", SampleCategory.NETWORK, "JWT AUTH", SampleBadgeTone.WARNING, "Bearer JWT & API Key Redaction", "/api/v2/auth/jwt • Authorization redacted"))
        add(SampleTestCaseSpec("net_xml", SampleCategory.NETWORK, "XML", SampleBadgeTone.SUCCESS, "Pretty XML Response", "/api/v2/demo/xml • Auto-indented XML"))
        add(SampleTestCaseSpec("net_html", SampleCategory.NETWORK, "HTML", SampleBadgeTone.WARNING, "Non-JSON HTML Response", "/api/v2/demo/html • Disables Tree & Table"))
        add(SampleTestCaseSpec("net_text", SampleCategory.NETWORK, "TEXT", SampleBadgeTone.INFO, "Plain Text Response", "/api/v2/demo/text • Disables Tree & Table"))

        // 5. Network — Status Codes & Edge Conditions
        add(SampleTestCaseSpec("net_204", SampleCategory.NETWORK, "204 EMPTY", SampleBadgeTone.NEUTRAL, "204 No Content", "/api/v2/health/ping • Empty body"))
        add(SampleTestCaseSpec("net_302", SampleCategory.NETWORK, "302 REDIR", SampleBadgeTone.INFO, "302 Redirect Response", "/api/v2/status/302 • Location header"))
        add(SampleTestCaseSpec("net_304", SampleCategory.NETWORK, "304 CACHE", SampleBadgeTone.NEUTRAL, "304 Not Modified", "/api/v2/status/304 • ETag cache hit"))
        add(SampleTestCaseSpec("net_400", SampleCategory.NETWORK, "HTTP 400", SampleBadgeTone.WARNING, "400 Bad Request", "/api/v2/status/400 • Validation error", expectsError = true))
        add(SampleTestCaseSpec("net_401", SampleCategory.NETWORK, "HTTP 401", SampleBadgeTone.ERROR, "401 Unauthorized", "/api/v2/status/401 • Expired token", expectsError = true))
        add(SampleTestCaseSpec("net_403", SampleCategory.NETWORK, "HTTP 403", SampleBadgeTone.ERROR, "403 Forbidden", "/api/v2/status/403 • Insufficient role", expectsError = true))
        add(SampleTestCaseSpec("net_404", SampleCategory.NETWORK, "HTTP 404", SampleBadgeTone.WARNING, "404 Not Found", "/api/v2/status/404 • Missing resource", expectsError = true))
        add(SampleTestCaseSpec("net_422", SampleCategory.NETWORK, "HTTP 422", SampleBadgeTone.WARNING, "422 Unprocessable Entity", "/api/v2/status/422 • Rule violations", expectsError = true))
        add(SampleTestCaseSpec("net_429", SampleCategory.NETWORK, "HTTP 429", SampleBadgeTone.WARNING, "429 Rate Limited", "/api/v2/status/429 • Retry-After: 30", expectsError = true))
        add(SampleTestCaseSpec("net_500", SampleCategory.NETWORK, "HTTP 500", SampleBadgeTone.ERROR, "500 Internal Server Error", "/api/v2/auth/refresh • Error alert", expectsError = true))
        add(SampleTestCaseSpec("net_503", SampleCategory.NETWORK, "HTTP 503", SampleBadgeTone.ERROR, "503 Service Unavailable", "/api/v2/status/503 • Maintenance", expectsError = true))
        add(SampleTestCaseSpec("net_slow", SampleCategory.NETWORK, "SLOW 900ms", SampleBadgeTone.WARNING, "Slow Latency Request", "/api/v2/reports/export • Watchdog delay"))
        add(SampleTestCaseSpec("net_offline", SampleCategory.NETWORK, "OFFLINE", SampleBadgeTone.ERROR, "UnknownHost Network Failure", "/api/v2/errors/offline • Friendly error", expectsError = true))

        // 6. Network — Large JSON (up to 10 MB)
        SampleDataGenerator.largeDataPresets.forEach { preset ->
            val isTenMb = preset.sizeBytes >= 10L * 1024L * 1024L
            add(
                SampleTestCaseSpec(
                    id = "net_large_${preset.slug}",
                    category = SampleCategory.NETWORK,
                    badge = preset.label,
                    tone = if (isTenMb) SampleBadgeTone.WARNING else SampleBadgeTone.PRIMARY,
                    title = "${preset.label} Exact JSON Payload",
                    subtitle = "/api/v2/demo/large-${preset.slug} • Streamed exact size",
                ),
            )
        }

        // 7. Crash, ANR & Exceptions (all Play Store safe — logged without killing process)
        add(SampleTestCaseSpec("crash_npe", SampleCategory.CRASH, "FATAL", SampleBadgeTone.ERROR, "NullPointerException (Safe Log)", "Captures stack trace + thread dump", actionLabel = "Trigger", expectsError = true))
        add(SampleTestCaseSpec("crash_nested", SampleCategory.CRASH, "NESTED", SampleBadgeTone.ERROR, "IllegalState + IOException Cause", "Chained exception stack trace", actionLabel = "Trigger", expectsError = true))
        add(SampleTestCaseSpec("crash_oom", SampleCategory.CRASH, "OOM", SampleBadgeTone.ERROR, "Simulated OutOfMemoryError", "Logged safely without crashing demo", actionLabel = "Trigger", expectsError = true))
        add(SampleTestCaseSpec("crash_anr", SampleCategory.CRASH, "ANR 5.5s", SampleBadgeTone.WARNING, "Main Thread Block Watchdog", "Emits 5,500ms ANR watchdog event", actionLabel = "Trigger", expectsError = true))
        add(SampleTestCaseSpec("crash_handled", SampleCategory.CRASH, "HANDLED", SampleBadgeTone.INFO, "Non-Fatal Handled Exception", "AppTrace.logEvent(HandledException)"))

        // 8. Local DB & Preferences (writes real data & refreshes AppTrace tables)
        add(SampleTestCaseSpec("db_room", SampleCategory.STORAGE, "ROOM", SampleBadgeTone.SUCCESS, "Room DB (orders_cache · 30 rows)", "Pagination, JSON column, multiline & empty"))
        add(SampleTestCaseSpec("db_sqlite", SampleCategory.STORAGE, "SQLITE", SampleBadgeTone.PRIMARY, "SQLite DB (feature_flags)", "Flags table with JSON config column"))
        add(SampleTestCaseSpec("db_prefs", SampleCategory.STORAGE, "PREFS", SampleBadgeTone.INFO, "SharedPrefs XML (auth_prefs.xml)", "Strings, ints, bools, Base64, URL-enc & JSON"))
        add(SampleTestCaseSpec("db_datastore", SampleCategory.STORAGE, "DATASTORE", SampleBadgeTone.WARNING, "DataStore (app_prefs)", "Theme, language, encoded cursor & JSON"))
        add(SampleTestCaseSpec("db_secure", SampleCategory.STORAGE, "SECURE", SampleBadgeTone.ERROR, "SecureStorage (auth_tokens)", "Masks JWT access/refresh tokens & API key"))
        add(SampleTestCaseSpec("db_large_pref", SampleCategory.STORAGE, "12 kB JSON", SampleBadgeTone.PRIMARY, "Large JSON & Data URI Pref", "12 kB catalog JSON + Base64 PNG URI"))
        add(SampleTestCaseSpec("db_refresh", SampleCategory.STORAGE, "RESCAN", SampleBadgeTone.SUCCESS, "Refresh Live DB & Pref Scanner", "AppTrace.refreshDbTables()"))

        // 9. Perf, Recomposition, Lifecycle & Leaks
        add(SampleTestCaseSpec("perf_recomp_1", SampleCategory.PERF, "RECOMP x5", SampleBadgeTone.WARNING, "CheckoutScreen Recomposition Burst", "trackRecomposition(5x)"))
        add(SampleTestCaseSpec("perf_recomp_2", SampleCategory.PERF, "RECOMP", SampleBadgeTone.INFO, "ProductFeed Card Recomposition", "trackRecomposition(ProductFeed)"))
        add(SampleTestCaseSpec("perf_leak", SampleCategory.PERF, "LEAK", SampleBadgeTone.ERROR, "Watch Retained Object Leak", "AppTrace.watchLeak(sampleObj)"))
        add(SampleTestCaseSpec("perf_lifecycle", SampleCategory.PERF, "LIFECYCLE", SampleBadgeTone.SUCCESS, "Screen Lifecycle Sequence", "RESUMED → PAUSED → DESTROYED"))

        // 10. WebView & Logcat
        add(SampleTestCaseSpec("wv_logcat", SampleCategory.WEBVIEW, "LOGCAT", SampleBadgeTone.INFO, "Emit Logcat Batch (V/D/I/W/E/WTF)", "Populates Logcat tab across all levels"))
        add(SampleTestCaseSpec("wv_console", SampleCategory.WEBVIEW, "JS LOG", SampleBadgeTone.WARNING, "WebView Console & Bridge Event", "Records JS warning + bridge call"))
        add(SampleTestCaseSpec("wv_fetch", SampleCategory.WEBVIEW, "WV FETCH", SampleBadgeTone.PRIMARY, "WebView Fetch Intercept Sample", "Logs simulated embedded WebView request"))

        // 11. SDK & Provider Events
        add(SampleTestCaseSpec("sdk_firebase", SampleCategory.SDK, "FIREBASE", SampleBadgeTone.WARNING, "Analytics: purchase (Firebase)", "E-commerce revenue & item params"))
        add(SampleTestCaseSpec("sdk_mixpanel", SampleCategory.SDK, "MIXPANEL", SampleBadgeTone.PRIMARY, "Analytics: screen_view (Mixpanel)", "Screen attribution & properties"))
        add(SampleTestCaseSpec("sdk_amplitude", SampleCategory.SDK, "AMPLITUDE", SampleBadgeTone.INFO, "Analytics: signup_completed", "Cohort & referral metadata"))
        add(SampleTestCaseSpec("sdk_segment", SampleCategory.SDK, "SEGMENT", SampleBadgeTone.SUCCESS, "Analytics: identify (Segment)", "User traits & plan tier"))
        add(SampleTestCaseSpec("sdk_deeplink", SampleCategory.SDK, "DEEPLINK", SampleBadgeTone.INFO, "Encoded Deep Link Opened", "apptrace://promo?name=%E0%A6%86%E0%A6%AE%E0%A6%BF"))
        add(SampleTestCaseSpec("sdk_listener", SampleCategory.SDK, "LISTENER", SampleBadgeTone.ERROR, "Crash Listener Callback Hook", "setOnCrashListener + safe test trigger"))
        add(SampleTestCaseSpec("sdk_prune", SampleCategory.SDK, "PRUNE", SampleBadgeTone.NEUTRAL, "Prune Expired Logs", "AppTrace.pruneExpiredLogs()"))
        add(SampleTestCaseSpec("sdk_notify", SampleCategory.SDK, "NOTIFY", SampleBadgeTone.SUCCESS, "Refresh Shade Notification", "AppTrace.refreshNotification()"))
    }

    fun countFor(category: SampleCategory): Int =
        if (category == SampleCategory.ALL) allCases.size else allCases.count { it.category == category }

    fun casesFor(category: SampleCategory): List<SampleTestCaseSpec> =
        if (category == SampleCategory.ALL) allCases else allCases.filter { it.category == category }

    /** Builds the real OkHttp [Request] for any network [caseId]. */
    fun buildRequest(caseId: String): Request {
        val base = "https://example.com"
        return when {
            caseId.startsWith("net_large_") -> {
                val slug = caseId.removePrefix("net_large_")
                Request.Builder().url("$base/api/v2/demo/large-$slug").get().build()
            }
            caseId == "net_get" -> Request.Builder().url("$base/api/v2/users/profile").get().build()
            caseId == "net_post" -> Request.Builder()
                .url("$base/api/v2/orders/checkout")
                .header("X-Request-Id", "req-demo-201")
                .header("X-App-Platform", "android")
                .post("""{"action":"checkout","amount":499,"items":[{"sku":"PACK-30GB","qty":1}]}""".toRequestBody(SampleDataGenerator.jsonMediaType))
                .build()
            caseId == "net_put" -> Request.Builder()
                .url("$base/api/v2/orders/99812")
                .put("""{"orderId":"ORD-99812","status":"CONFIRMED","amount":499}""".toRequestBody(SampleDataGenerator.jsonMediaType))
                .build()
            caseId == "net_patch" -> Request.Builder()
                .url("$base/api/v2/orders/99812")
                .patch("""{"note":"Deliver after 5pm"}""".toRequestBody(SampleDataGenerator.jsonMediaType))
                .build()
            caseId == "net_delete" -> Request.Builder().url("$base/api/v2/orders/99812").delete().build()
            caseId == "net_head" -> Request.Builder().url("$base/api/v2/users/profile").head().build()
            caseId == "net_options" -> Request.Builder().url("$base/api/v2/users/profile").method("OPTIONS", null).build()
            caseId == "net_mp_img" -> Request.Builder()
                .url("$base/api/v2/upload/avatar")
                .post(
                    MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("caption", "Profile picture 🚀")
                        .addFormDataPart("metadata", """{"crop":"square","dpi":320}""")
                        .addFormDataPart(
                            name = "avatar",
                            filename = "profile.png",
                            body = SampleDataGenerator.samplePngBytes.toRequestBody(SampleDataGenerator.pngMediaType),
                        )
                        .build(),
                )
                .build()
            caseId == "net_mp_multi" -> Request.Builder()
                .url("$base/api/v2/upload/multi")
                .post(
                    MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("album", "KYC Documents")
                        .addFormDataPart("avatar", "avatar.png", SampleDataGenerator.samplePngBytes.toRequestBody(SampleDataGenerator.pngMediaType))
                        .addFormDataPart("banner", "banner.jpg", SampleDataGenerator.sampleJpegBytes.toRequestBody(SampleDataGenerator.jpegMediaType))
                        .addFormDataPart("invoice", "invoice.pdf", SampleDataGenerator.samplePdfBytes.toRequestBody(SampleDataGenerator.pdfMediaType))
                        .build(),
                )
                .build()
            caseId == "net_bin_png" -> Request.Builder().url("$base/api/v2/media/avatar.png").get().build()
            caseId == "net_bin_jpg" -> Request.Builder().url("$base/api/v2/media/photo.jpg").get().build()
            caseId == "net_bin_pdf" -> Request.Builder().url("$base/api/v2/media/invoice.pdf").get().build()
            caseId == "net_gql_q" -> Request.Builder()
                .url("$base/graphql/query")
                .header("X-GraphQL-Operation", "GetViewer")
                .post(
                    """{"operationName":"GetViewer","query":"query GetViewer(${'$'}limit:Int){ viewer { id name orders(limit:${'$'}limit){ id total } } }","variables":{"limit":2}}"""
                        .toRequestBody(SampleDataGenerator.jsonMediaType),
                )
                .build()
            caseId == "net_gql_m" -> Request.Builder()
                .url("$base/graphql/mutation")
                .header("X-GraphQL-Operation", "CreateOrder")
                .post(
                    """{"operationName":"CreateOrder","query":"mutation CreateOrder(${'$'}amount:Int!){ createOrder(amount:${'$'}amount){ id status amount } }","variables":{"amount":799}}"""
                        .toRequestBody(SampleDataGenerator.jsonMediaType),
                )
                .build()
            caseId == "net_grpc_ok" -> Request.Builder()
                .url("$base/grpc.user.UserService/GetProfile")
                .header("te", "trailers")
                .post(
                    SampleDataGenerator.encodeGrpcFrame("id:usr_402".toByteArray(StandardCharsets.UTF_8))
                        .toRequestBody(SampleDataGenerator.grpcMediaType),
                )
                .build()
            caseId == "net_grpc_err" -> Request.Builder()
                .url("$base/grpc.order.OrderService/Charge")
                .header("te", "trailers")
                .post(
                    SampleDataGenerator.encodeGrpcFrame("order:ORD-99812".toByteArray(StandardCharsets.UTF_8))
                        .toRequestBody(SampleDataGenerator.grpcMediaType),
                )
                .build()
            caseId == "net_soap" -> Request.Builder()
                .url("$base/soap/billing")
                .header("SOAPAction", "\"urn:GetBalance\"")
                .post(
                    """<?xml version="1.0" encoding="utf-8"?><soap:Envelope xmlns:soap="http://www.w3.org/2003/05/soap-envelope"><soap:Body><GetBalance><AccountId>402</AccountId></GetBalance></soap:Body></soap:Envelope>"""
                        .toRequestBody(SampleDataGenerator.soapMediaType),
                )
                .build()
            caseId == "net_rpc" -> Request.Builder()
                .url("$base/rpc")
                .post("""{"jsonrpc":"2.0","id":7,"method":"billing.getBalance","params":{"userId":"usr_402"}}""".toRequestBody(SampleDataGenerator.jsonMediaType))
                .build()
            caseId == "net_sse" -> Request.Builder()
                .url("$base/api/v2/stream/sse")
                .header("Accept", "text/event-stream")
                .get()
                .build()
            caseId == "net_ndjson" -> Request.Builder()
                .url("$base/api/v2/stream/ndjson")
                .header("Accept", "application/x-ndjson")
                .get()
                .build()
            caseId == "net_form" -> Request.Builder()
                .url("$base/api/v2/auth/form")
                .post(
                    FormBody.Builder()
                        .add("email", "amina+demo@example.com")
                        .add("name", "আমিনা রহমান 🚀")
                        .add("redirect", "https://example.com/home?tab=feed&ok=1")
                        .build(),
                )
                .build()
            caseId == "net_url_enc" -> Request.Builder()
                .url("$base/api/v2/search?q=hello%20world&name=%E0%A6%86%E0%A6%AE%E0%A6%BF&tag=%F0%9F%9A%80")
                .get()
                .build()
            caseId == "net_b64" -> Request.Builder()
                .url("$base/api/v2/encoded/base64")
                .header("X-Encoded-Payload", "eyJtb2RlIjoiYmFzZTY0In0=")
                .post("""{"data":"SGVsbG8gQXBwVHJhY2UgQmFzZTY0IQ==","encoding":"base64"}""".toRequestBody(SampleDataGenerator.jsonMediaType))
                .build()
            caseId == "net_gzip" -> Request.Builder()
                .url("$base/api/v2/encoded/gzip")
                .header("Accept-Encoding", "gzip")
                .get()
                .build()
            caseId == "net_deflate" -> Request.Builder()
                .url("$base/api/v2/encoded/deflate")
                .header("Accept-Encoding", "deflate")
                .get()
                .build()
            caseId == "net_jwt" -> Request.Builder()
                .url("$base/api/v2/auth/jwt")
                .header("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c3JfNDAyIn0.demo_signature")
                .header("X-API-Key", "at_live_demo_secret_12345")
                .get()
                .build()
            caseId == "net_xml" -> Request.Builder().url("$base/api/v2/demo/xml").get().build()
            caseId == "net_html" -> Request.Builder().url("$base/api/v2/demo/html").get().build()
            caseId == "net_text" -> Request.Builder().url("$base/api/v2/demo/text").get().build()
            caseId == "net_204" -> Request.Builder().url("$base/api/v2/health/ping").get().build()
            caseId == "net_302" -> Request.Builder().url("$base/api/v2/status/302").get().build()
            caseId == "net_304" -> Request.Builder().url("$base/api/v2/status/304").header("If-None-Match", "\"cached-v1\"").get().build()
            caseId == "net_400" -> Request.Builder().url("$base/api/v2/status/400").post("""{"email":"bad"}""".toRequestBody(SampleDataGenerator.jsonMediaType)).build()
            caseId == "net_401" -> Request.Builder().url("$base/api/v2/status/401").get().build()
            caseId == "net_403" -> Request.Builder().url("$base/api/v2/status/403").get().build()
            caseId == "net_404" -> Request.Builder().url("$base/api/v2/status/404").get().build()
            caseId == "net_422" -> Request.Builder().url("$base/api/v2/status/422").post("""{"amount":-5}""".toRequestBody(SampleDataGenerator.jsonMediaType)).build()
            caseId == "net_429" -> Request.Builder().url("$base/api/v2/status/429").get().build()
            caseId == "net_500" -> Request.Builder().url("$base/api/v2/auth/refresh").post("""{"refresh":"expired"}""".toRequestBody(SampleDataGenerator.jsonMediaType)).build()
            caseId == "net_503" -> Request.Builder().url("$base/api/v2/status/503").get().build()
            caseId == "net_slow" -> Request.Builder().url("$base/api/v2/reports/export").get().build()
            caseId == "net_offline" -> Request.Builder().url("$base/api/v2/errors/offline").get().build()
            else -> Request.Builder().url("$base/api/v2/users/profile").get().build()
        }
    }
}
