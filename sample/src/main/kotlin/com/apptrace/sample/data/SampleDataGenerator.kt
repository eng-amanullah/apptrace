package com.apptrace.sample.data

import android.content.Context
import com.apptrace.AppTrace
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPOutputStream

/** Metadata for an exact-byte-length sample JSON payload preset. */
data class LargeDataPreset(
    val label: String,
    val slug: String,
    val sizeBytes: Long,
)

/**
 * Generates deterministic, 100%-offline sample HTTP responses (REST, GraphQL, gRPC, SOAP,
 * JSON-RPC, Multipart, Binary, Encoded, SSE, NDJSON, Error codes, and up to 10 MB streamed JSON)
 * plus rich database/preferences seed records for Play Store demonstration.
 */
object SampleDataGenerator {
    val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    val pngMediaType = "image/png".toMediaType()
    val jpegMediaType = "image/jpeg".toMediaType()
    val pdfMediaType = "application/pdf".toMediaType()
    val grpcMediaType = "application/grpc+proto".toMediaType()
    val soapMediaType = "application/soap+xml; charset=utf-8".toMediaType()
    val textMediaType = "text/plain; charset=utf-8".toMediaType()

    /** Capped at 10 MB so Play Store demo devices never hit OOM. */
    val largeDataPresets: List<LargeDataPreset> = listOf(
        LargeDataPreset(label = "500 KB", slug = "500kb", sizeBytes = 500L * 1024L),
        LargeDataPreset(label = "1 MB", slug = "1mb", sizeBytes = 1L * 1024L * 1024L),
        LargeDataPreset(label = "2 MB", slug = "2mb", sizeBytes = 2L * 1024L * 1024L),
        LargeDataPreset(label = "5 MB", slug = "5mb", sizeBytes = 5L * 1024L * 1024L),
        LargeDataPreset(label = "10 MB", slug = "10mb", sizeBytes = 10L * 1024L * 1024L),
    )

    /** Minimal valid 1x1 PNG image bytes for multipart uploads & binary image responses. */
    val samplePngBytes: ByteArray = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
        0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
        0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4.toByte(),
        0x89.toByte(), 0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41,
        0x54, 0x78, 0x9C.toByte(), 0x63, 0x00, 0x01, 0x00, 0x00,
        0x05, 0x00, 0x01, 0x0D, 0x0A, 0x2D, 0xB4.toByte(), 0x00,
        0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(),
        0x42, 0x60, 0x82.toByte(),
    )

    /** Minimal JPEG header/trailer bytes for image demo requests. */
    val sampleJpegBytes: ByteArray = byteArrayOf(
        0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
        0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
        0x01, 0x01, 0x00, 0x48, 0x00, 0x48, 0x00, 0x00,
        0xFF.toByte(), 0xD9.toByte(),
    )

    /** Minimal valid PDF bytes for binary document demo requests. */
    val samplePdfBytes: ByteArray =
        "%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF".toByteArray(StandardCharsets.US_ASCII)

    private val FIXED_BILLING_CYCLES = arrayOf("yearly", "weekly", "annual", "custom")

    /** Builds a 5-byte length-prefixed gRPC frame wrapping [payload]. */
    fun encodeGrpcFrame(payload: ByteArray, compressed: Boolean = false): ByteArray {
        val frame = ByteArray(size = 5 + payload.size)
        frame[0] = if (compressed) 1 else 0
        frame[1] = ((payload.size ushr 24) and 0xFF).toByte()
        frame[2] = ((payload.size ushr 16) and 0xFF).toByte()
        frame[3] = ((payload.size ushr 8) and 0xFF).toByte()
        frame[4] = (payload.size and 0xFF).toByte()
        System.arraycopy(payload, 0, frame, 5, payload.size)
        return frame
    }

    fun buildDemoLargeJson(itemCount: Int): String = buildString {
        append("""{"status":true,"catalog":"App Trace Megabyte Demo","totalItems":$itemCount,"items":[""")
        for (i in 1..itemCount) {
            if (i > 1) append(",")
            append("""{"id":"item_$i","title":"Sample Product Item #$i","price":${(i * 19.99).toInt()},"category":"electronics","sku":"SKU-$i-APPTRACE-DEMO","inStock":true,"tags":["fast","featured","sale"]}""")
        }
        append("]}")
    }

    fun createDemoOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(AppTrace.okhttpInterceptor())
            .addInterceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                val method = req.method.uppercase(Locale.US)
                val largePreset = largeDataPresets.firstOrNull { path.endsWith("/api/v2/demo/large-${it.slug}") }
                when {
                    largePreset != null -> {
                        val responseSpec = LargeJsonSpec.forResponse(
                            label = largePreset.slug.uppercase(Locale.US),
                            targetBytes = largePreset.sizeBytes,
                        )
                        jsonResponse(
                            req = req,
                            code = 200,
                            message = "OK",
                            body = StreamingJsonResponseBody(mediaType = jsonMediaType, spec = responseSpec),
                            extraHeaders = mapOf(
                                "X-Demo-Target-Bytes" to largePreset.sizeBytes.toString(),
                                "ETag" to "\"large-data-${largePreset.slug}-sha256-demo\"",
                            ),
                        )
                    }
                    path.contains("/api/v2/errors/offline") -> throw UnknownHostException("Unable to resolve host api.offline.invalid")
                    path.contains("/api/v2/users/profile") && method == "HEAD" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_2)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .header("Content-Length", "1248")
                        .header("ETag", "\"profile-v2-etag\"")
                        .body(ByteArray(0).toResponseBody(null))
                        .build()
                    path.contains("/api/v2/users/profile") && method == "OPTIONS" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_2)
                        .code(200)
                        .message("OK")
                        .header("Allow", "GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS")
                        .header("Access-Control-Allow-Origin", "*")
                        .header("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS")
                        .body(ByteArray(0).toResponseBody(null))
                        .build()
                    path.contains("/api/v2/users/profile") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"user":{"id":"usr_402","name":"Amina Rahman","role":"Admin","locale":"bn-BD","appVersion":"0.0.7-demo"}}""",
                    )
                    path.contains("/api/v2/orders/checkout") -> jsonStringResponse(
                        req, 201, "Created",
                        """{"orderId":"ORD-99812","status":"SUCCESS","amount":499,"currency":"BDT"}""",
                    )
                    path.contains("/api/v2/orders/99812") && method == "PUT" -> jsonStringResponse(
                        req, 200, "OK",
                        """{"orderId":"ORD-99812","updated":true,"status":"CONFIRMED"}""",
                    )
                    path.contains("/api/v2/orders/99812") && method == "PATCH" -> jsonStringResponse(
                        req, 200, "OK",
                        """{"orderId":"ORD-99812","patched":true,"note":"Deliver after 5pm"}""",
                    )
                    path.contains("/api/v2/orders/99812") && method == "DELETE" -> jsonStringResponse(
                        req, 200, "OK",
                        """{"orderId":"ORD-99812","deleted":true}""",
                    )
                    path.contains("/api/v2/upload/avatar") -> jsonStringResponse(
                        req, 201, "Created",
                        """{"uploaded":true,"field":"avatar","url":"https://cdn.example.com/avatars/profile.png","bytes":${samplePngBytes.size}}""",
                    )
                    path.contains("/api/v2/upload/multi") -> jsonStringResponse(
                        req, 201, "Created",
                        """{"uploaded":true,"files":["avatar.png","banner.jpg","invoice.pdf"],"count":3}""",
                    )
                    path.contains("/api/v2/media/avatar.png") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_2)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "image/png")
                        .header("Cache-Control", "public, max-age=86400")
                        .body(samplePngBytes.toResponseBody(pngMediaType))
                        .build()
                    path.contains("/api/v2/media/photo.jpg") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_2)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "image/jpeg")
                        .body(sampleJpegBytes.toResponseBody(jpegMediaType))
                        .build()
                    path.contains("/api/v2/media/invoice.pdf") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_2)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/pdf")
                        .header("Content-Disposition", "attachment; filename=\"invoice.pdf\"")
                        .body(samplePdfBytes.toResponseBody(pdfMediaType))
                        .build()
                    path.contains("/graphql/query") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"data":{"viewer":{"id":"usr_402","name":"Amina Rahman","orders":[{"id":"ORD-1","total":499},{"id":"ORD-2","total":199}]}}}""",
                    )
                    path.contains("/graphql/mutation") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"data":{"createOrder":{"id":"ORD-5501","status":"CREATED","amount":799}}}""",
                    )
                    path.contains("/grpc.user.UserService/GetProfile") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_2)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/grpc+proto")
                        .header("grpc-status", "0")
                        .header("grpc-message", "OK")
                        .body(encodeGrpcFrame("user:usr_402;name:Amina".toByteArray(StandardCharsets.UTF_8)).toResponseBody(grpcMediaType))
                        .build()
                    path.contains("/grpc.order.OrderService/Charge") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_2)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/grpc+proto")
                        .header("grpc-status", "16")
                        .header("grpc-message", "UNAUTHENTICATED")
                        .body(encodeGrpcFrame("err:token_expired".toByteArray(StandardCharsets.UTF_8)).toResponseBody(grpcMediaType))
                        .build()
                    path.contains("/soap/billing") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/soap+xml; charset=utf-8")
                        .body("""<?xml version="1.0" encoding="utf-8"?><soap:Envelope xmlns:soap="http://www.w3.org/2003/05/soap-envelope"><soap:Body><GetBalanceResponse><Amount>1249.50</Amount><Currency>BDT</Currency></GetBalanceResponse></soap:Body></soap:Envelope>""".toResponseBody(soapMediaType))
                        .build()
                    path.contains("/rpc") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"jsonrpc":"2.0","id":7,"result":{"balance":1249.5,"verified":true}}""",
                    )
                    path.contains("/api/v2/auth/form") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"ok":true,"encoding":"x-www-form-urlencoded","decodedUser":"আমিনা"}""",
                    )
                    path.contains("/api/v2/search") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"query":"${req.url.queryParameter("q").orEmpty()}","name":"${req.url.queryParameter("name").orEmpty()}","hits":12}""",
                    )
                    path.contains("/api/v2/encoded/base64") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"encoding":"base64","payload":"eyJzdGF0dXMiOiJvayIsIm1lc3NhZ2UiOiJIZWxsbyBmcm9tIEJhc2U2NCEifQ=="}""",
                        extraHeaders = mapOf("X-Encoded-Token" to "YXBwdHJhY2UtYmFzZTY0LWhlYWRlcg=="),
                    )
                    path.contains("/api/v2/encoded/gzip") -> {
                        val plain = """{"encoding":"gzip","compressed":true,"items":["alpha","beta","gamma"],"note":"Decoded automatically by App Trace!"}"""
                        val gzipBytes = gzipCompress(text = plain)
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "application/json; charset=utf-8")
                            .header("Content-Encoding", "gzip")
                            .body(gzipBytes.toResponseBody(jsonMediaType))
                            .build()
                    }
                    path.contains("/api/v2/encoded/deflate") -> {
                        val plain = """{"encoding":"deflate","compressed":true,"message":"Deflate payload decoded cleanly!"}"""
                        val deflateBytes = deflateCompress(text = plain)
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "application/json; charset=utf-8")
                            .header("Content-Encoding", "deflate")
                            .body(deflateBytes.toResponseBody(jsonMediaType))
                            .build()
                    }
                    path.contains("/api/v2/auth/jwt") -> jsonStringResponse(
                        req, 200, "OK",
                        """{"authenticated":true,"subject":"usr_402","scopes":["read","write"]}""",
                    )
                    path.contains("/api/v2/stream/sse") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "text/event-stream; charset=utf-8")
                        .body("id: 1\nevent: progress\ndata: {\"pct\":50}\n\nid: 2\nevent: done\ndata: {\"pct\":100}\n\n".toResponseBody("text/event-stream; charset=utf-8".toMediaType()))
                        .build()
                    path.contains("/api/v2/stream/ndjson") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/x-ndjson; charset=utf-8")
                        .body("{\"seq\":1,\"event\":\"start\"}\n{\"seq\":2,\"event\":\"chunk\"}\n{\"seq\":3,\"event\":\"complete\"}\n".toResponseBody("application/x-ndjson; charset=utf-8".toMediaType()))
                        .build()
                    path.contains("/api/v2/status/302") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(302)
                        .message("Found")
                        .header("Location", "https://example.com/api/v2/users/profile")
                        .body(ByteArray(0).toResponseBody(null))
                        .build()
                    path.contains("/api/v2/status/304") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(304)
                        .message("Not Modified")
                        .header("ETag", "\"cached-v1\"")
                        .body(ByteArray(0).toResponseBody(null))
                        .build()
                    path.contains("/api/v2/status/400") -> jsonStringResponse(req, 400, "Bad Request", """{"error":"invalid_payload","field":"email"}""")
                    path.contains("/api/v2/status/401") -> jsonStringResponse(req, 401, "Unauthorized", """{"error":"unauthorized","message":"Bearer token expired"}""")
                    path.contains("/api/v2/status/403") -> jsonStringResponse(req, 403, "Forbidden", """{"error":"forbidden","role":"viewer"}""")
                    path.contains("/api/v2/status/404") -> jsonStringResponse(req, 404, "Not Found", """{"error":"not_found","resource":"order/000"}""")
                    path.contains("/api/v2/status/422") -> jsonStringResponse(req, 422, "Unprocessable Entity", """{"error":"validation_failed","issues":["amount must be > 0"]}""")
                    path.contains("/api/v2/status/429") -> jsonStringResponse(
                        req, 429, "Too Many Requests",
                        """{"error":"rate_limited","retryAfterSec":30}""",
                        extraHeaders = mapOf("Retry-After" to "30"),
                    )
                    path.contains("/api/v2/auth/refresh") -> jsonStringResponse(req, 500, "Internal Server Error", """{"error":"token_refresh_failed","code":500}""")
                    path.contains("/api/v2/status/503") -> jsonStringResponse(req, 503, "Service Unavailable", """{"error":"maintenance","etaSec":120}""")
                    path.contains("/api/v2/reports/export") -> {
                        Thread.sleep(900)
                        jsonStringResponse(
                            req, 200, "OK",
                            """{"status":"EXPORTED","downloadUrl":"https://example.com/report.pdf"}""",
                        )
                    }
                    path.contains("/api/v2/health/ping") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(204)
                        .message("No Content")
                        .body(ByteArray(0).toResponseBody(null))
                        .build()
                    path.contains("/api/v2/demo/html") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "text/html; charset=utf-8")
                        .body("<!DOCTYPE html><html><body><h1>HTML Response Sample</h1><p>Testing non-JSON HTML in App Trace</p></body></html>".toResponseBody("text/html; charset=utf-8".toMediaType()))
                        .build()
                    path.contains("/api/v2/demo/xml") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/xml; charset=utf-8")
                        .body("<response><status>200</status><message>XML Payload Test</message><item id=\"402\">Sample XML Item</item></response>".toResponseBody("application/xml; charset=utf-8".toMediaType()))
                        .build()
                    path.contains("/api/v2/demo/text") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "text/plain; charset=utf-8")
                        .body("Plain text response string from server. Tree & Table pills are disabled!".toResponseBody(textMediaType))
                        .build()
                    else -> jsonStringResponse(req, 200, "OK", """{"status":"OK","mocked":true}""")
                }
            }
            .build()
    }

    /** Seeds real SharedPreferences on disk + registers comprehensive Room/SQLite/DataStore/Secure tables. */
    fun seedDemoDatabases(context: Context? = null) {
        val now = System.currentTimeMillis()
        context?.getSharedPreferences("apptrace_sample_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("username", "amina.rahman")
            ?.putString("greeting_bn", "স্বাগতম App Trace 🚀")
            ?.putString("encoded_b64", "eyJkZW1vIjp0cnVlLCJ2ZXJzaW9uIjoiMC4wLjYifQ==")
            ?.putString("encoded_url", "https%3A%2F%2Fexample.com%2Fcallback%3Fuser%3D%E0%A6%86%E0%A6%AE%E0%A6%BF")
            ?.putString("profile_json", """{"id":402,"tier":"pro","flags":["mock","graphql","grpc"]}""")
            ?.putInt("session_count", 42)
            ?.putLong("last_sync_ms", now)
            ?.putFloat("cache_hit_rate", 0.94f)
            ?.putBoolean("is_pro", true)
            ?.putStringSet("enabled_modules", setOf("network", "db", "leaks", "mock"))
            ?.apply()

        val orderRows = (1..30).map { i ->
            val status = when {
                i % 5 == 0 -> "FAILED"
                i % 3 == 0 -> "PENDING"
                else -> "SUCCESS"
            }
            val metaJson = """{"orderId":"ORD-${1000 + i}","items":[{"sku":"SKU-$i","qty":${(i % 4) + 1}}],"paid":${status == "SUCCESS"}}"""
            mapOf(
                "id" to i.toString(),
                "item" to if (i % 7 == 0) "Line 1: Bundle #$i\nLine 2: Express" else "Pack #$i (${i * 5}GB)",
                "amount" to (99 + i * 25).toString(),
                "status" to status,
                "metadata_json" to metaJson,
                "note" to if (i % 4 == 0) "" else "Customer note #$i",
            )
        }
        AppTrace.registerDbTable(
            DbTable(
                name = "orders_cache",
                type = DbStoreType.ROOM,
                columns = listOf("id", "item", "amount", "status", "metadata_json", "note"),
                rows = orderRows,
                updatedAtMillis = now,
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "feature_flags",
                type = DbStoreType.SQLITE,
                columns = listOf("flagKey", "enabled", "rolloutPct", "config_json"),
                rows = listOf(
                    mapOf("flagKey" to "mock_v2", "enabled" to "true", "rolloutPct" to "100", "config_json" to """{"multipart":true,"base64":true}"""),
                    mapOf("flagKey" to "new_onboarding", "enabled" to "false", "rolloutPct" to "25", "config_json" to """{"variant":"B","steps":3}"""),
                    mapOf("flagKey" to "biometric_gate", "enabled" to "true", "rolloutPct" to "50", "config_json" to """{"timeoutSec":300}"""),
                ),
                updatedAtMillis = now,
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "auth_prefs.xml",
                type = DbStoreType.SHARED_PREFS,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "auth_token", "value" to "secret_token_99812_apptrace"),
                    mapOf("key" to "is_pro", "value" to "true"),
                    mapOf("key" to "environment", "value" to "stage"),
                    mapOf("key" to "encoded_base64", "value" to "eyJ1c2VyIjoiQW1pbmEiLCJyb2xlIjoiQWRtaW4ifQ=="),
                    mapOf("key" to "encoded_url", "value" to "name%3D%E0%A6%86%E0%A6%AE%E0%A6%BF%26city%3DDhaka%20BD"),
                    mapOf("key" to "unicode_greeting", "value" to "স্বাগতম App Trace 🚀"),
                    mapOf("key" to "config_json", "value" to """{"retry":3,"protocols":["REST","GraphQL","gRPC","SOAP"]}"""),
                ),
                updatedAtMillis = now,
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "app_prefs",
                type = DbStoreType.DATA_STORE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "theme", "value" to "system"),
                    mapOf("key" to "language", "value" to "en"),
                    mapOf("key" to "session_count", "value" to "42"),
                    mapOf("key" to "settings_json", "value" to """{"autoFormat":true,"redactAuth":true}"""),
                    mapOf("key" to "encoded_cursor", "value" to "cGFnZT0yJm9mZnNldD0yMA=="),
                ),
                updatedAtMillis = now,
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "auth_tokens",
                type = DbStoreType.SECURE_STORAGE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "access_token", "value" to "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c3JfNDAyIn0.demo_sig"),
                    mapOf("key" to "refresh_token", "value" to "rt_9f8e7d6c5b4a3210"),
                    mapOf("key" to "api_key", "value" to "at_live_demo_key_987654"),
                ),
                updatedAtMillis = now,
                sensitive = true,
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "large_pref_cache",
                type = DbStoreType.SHARED_PREFS,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "catalog_cache_12kb", "value" to buildDemoLargeJson(80)),
                    mapOf("key" to "sample_png_data_uri", "value" to "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAACklEQVR4nGMAAQAABQABDQottAAAAABJRU5ErkJggg=="),
                ),
                updatedAtMillis = now,
            ),
        )
    }

    private fun jsonStringResponse(
        req: okhttp3.Request,
        code: Int,
        message: String,
        body: String,
        extraHeaders: Map<String, String> = emptyMap(),
    ): Response = jsonResponse(
        req = req,
        code = code,
        message = message,
        body = body.toResponseBody(jsonMediaType),
        extraHeaders = extraHeaders,
    )

    private fun jsonResponse(
        req: okhttp3.Request,
        code: Int,
        message: String,
        body: ResponseBody,
        extraHeaders: Map<String, String> = emptyMap(),
    ): Response {
        val builder = Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(message)
            .header("Content-Type", "application/json; charset=utf-8")
            .body(body)
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        return builder.build()
    }

    private fun gzipCompress(text: String): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.toByteArray(StandardCharsets.UTF_8)) }
        return out.toByteArray()
    }

    private fun deflateCompress(text: String): ByteArray {
        val out = ByteArrayOutputStream()
        DeflaterOutputStream(out).use { it.write(text.toByteArray(StandardCharsets.UTF_8)) }
        return out.toByteArray()
    }

    private fun formatFixedLargeResponseItem(index: Int): String {
        val id = (1_000_000 + index).toString()
        val price = 200 + (index * 17) % 700
        val discountPrice = (price * 0.9).toInt()
        val annualPrice = (price * 0.85).toInt()
        val enterprisePrice = (price * 0.75).toInt()
        val storageGb = 100 + (index * 5) % 400
        val seats = 10 + (index * 3) % 80
        val apiCalls = 1_000 + (index * 100) % 8_000
        val available = index % 2 == 0
        val featured = !available
        val autoSync = index % 3 == 0
        val euCentral = !autoSync
        val usWest = index % 5 == 0
        val apEast = !usWest
        val billingCycle = FIXED_BILLING_CYCLES[index % 4]
        val category = if (index % 2 == 0) "team" else "free"
        return """{"id":"ITEM-$id","sku":"DEMO-$id","name":"Sample Plan #$id (${storageGb}GB, $seats seats)","category":"$category","price":$price,"discountPrice":$discountPrice,"available":$available,"featured":$featured,"billingCycle":"$billingCycle","description":"Synthetic catalog item #$id created for testing large JSON parsing, search, and tree scrolling inside AppTrace.","tags":["demo","sample","plan-$billingCycle","tier-${index % 4}"],"specs":{"storageGb":$storageGb,"maxSeats":$seats,"apiCallsPerMin":$apiCalls,"autoSync":$autoSync},"regions":{"usEast":true,"usWest":$usWest,"euCentral":$euCentral,"apEast":$apEast},"pricingTiers":[{"tier":"standard","amount":$price},{"tier":"annual","amount":$annualPrice},{"tier":"enterprise","amount":$enterprisePrice}]}"""
    }

    /** Generates deterministic, exact-byte-length ASCII JSON without buffering the whole payload in heap. */
    internal class LargeJsonSpec(
        private val prefix: String,
        countFieldName: String,
        val totalBytes: Long,
        private val itemLength: Int,
        private val itemFormatter: (Int) -> String,
    ) {
        val itemCount: Int
        private val suffix: String

        init {
            val sampleSuffixLen = """],"$countFieldName":999999,"pad":""}""".length
            val estAvailable = (totalBytes - prefix.length.toLong() - sampleSuffixLen.toLong())
                .coerceAtLeast(minimumValue = itemLength.toLong())
            var count = ((estAvailable + 1L) / (itemLength + 1L)).toInt().coerceAtLeast(minimumValue = 1)
            var baseSuffix = """],"$countFieldName":$count,"pad":""}"""
            while (count > 1 && prefix.length.toLong() + itemsByteLength(count = count) + baseSuffix.length.toLong() > totalBytes) {
                count--
                baseSuffix = """],"$countFieldName":$count,"pad":""}"""
            }
            val padLen = (totalBytes - prefix.length.toLong() - itemsByteLength(count = count) - baseSuffix.length.toLong())
                .coerceAtLeast(minimumValue = 0L)
                .toInt()
            itemCount = count
            suffix = if (padLen == 0) {
                baseSuffix
            } else {
                """],"$countFieldName":$count,"pad":"${"x".repeat(n = padLen)}"}"""
            }
        }

        private fun itemsByteLength(count: Int): Long =
            count.toLong() * itemLength.toLong() + (count - 1).toLong()

        fun openSource(): Source = object : Source {
            private var stage = 0
            private var nextItem = 1
            private var pendingBytes = prefix.encodeToByteArray()
            private var pendingOffset = 0

            override fun read(sink: Buffer, byteCount: Long): Long {
                if (byteCount <= 0L) return 0L
                if (stage == 3) return -1L
                var totalRead = 0L
                while (totalRead < byteCount && stage != 3) {
                    if (pendingOffset >= pendingBytes.size) {
                        advanceStage()
                        if (stage == 3) break
                    }
                    val available = pendingBytes.size - pendingOffset
                    val toCopy = minOf(available.toLong(), byteCount - totalRead).toInt()
                    sink.write(source = pendingBytes, offset = pendingOffset, byteCount = toCopy)
                    pendingOffset += toCopy
                    totalRead += toCopy
                }
                return if (totalRead == 0L) -1L else totalRead
            }

            private fun advanceStage() {
                pendingOffset = 0
                when (stage) {
                    0 -> {
                        stage = 1
                        pendingBytes = itemFormatter(nextItem++).encodeToByteArray()
                    }
                    1 -> {
                        if (nextItem <= itemCount) {
                            val item = itemFormatter(nextItem++)
                            pendingBytes = ",$item".encodeToByteArray()
                        } else {
                            stage = 2
                            pendingBytes = suffix.encodeToByteArray()
                        }
                    }
                    2 -> {
                        stage = 3
                        pendingBytes = ByteArray(size = 0)
                    }
                }
            }

            override fun timeout(): Timeout = Timeout.NONE
            override fun close() = Unit
        }

        companion object {
            fun forResponse(label: String, targetBytes: Long): LargeJsonSpec {
                val prefix = """{"status":true,"label":"$label","targetBytes":$targetBytes,"generatedAt":"2026-12-31T10:15:00Z","currency":"USD","meta":{"page":1,"region":"us-east-1","cacheHit":false,"traceId":"tr-sample-large"},"items":["""
                val formatter: (Int) -> String = ::formatFixedLargeResponseItem
                return LargeJsonSpec(
                    prefix = prefix,
                    countFieldName = "totalCount",
                    totalBytes = targetBytes,
                    itemLength = formatter(1).length,
                    itemFormatter = formatter,
                )
            }
        }
    }

    private class StreamingJsonResponseBody(
        private val mediaType: MediaType,
        private val spec: LargeJsonSpec,
    ) : ResponseBody() {
        override fun contentType(): MediaType = mediaType
        override fun contentLength(): Long = spec.totalBytes
        override fun source(): BufferedSource = spec.openSource().buffer()
    }

    /** Utility to log an exception check cleanly without crashing the host app. */
    fun safeLogIoError(error: IOException) {
        AppTrace.logEvent(
            title = "OfflineNetworkError",
            subtitle = error.message ?: "Network unreachable",
            meta = "Demo OkHttp",
        )
    }
}
