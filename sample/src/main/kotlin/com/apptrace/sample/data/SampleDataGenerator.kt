package com.apptrace.sample.data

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
import java.util.Locale

/**
 * Metadata for an exact-byte-length sample JSON payload preset.
 */
data class LargeDataPreset(
    val label: String,
    val slug: String,
    val sizeBytes: Long,
)

/**
 * Generates deterministic sample HTTP responses and database seed records for the Sample App.
 */
object SampleDataGenerator {
    val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val largeDataPresets: List<LargeDataPreset> = listOf(
        LargeDataPreset(label = "500 KB", slug = "500kb", sizeBytes = 500L * 1024L),
        LargeDataPreset(label = "1 MB", slug = "1mb", sizeBytes = 1L * 1024L * 1024L),
        LargeDataPreset(label = "2 MB", slug = "2mb", sizeBytes = 2L * 1024L * 1024L),
        LargeDataPreset(label = "5 MB", slug = "5mb", sizeBytes = 5L * 1024L * 1024L),
        LargeDataPreset(label = "10 MB", slug = "10mb", sizeBytes = 10L * 1024L * 1024L),
        LargeDataPreset(label = "20 MB", slug = "20mb", sizeBytes = 20L * 1024L * 1024L),
        LargeDataPreset(label = "50 MB", slug = "50mb", sizeBytes = 50L * 1024L * 1024L),
        LargeDataPreset(label = "100 MB", slug = "100mb", sizeBytes = 100L * 1024L * 1024L),
    )

    private val FIXED_BILLING_CYCLES = arrayOf("yearly", "weekly", "annual", "custom")

    fun buildDemoLargeJson(itemCount: Int): String = buildString {
        append("""{"status":true,"catalog":"AppTrace Megabyte Demo","totalItems":$itemCount,"items":[""")
        for (i in 1..itemCount) {
            if (i > 1) append(",")
            append("""{"id":"item_$i","title":"Sample Product Item #$i","price":${(i * 19.99).toInt()},"category":"electronics","sku":"SKU-$i-APPTRACE-MB-DEMO","inStock":true,"tags":["fast","featured","sale"]}""")
        }
        append("]}")
    }

    fun createDemoOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(AppTrace.okhttpInterceptor())
            .addInterceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                val largePreset = largeDataPresets.firstOrNull { path.endsWith("/api/v2/demo/large-${it.slug}") }
                when {
                    largePreset != null -> {
                        val responseSpec = LargeJsonSpec.forResponse(
                            label = largePreset.slug.uppercase(Locale.US),
                            targetBytes = largePreset.sizeBytes,
                        )
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "application/json; charset=utf-8")
                            .header("X-Demo-Target-Bytes", largePreset.sizeBytes.toString())
                            .header("ETag", "\"large-data-${largePreset.slug}-sha256-demo\"")
                            .body(StreamingJsonResponseBody(mediaType = jsonMediaType, spec = responseSpec))
                            .build()
                    }
                    path.contains("/api/v2/users/profile") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .body("""{"user":{"id":"usr_402","name":"Amina Rahman","role":"Admin","appVersion":"5.0.23-android"}}""".toResponseBody(jsonMediaType))
                        .build()
                    path.contains("/api/v2/orders/checkout") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(201)
                        .message("Created")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .body("""{"orderId":"ORD-99812","status":"SUCCESS","amount":499}""".toResponseBody(jsonMediaType))
                        .build()
                    path.contains("/api/v2/auth/refresh") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(500)
                        .message("Internal Server Error")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .body("""{"error":"token_refresh_failed","code":500}""".toResponseBody(jsonMediaType))
                        .build()
                    path.contains("/api/v2/reports/export") -> {
                        Thread.sleep(1200)
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "application/json; charset=utf-8")
                            .body("""{"status":"EXPORTED","downloadUrl":"https://example.com/report.pdf"}""".toResponseBody(jsonMediaType))
                            .build()
                    }
                    path.contains("/api/v2/health/ping") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(204)
                        .message("No Content")
                        .body("".toResponseBody(null))
                        .build()
                    path.contains("/api/v2/demo/html") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "text/html; charset=utf-8")
                        .body("<!DOCTYPE html><html><body><h1>HTML Response Sample</h1><p>Testing non-JSON HTML in AppTrace</p></body></html>".toResponseBody("text/html; charset=utf-8".toMediaType()))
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
                        .body("Plain text response string from server. Tree & Table pills are disabled!".toResponseBody("text/plain; charset=utf-8".toMediaType()))
                        .build()
                    else -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .body("""{"status":"OK","mocked":true}""".toResponseBody(jsonMediaType))
                        .build()
                }
            }
            .build()
    }

    fun seedDemoDatabases() {
        val now = System.currentTimeMillis()
        AppTrace.registerDbTable(
            DbTable(
                name = "orders_cache",
                type = DbStoreType.ROOM,
                columns = listOf("id", "item", "amount", "status"),
                rows = listOf(
                    mapOf("id" to "1", "item" to "30GB Pack", "amount" to "499", "status" to "SUCCESS"),
                    mapOf("id" to "2", "item" to "500 Min Pack", "amount" to "299", "status" to "SUCCESS"),
                    mapOf("id" to "3", "item" to "10GB Pack", "amount" to "149", "status" to "PENDING"),
                ),
                updatedAtMillis = now,
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "feature_flags",
                type = DbStoreType.SQLITE,
                columns = listOf("flagKey", "enabled", "rolloutPct", "environment"),
                rows = listOf(
                    mapOf("flagKey" to "mock_v2", "enabled" to "true", "rolloutPct" to "100", "environment" to "dev"),
                    mapOf("flagKey" to "new_onboarding", "enabled" to "false", "rolloutPct" to "25", "environment" to "prod"),
                    mapOf("flagKey" to "biometric_gate", "enabled" to "true", "rolloutPct" to "50", "environment" to "dev"),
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
                    mapOf("key" to "access_token", "value" to "eyJhbGciOiJIUzI1NiJ9.secret_payload_signature"),
                    mapOf("key" to "refresh_token", "value" to "rt_9f8e7d6c5b4a3210"),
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
                ),
                updatedAtMillis = now,
            ),
        )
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

    /**
     * Generates deterministic, exact-byte-length ASCII JSON without buffering the whole payload in heap.
     */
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
            private var stage = 0 // 0 = prefix, 1 = items, 2 = suffix, 3 = done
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
}
