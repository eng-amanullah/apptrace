package com.apptrace.sample.data

import com.apptrace.AppTrace
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

object SampleDataGenerator {
    val jsonMediaType = "application/json; charset=utf-8".toMediaType()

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
                when {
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
                    path.contains("/api/v2/demo/large-1mb") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .body(buildDemoLargeJson(500).toResponseBody(jsonMediaType))
                        .build()
                    path.contains("/api/v2/demo/large-5mb") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .body(buildDemoLargeJson(2500).toResponseBody(jsonMediaType))
                        .build()
                    path.contains("/api/v2/demo/large-10mb") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .body(buildDemoLargeJson(5000).toResponseBody(jsonMediaType))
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
}
