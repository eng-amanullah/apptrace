package com.apptrace.sample

import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.height
import androidx.compose.ui.viewinterop.AndroidView
import com.apptrace.feature.inspector.navigation.WebStudioRoute
import com.apptrace.feature.webview.WebViewToolkit
import com.apptrace.feature.webview.engine.WebViewRegistry
import com.apptrace.feature.webview.model.WebViewConsoleLevel
import com.apptrace.feature.mockstudio.engine.MockSiteBuilderEngine
import com.apptrace.feature.mockstudio.engine.MockSiteLocalRuntime
import com.apptrace.feature.mockstudio.engine.MockSiteProjectStore
import com.apptrace.feature.mockstudio.model.MockSiteComponentType
import com.apptrace.feature.mockstudio.model.MockSitePage
import com.apptrace.feature.mockstudio.model.MockSiteProject
import com.apptrace.feature.mockstudio.model.MockSiteSourceType
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apptrace.AppTrace
import com.apptrace.core.ui.R as CoreUiR
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.BufferedSink
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import androidx.core.net.toUri

class MainActivity : FragmentActivity() {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private var cachedMaxAgeTimestamp: Long = 0L
    private var cachedMaxAgeBody: String? = null

    /**
     * Offline demo OkHttp client routed through [AppTrace.okhttpInterceptor] so every
     * UI state (long URL/path, headers/body, empty headers, empty 204, 406 error, large JSON,
     * timeout) can be previewed immediately without internet access.
     */
    private val demoClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(AppTrace.okhttpInterceptor())
            .addInterceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                when {
                    path.endsWith("/demo/timeout") ->
                        throw SocketTimeoutException("Simulated connect timeout after 10000ms")

                    path.endsWith("/demo/offline") ->
                        throw UnknownHostException("Unable to resolve host api.example.com")

                    path.endsWith("/demo/reset") ->
                        throw IOException("Connection reset by peer")

                    path.endsWith("/demo/xml") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/xml; charset=utf-8")
                        .body(
                            body = """<?xml version="1.0" encoding="UTF-8"?><catalog><item id="1"><name>Starter Plan</name><price>19</price></item></catalog>"""
                                .toResponseBody(contentType = "application/xml".toMediaType()),
                        )
                        .build()

                    path.endsWith("/demo/html") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "text/html; charset=utf-8")
                        .body(
                            body = """<!DOCTYPE html><html><body><h1>AppTrace Demo</h1><p>Sample HTML response.</p></body></html>"""
                                .toResponseBody(contentType = "text/html".toMediaType()),
                        )
                        .build()

                    path.endsWith("/demo/plain") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "text/plain; charset=utf-8")
                        .body(body = "OK - plain text response body from AppTrace demo".toResponseBody(contentType = "text/plain".toMediaType()))
                        .build()

                    path.endsWith("/demo/broken-json") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json")
                        .body(body = """{"broken":true,"missing_quote:123""".toResponseBody(contentType = jsonMediaType))
                        .build()

                    path.contains("/demo/status/") -> {
                        val code = path.substringAfterLast('/').toIntOrNull() ?: 500
                        val msg = when (code) {
                            201 -> "Created"
                            304 -> "Not Modified"
                            400 -> "Bad Request"
                            401 -> "Unauthorized"
                            403 -> "Forbidden"
                            404 -> "Not Found"
                            422 -> "Unprocessable Entity"
                            429 -> "Too Many Requests"
                            500 -> "Internal Server Error"
                            502 -> "Bad Gateway"
                            503 -> "Service Unavailable"
                            else -> "Status $code"
                        }
                        Response.Builder()
                            .request(request = req)
                            .protocol(protocol = Protocol.HTTP_1_1)
                            .code(code = code)
                            .message(message = msg)
                            .header(name = "Content-Type", value = "application/json")
                            .apply {
                                if (code == 429) header(name = "Retry-After", value = "30")
                                if (code == 304) header(name = "Cache-Control", value = "max-age=300")
                            }
                            .body(
                                body = (if (code == 304) "" else """{"status":$code,"message":"$msg","traceId":"tr-demo-$code"}""")
                                    .toResponseBody(contentType = jsonMediaType),
                            )
                            .build()
                    }

                    path.endsWith("/demo/many-res-headers-no-body") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 204)
                        .message(message = "No Content")
                        .apply {
                            for (i in 1..20) {
                                header(name = "X-Res-Header-$i", value = "response-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                            }
                        }
                        .body(body = "".toResponseBody(contentType = null))
                        .build()

                    path.endsWith("/demo/many-both-headers-body") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .apply {
                            for (i in 1..20) {
                                header(name = "X-Res-Header-$i", value = "response-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                            }
                        }
                        .body(
                            body = """{"status":true,"message":"Many headers + body demo","items":[1,2,3,4,5],"meta":{"page":1,"total":20}}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    path.endsWith("/demo/empty-204") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 204)
                        .message(message = "No Content")
                        .body(body = "".toResponseBody(contentType = null))
                        .build()

                    path.endsWith("/demo/no-headers-body") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .body(
                            body = """{"nonce":"9f41b2c8-77d1-4a0e","expiresIn":300,"mocked":true}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    path.endsWith("/demo/error-406") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 406)
                        .message(message = "Not Acceptable")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "Cache-Control", value = "no-cache, no-store")
                        .header(name = "X-Trace-Id", value = "46628681830876872")
                        .body(
                            body = """{"status":false,"code":"406.101.002","message":"Invalid username or password!"}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    path.endsWith("/demo/cached-max-age") -> {
                        val now = System.currentTimeMillis()
                        val existingBody = cachedMaxAgeBody
                        val isHit = existingBody != null && (now - cachedMaxAgeTimestamp) < 60_000L
                        if (isHit) {
                            val cachedResp = Response.Builder()
                                .request(request = req)
                                .protocol(protocol = Protocol.HTTP_1_1)
                                .code(code = 200)
                                .message(message = "OK")
                                .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                                .header(name = "Cache-Control", value = "public, max-age=60")
                                .receivedResponseAtMillis(receivedResponseAtMillis = cachedMaxAgeTimestamp)
                                .sentRequestAtMillis(sentRequestAtMillis = cachedMaxAgeTimestamp)
                                .build()
                            Response.Builder()
                                .request(request = req)
                                .protocol(protocol = Protocol.HTTP_1_1)
                                .code(code = 200)
                                .message(message = "OK")
                                .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                                .header(name = "Cache-Control", value = "public, max-age=60")
                                .cacheResponse(cacheResponse = cachedResp)
                                .body(body = existingBody.toResponseBody(contentType = jsonMediaType))
                                .build()
                        } else {
                            val freshBody = """{"status":true,"cacheMaxAgeSec":60,"servedAtMillis":$now,"items":["alpha","beta"]}"""
                            cachedMaxAgeTimestamp = now
                            cachedMaxAgeBody = freshBody
                            Response.Builder()
                                .request(request = req)
                                .protocol(protocol = Protocol.HTTP_1_1)
                                .code(code = 200)
                                .message(message = "OK")
                                .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                                .header(name = "Cache-Control", value = "public, max-age=60")
                                .body(body = freshBody.toResponseBody(contentType = jsonMediaType))
                                .build()
                        }
                    }

                    path.endsWith("/demo/auth-profile") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "Set-Cookie", value = "apptrace_session=demo-secret-cookie-42; Path=/; HttpOnly")
                        .header(name = "X-Request-Id", value = "req-auth-demo-001")
                        .body(
                            body = """{"user":"demo","hasAuthHeader":${req.header("Authorization") != null},"hasApiKey":${req.header("X-Api-Key") != null}}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    path.endsWith("/demo/large-catalog") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .apply {
                            largeCatalogResponseHeaders.forEach { (name, value) ->
                                header(name = name, value = value)
                            }
                        }
                        .body(
                            body = buildHugeCatalogJson()
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    path.contains("/demo/large-data/") -> {
                        val slug = path.substringAfterLast(delimiter = "/")
                        val preset = largeDataPresets.firstOrNull { it.slug.equals(other = slug, ignoreCase = true) }
                        val sizeBytes = req.url.queryParameter("sizeBytes")?.toLongOrNull()
                            ?: preset?.sizeBytes
                            ?: largeResponseTargetBytes.toLong()
                        val label = preset?.label ?: "${sizeBytes / (1024L * 1024L)}MB"
                        val responseSpec = LargeJsonSpec.forResponse(label = label, targetBytes = sizeBytes)
                        Response.Builder()
                            .request(request = req)
                            .protocol(protocol = Protocol.HTTP_1_1)
                            .code(code = 200)
                            .message(message = "OK")
                            .apply {
                                largeCatalogResponseHeaders.forEach { (name, value) ->
                                    if (name != "X-Target-Payload-Bytes" && name != "ETag") {
                                        header(name = name, value = value)
                                    }
                                }
                                header(name = "X-Target-Payload-Bytes", value = sizeBytes.toString())
                                header(name = "Content-Length", value = responseSpec.totalBytes.toString())
                                header(name = "ETag", value = "\"large-data-${slug}-sha256-demo\"")
                            }
                            .body(body = StreamingJsonResponseBody(mediaType = jsonMediaType, spec = responseSpec))
                            .build()
                    }

                    path.endsWith("/demo/deeplinks") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "Location", value = "apptrace://sample/details?id=777")
                        .body(
                            body = """{"status":"success","redirect_url":"apptrace://sample/checkout?orderId=9901","promo_link":"gpretail://offer/summer_deal","web_link":"https://example.com/products/42"}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    else -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "X-Request-Id", value = "req-918273645")
                        .body(
                            body = """{"deviceId":"c8a91f02-99b4-41d0","status":"verified","appVersion":"1.0.4-demo"}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()
                }
            }
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AppTrace.init(context = this)
        AppTrace.setOnCrashListener { _, event ->
            android.util.Log.d("AppTraceSample", "Crash captured for custom API export: ${event.title}")
        }
        installLeakWatcherIfAvailable()
        handleIncomingDeeplink(intent = intent)
        val statusInitial = getString(CoreUiR.string.apptrace_sample_status_initial)
        val statusLoggedCrash = getString(CoreUiR.string.apptrace_sample_status_logged_crash)
        val statusLoggedAnr = getString(CoreUiR.string.apptrace_sample_status_logged_anr)
        val statusLoggedEvent = getString(CoreUiR.string.apptrace_sample_status_logged_event)

        setContent {
            val scope = rememberCoroutineScope()
            var status by remember { mutableStateOf(value = statusInitial) }

            LaunchedEffect(key1 = intent) {
                intent?.data?.let { uri ->
                    status = "Navigated via Deeplink: $uri"
                }
            }

            fun triggerDemoRequest(label: String, request: Request) {
                scope.launch {
                    status = "Calling $label..."
                    val result = withContext(context = Dispatchers.IO) {
                        runCatching {
                            demoClient.newCall(request = request).execute().use { res ->
                                "$label → HTTP ${res.code} ${res.message}"
                            }
                        }.getOrElse { err ->
                            if (err is OutOfMemoryError) {
                                "$label → Out of memory (device heap limit exceeded)"
                            } else {
                                "$label → Error: ${err.message}"
                            }
                        }
                    }
                    status = result
                }
            }

            AppTrace.Overlay(context = this) {
                MaterialTheme {
                    val tabTitles = listOf("API & Mocks", "DB & Prefs", "Events & Leaks", "Screens & Jobs", "Admin Tools", "Web & WebView")
                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabTitles.size })

                    Scaffold(
                        bottomBar = {
                            Surface(tonalElevation = 2.dp) {
                                Button(
                                    onClick = { AppTrace.openInspector(context = this@MainActivity) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_open_inspector))
                                }
                            }
                        },
                    ) { padding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues = padding),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(id = CoreUiR.string.apptrace_sample_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }

                            TabRow(selectedTabIndex = pagerState.currentPage) {
                                tabTitles.forEachIndexed { index, title ->
                                    Tab(
                                        selected = pagerState.currentPage == index,
                                        onClick = {
                                            scope.launch { pagerState.animateScrollToPage(page = index) }
                                        },
                                        text = { Text(text = title) },
                                    )
                                }
                            }

                            HorizontalPager(
                                state = pagerState,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(weight = 1f),
                            ) { page ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(state = rememberScrollState())
                                        .padding(all = 16.dp),
                                ) {
                                    when (page) {
                                    0 -> {

                            Button(
                                onClick = {
                                    val req = Request.Builder()
                                        .url(
                                            "https://api-demo.apptrace.example.com" +
                                                "/api/v2/workspaces/demo-studio-01/projects/sample-catalog" +
                                                "/collections/featured-items/recommendations/active" +
                                                "?channel=ANDROID_APP&appVersion=1.0.4-demo" +
                                                "&accountId=acct-10042&requestId=46628681-8308-7687-99aa-bbccddeeff00" +
                                                "&includeArchived=false&sortBy=rankAscending",
                                        )
                                        .header(
                                            name = "Authorization",
                                            value = "Bearer sample.jwt.token.apptrace-demo-preview-value",
                                        )
                                        .header(
                                            name = "X-Request-Id",
                                            value = "46628681-8308-7687-99aa-bbccddeeff00",
                                        )
                                        .get()
                                        .build()
                                    triggerDemoRequest(label = "Long URL 200", request = req)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Call Long URL & Endpoint (Offline)")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = "UI State Demos (Offline)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/full-200")
                                            .header(
                                                name = "Authorization",
                                                value = "Bearer sample.demo.token-value-for-expand-toggle",
                                            )
                                            .header(name = "X-App-Version", value = "1.0.4-demo")
                                            .post(
                                                body = """{"deviceId":"c8a91f02","platform":"ANDROID"}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "200 Full", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "200 Full")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/error-406")
                                            .header(name = "X-Client-Type", value = "ANDROID")
                                            .post(
                                                body = """{"username":"demo","grantType":"password"}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "406 Error", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "406 Error")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/no-headers-body")
                                            .post(
                                                body = """{"deviceId":"c8a91f02","timestamp":1798014104}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "No Headers + Body", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "No Headers")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/empty-204")
                                            .delete()
                                            .build()
                                        triggerDemoRequest(label = "Empty 204", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Empty 204")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val payload = withContext(context = Dispatchers.Default) {
                                                buildLargeRequestPayloadJson()
                                            }
                                            val req = Request.Builder()
                                                .url("https://api.example.com/demo/large-catalog")
                                                .apply {
                                                    largeCatalogRequestHeaders.forEach { (name, value) ->
                                                        header(name = name, value = value)
                                                    }
                                                }
                                                .post(body = payload.toRequestBody(contentType = jsonMediaType))
                                                .build()
                                            triggerDemoRequest(label = "Large JSON", request = req)
                                        }
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Large JSON")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/timeout")
                                            .get()
                                            .build()
                                        triggerDemoRequest(label = "Timeout", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Timeout Err")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/empty-204")
                                            .apply {
                                                for (i in 1..20) {
                                                    header(name = "X-Req-Header-$i", value = "request-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                                                }
                                            }
                                            .get()
                                            .build()
                                        triggerDemoRequest(label = "Req Hdr (No Body)", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Req Hdr Only")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/no-headers-body")
                                            .apply {
                                                for (i in 1..20) {
                                                    header(name = "X-Req-Header-$i", value = "request-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                                                }
                                            }
                                            .post(
                                                body = """{"demo":"many-request-headers-with-body","count":20}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "Req Hdr + Body", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Req Hdr + Body")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/many-res-headers-no-body")
                                            .get()
                                            .build()
                                        triggerDemoRequest(label = "Res Hdr (No Body)", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Res Hdr Only")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/many-both-headers-body")
                                            .apply {
                                                for (i in 1..20) {
                                                    header(name = "X-Req-Header-$i", value = "request-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                                                }
                                            }
                                            .post(
                                                body = """{"demo":"both-many-headers-and-body","count":20}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "Both Hdr + Body", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Both Hdr + Body")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val req = Request.Builder()
                                        .url("https://api.example.com/demo/cached-max-age")
                                        .header(name = "Accept", value = "application/json")
                                        .get()
                                        .build()
                                    triggerDemoRequest(label = "Cached (max-age)", request = req)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Cached (max-age=60s)")
                            }

                            OutlinedButton(
                                onClick = {
                                    val req = Request.Builder()
                                        .url("https://api.example.com/demo/auth-profile")
                                        .header(name = "Authorization", value = "Bearer demo-jwt-token-xyz-987654")
                                        .header(name = "X-Api-Key", value = "demo-api-key-123456")
                                        .header(name = "Accept", value = "application/json")
                                        .get()
                                        .build()
                                    triggerDemoRequest(label = "Auth Headers", request = req)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Auth & API Key Headers (Test Redaction)")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "HTTP Methods & Forms",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val methodItems = listOf(
                                Triple("PUT 200", "PUT", """{"name":"updated"}"""),
                                Triple("PATCH 200", "PATCH", """{"active":true}"""),
                                Triple("HEAD 200", "HEAD", null),
                                Triple("OPTIONS 204", "OPTIONS", null),
                                Triple("POST 201", "POST", """{"create":true}"""),
                                Triple("Form POST", "FORM", null),
                            )
                            methodItems.chunked(size = 2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { (label, method, body) ->
                                        OutlinedButton(
                                            onClick = {
                                                val builder = Request.Builder()
                                                when (method) {
                                                    "POST" -> builder
                                                        .url("https://api.example.com/demo/status/201")
                                                        .post(body.orEmpty().toRequestBody(jsonMediaType))
                                                    "FORM" -> builder
                                                        .url("https://api.example.com/demo/full-200")
                                                        .post(
                                                            "user=demo&role=qa"
                                                                .toRequestBody("application/x-www-form-urlencoded".toMediaType()),
                                                        )
                                                    "HEAD" -> builder
                                                        .url("https://api.example.com/demo/full-200")
                                                        .head()
                                                    "OPTIONS" -> builder
                                                        .url("https://api.example.com/demo/empty-204")
                                                        .method("OPTIONS", null)
                                                    else -> builder
                                                        .url("https://api.example.com/demo/full-200")
                                                        .method(method, body?.toRequestBody(jsonMediaType))
                                                }
                                                triggerDemoRequest(label = label, request = builder.build())
                                            },
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            Text(text = label)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Status Codes (3xx / 4xx / 5xx)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val statusCodes = listOf(304, 400, 401, 403, 404, 422, 429, 500, 502, 503)
                            statusCodes.chunked(size = 2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { code ->
                                        OutlinedButton(
                                            onClick = {
                                                val req = Request.Builder()
                                                    .url("https://api.example.com/demo/status/$code")
                                                    .get()
                                                    .build()
                                                triggerDemoRequest(label = "HTTP $code", request = req)
                                            },
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            Text(text = "HTTP $code")
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Content Types & Network Errors",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val extraScenarios = listOf(
                                "XML" to "https://api.example.com/demo/xml",
                                "HTML" to "https://api.example.com/demo/html",
                                "Plain Text" to "https://api.example.com/demo/plain",
                                "Broken JSON" to "https://api.example.com/demo/broken-json",
                                "Offline Err" to "https://api.example.com/demo/offline",
                                "Deeplinks API" to "https://api.example.com/demo/deeplinks",
                            )
                            extraScenarios.chunked(size = 2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { (label, url) ->
                                        OutlinedButton(
                                            onClick = {
                                                val req = Request.Builder().url(url).get().build()
                                                triggerDemoRequest(label = label, request = req)
                                            },
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            Text(text = label)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Large Data",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Sends matching request & response JSON bodies of the selected size.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            largeDataPresets.chunked(size = 4).forEach { rowPresets ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    rowPresets.forEach { preset ->
                                        OutlinedButton(
                                            onClick = {
                                                val requestSpec = LargeJsonSpec.forRequest(
                                                    label = preset.label,
                                                    targetBytes = preset.sizeBytes,
                                                )
                                                val req = Request.Builder()
                                                    .url("https://api.example.com/demo/large-data/${preset.slug}?sizeBytes=${preset.sizeBytes}")
                                                    .apply {
                                                        largeCatalogRequestHeaders.forEach { (name, value) ->
                                                            if (name != "X-Target-Payload-Bytes") {
                                                                header(name = name, value = value)
                                                            }
                                                        }
                                                        header(
                                                            name = "X-Target-Payload-Bytes",
                                                            value = preset.sizeBytes.toString(),
                                                        )
                                                    }
                                                    .post(
                                                        body = StreamingJsonRequestBody(
                                                            mediaType = jsonMediaType,
                                                            spec = requestSpec,
                                                        ),
                                                    )
                                                    .build()
                                                triggerDemoRequest(
                                                    label = "Large ${preset.label}",
                                                    request = req,
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            Text(text = preset.label, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Deeplink Navigation Testing",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            "apptrace://sample/checkout?orderId=9901".toUri(),
                                        )
                                        startActivity(intent)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "AppTrace Scheme")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val intent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            "gpretail://offer/summer_deal".toUri(),
                                        )
                                        startActivity(intent)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "GPRetail Scheme")
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Mock Rules Management",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.addMockRule(
                                            com.apptrace.domain.model.MockRule(
                                                id = "sample_mock_1",
                                                method = "GET",
                                                pathPattern = "/demo/full-200",
                                                statusCode = 200,
                                                responseBody = """{"status":true,"mocked":true,"msg":"Interception via AppTrace.addMockRule"}""",
                                            ),
                                        )
                                        status = "Added Mock Rule: /demo/full-200 -> 200 OK"
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Add Mock Rule")
                                }
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.toggleMockRule(id = "sample_mock_1")
                                        status = "Toggled Mock Rule 'sample_mock_1'"
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Toggle Rule")
                                }
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.removeMockRule(id = "sample_mock_1")
                                        status = "Removed Mock Rule 'sample_mock_1'"
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Remove Rule")
                                }
                            }
                            }
                                    1 -> {
                                        Text(
                                            text = "Database & Preference Demos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Seeds Room tables (user_sessions, feature_flags, pending_uploads), SharedPreferences, DataStore, and SecureStorage.",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                seedDemoData()
                                                status = "Seeded Local DB tables & Preference stores"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Seed DB & Prefs")
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.clearDbTable(name = "user_sessions")
                                                    status = "Cleared DB table 'user_sessions'"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Clear Table")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.refreshDbTables()
                                                    status = "Refreshed local DB tables"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Refresh DB")
                                            }
                                        }
                                    }
                                    2 -> {
                                        Text(
                                            text = "Crash, ANR, Event & Leak Demos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.logCrash(
                                                        throwable = IllegalStateException("Simulated checkout crash"),
                                                        subtitle = "CheckoutScreen",
                                                    )
                                                    status = statusLoggedCrash
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_crash))
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.logAnr(
                                                        title = "Main thread stalled",
                                                        blockedMs = 5400L,
                                                        subtitle = "Prefs.commit",
                                                    )
                                                    status = statusLoggedAnr
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_anr))
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.logEvent(
                                                        title = "button_clicked",
                                                        subtitle = "home_screen",
                                                    )
                                                    status = statusLoggedEvent
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_event))
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val leaked = Any()
                                                    simulatedLeaks.add(element = leaked)
                                                    AppTrace.watchLeak(
                                                        target = leaked,
                                                        reason = "Simulated retained sample object",
                                                    )
                                                    status = "Watching simulated leak — check Device Studio → Leaks in 6s"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Simulate Leak")
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                startActivity(android.content.Intent(this@MainActivity, LeakingSampleActivity::class.java))
                                                status = "Launched LeakingSampleActivity — check Device Studio → Leaks in 6s"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Launch Leaked Activity (Real Activity Leak)")
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    android.util.Log.d("SampleTag", "Sample debug logcat output at ${System.currentTimeMillis()}")
                                                    android.util.Log.w("SampleTag", "Sample warning logcat output at ${System.currentTimeMillis()}")
                                                    android.util.Log.e("SampleTag", "Sample error logcat output at ${System.currentTimeMillis()}")
                                                    status = "Wrote D/W/E logs to Logcat"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Logcat (D/W/E)")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.logEvent(
                                                        title = "select_content",
                                                        subtitle = """{"content_type":"button","item_id":"sample_101"}""",
                                                        meta = "Firebase Analytics",
                                                    )
                                                    AppTrace.logEvent(
                                                        title = "page_view",
                                                        subtitle = """{"page":"checkout","referrer":"home"}""",
                                                        meta = "Mixpanel",
                                                    )
                                                    status = "Logged Firebase & Mixpanel events"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Analytics Events")
                                            }
                                        }
                                    }
                                    3 -> {
                                        Text(
                                            text = "Screens & Background Job Demos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        LiveRecomposeTickerCard()
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    repeat(times = 12) { idx ->
                                                        AppTrace.trackRecomposition(
                                                            name = if (idx % 3 == 0) "SampleHeader" else "ProductCard",
                                                            tag = "SampleScreen",
                                                        )
                                                        kotlinx.coroutines.delay(timeMillis = 80L)
                                                    }
                                                    status = "Tracked 12 recompositions — check Device Studio → Screens → Compose"
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Recomposition")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    val tag = "demo_lifecycle_fragment"
                                                    val frag = DemoLifecycleFragment()
                                                    supportFragmentManager.beginTransaction()
                                                        .add(frag, tag)
                                                        .commitNow()
                                                    kotlinx.coroutines.delay(timeMillis = 300L)
                                                    supportFragmentManager.beginTransaction()
                                                        .remove(frag)
                                                        .commitNow()
                                                    status = "Triggered Fragment lifecycle — check Device Studio → Screens → Lifecycle"
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Fragment Lifecycle")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    AppTrace.recordScreen(name = "com.apptrace.sample.ui.HomeScreen", event = "RESUMED")
                                                    kotlinx.coroutines.delay(timeMillis = 120L)
                                                    AppTrace.recordScreen(
                                                        name = "com.apptrace.sample.ui.HomeScreen",
                                                        event = "PAUSED",
                                                        durationMs = 1_240L,
                                                    )
                                                    AppTrace.recordScreen(name = "com.apptrace.sample.ui.CheckoutScreen", event = "RESUMED")
                                                    status = "Recorded Compose screen events — check Device Studio → Screens → Lifecycle"
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Compose Screen Lifecycle")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                recordDemoBackgroundJobs()
                                                status = "Simulated WorkManager & JobScheduler jobs — check Device Studio → Tools → Background Jobs"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Background Jobs")
                                        }
                                    }
                                    4 -> {
                                        Text(
                                            text = "SDK Admin Tools",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.openAsBubble(context = this@MainActivity)
                                                    status = "Opened OS Floating Bubble"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Open OS Bubble")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.requestNotificationPermission(activity = this@MainActivity)
                                                    status = "Requested notification permission"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Notification Perms")
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.pruneExpiredLogs()
                                                    status = "Pruned expired network logs"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Prune Expired Logs")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    AppTrace.clearAll()
                                                    status = "Cleared ALL SDK data (logs, events, mocks, DB, recompositions, leaks)"
                                                },
                                                modifier = Modifier.weight(weight = 1f),
                                            ) {
                                                Text(text = "Clear ALL SDK Data")
                                            }
                                        }
                                    }
                                    else -> {
                                        SampleWebViewSection(
                                            activity = this@MainActivity,
                                            onStatusChange = { status = it },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingDeeplink(intent = intent)
    }

    private fun handleIncomingDeeplink(intent: android.content.Intent) {
        val uri = intent.data ?: return
        android.util.Log.d("SampleDeeplink", "Received deeplink intent: $uri")
    }

    private fun seedDemoData() {
        val now = System.currentTimeMillis()

        // Local DB: Multi-row table with mixed types (tests expansion & pagination)
        val sessionRows = (1..25).map { idx ->
            mapOf(
                "id" to idx.toString(),
                "userId" to "user_${1000 + idx}",
                "tokenExpiry" to (1798017600L + idx * 3600L).toString(),
                "role" to when (idx % 3) {
                    0 -> "ADMIN"
                    1 -> "EDITOR"
                    else -> "VIEWER"
                },
                "isVerified" to if (idx % 2 == 0) "1" else "0",
                "lastError" to if (idx % 5 == 0) "SYNC_RETRY_PENDING" else null,
            )
        }
        AppTrace.registerDbTable(
            DbTable(
                name = "user_sessions",
                type = DbStoreType.ROOM,
                columns = listOf("id", "userId", "tokenExpiry", "role", "isVerified", "lastError"),
                rows = sessionRows,
                updatedAtMillis = now,
            ),
        )

        // Local DB: SQLite table with feature flags
        AppTrace.registerDbTable(
            DbTable(
                name = "feature_flags",
                type = DbStoreType.SQLITE,
                columns = listOf("flagKey", "enabled", "rolloutPct", "environment", "notes"),
                rows = listOf(
                    mapOf("flagKey" to "mock_v2", "enabled" to "true", "rolloutPct" to "100", "environment" to "dev", "notes" to "Enabled for testing"),
                    mapOf("flagKey" to "new_onboarding", "enabled" to "false", "rolloutPct" to "25", "environment" to "prod", "notes" to "A/B test cohort B"),
                    mapOf("flagKey" to "biometric_gate", "enabled" to "true", "rolloutPct" to "50", "environment" to "dev", "notes" to null),
                ),
                updatedAtMillis = now,
            ),
        )

        // Local DB: Empty table (tests empty state)
        AppTrace.registerDbTable(
            DbTable(
                name = "pending_uploads",
                type = DbStoreType.ROOM,
                columns = listOf("id", "filePath", "retryCount", "createdAt"),
                rows = emptyList(),
                updatedAtMillis = now,
            ),
        )

        // Preferences: SharedPreferences XML with String (long & short), Boolean, Long, Double, Null/Empty
        AppTrace.registerDbTable(
            DbTable(
                name = "sample_app_prefs.xml",
                type = DbStoreType.SHARED_PREFS,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf(
                        "key" to "sample_session_token",
                        "value" to "sample.header.payload.signature-value-apptrace-demo-0123456789abcdef",
                    ),
                    mapOf("key" to "account_id", "value" to "acct_10042"),
                    mapOf("key" to "onboarding_completed", "value" to "true"),
                    mapOf("key" to "dark_mode_override", "value" to "false"),
                    mapOf("key" to "environment", "value" to "demo"),
                    mapOf("key" to "last_sync_epoch", "value" to "1798014105"),
                    mapOf("key" to "retry_backoff_factor", "value" to "1.5"),
                    mapOf("key" to "empty_note", "value" to ""),
                    mapOf("key" to "nullable_tag", "value" to null),
                ),
                updatedAtMillis = now,
            ),
        )

        // Preferences: DataStore
        AppTrace.registerDbTable(
            DbTable(
                name = "app_prefs",
                type = DbStoreType.DATA_STORE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "theme", "value" to "system"),
                    mapOf("key" to "language", "value" to "en"),
                    mapOf("key" to "onboarding_done", "value" to "true"),
                    mapOf("key" to "session_count", "value" to "42"),
                ),
                updatedAtMillis = now,
            ),
        )

        // Preferences: SecureStorage (sensitive)
        AppTrace.registerDbTable(
            DbTable(
                name = "auth_tokens",
                type = DbStoreType.SECURE_STORAGE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "access_token", "value" to "eyJhbGciOiJIUzI1NiJ9.secret_payload_signature"),
                    mapOf("key" to "refresh_token", "value" to "rt_9f8e7d6c5b4a3210"),
                    mapOf("key" to "biometric_enrolled", "value" to "true"),
                ),
                updatedAtMillis = now,
                sensitive = true,
            ),
        )
    }

    private val largeRequestTargetBytes = 5 * 1024 * 1024
    private val largeResponseTargetBytes = 10 * 1024 * 1024

    private val largeDataPresets = listOf(
        LargeDataPreset(label = "500KB", slug = "500kb", sizeBytes = 500L * 1024L),
        LargeDataPreset(label = "1MB", slug = "1mb", sizeBytes = 1L * 1024L * 1024L),
        LargeDataPreset(label = "2MB", slug = "2mb", sizeBytes = 2L * 1024L * 1024L),
        LargeDataPreset(label = "5MB", slug = "5mb", sizeBytes = 5L * 1024L * 1024L),
        LargeDataPreset(label = "10MB", slug = "10mb", sizeBytes = 10L * 1024L * 1024L),
        LargeDataPreset(label = "20MB", slug = "20mb", sizeBytes = 20L * 1024L * 1024L),
        LargeDataPreset(label = "50MB", slug = "50mb", sizeBytes = 50L * 1024L * 1024L),
        LargeDataPreset(label = "100MB", slug = "100mb", sizeBytes = 100L * 1024L * 1024L),
    )

    private val largeCatalogRequestHeaders = listOf(
    "Accept" to "application/json",
    "Content-Type" to "application/json",
    "Accept-Language" to "en-US,en;q=0.9,bn;q=0.8",
    "Accept-Encoding" to "gzip, deflate, br",
    "Authorization" to "Bearer demo-large-catalog-token-abc123",
    "X-Api-Key" to "pk_demo_large_catalog_987654",
    "X-Client-Platform" to "android",
    "X-Client-Version" to "1.0.4-demo",
    "X-Client-Build" to "20261230",
    "X-Device-Id" to "dev-large-json-test-01",
    "X-Device-Model" to "Pixel 9 Pro",
    "X-OS-Version" to "Android 15",
    "X-App-Locale" to "en_US",
    "X-App-Timezone" to "Asia/Dhaka",
    "X-Network-Type" to "wifi",
    "X-Carrier-Name" to "DemoTel",
    "X-Session-Id" to "sess-9c8d7e6f-5a4b-3c2d",
    "X-Request-Id" to "req-large-catalog-90210",
    "X-Correlation-Id" to "corr-7f8a9b0c-1d2e-3f4a",
    "X-Idempotency-Key" to "idem-catalog-sync-20261230",
    "X-Feature-Flags" to "tree_v2,async_parse,lazy_headers",
    "X-Tenant-Id" to "tenant-apptrace-demo",
    "X-Workspace-Id" to "ws-sample-001",
    "X-User-Role" to "qa-engineer",
    "X-Debug-Mode" to "true",
    "X-Caller-Screen" to "MainActivity",
    "X-Catalog-Filter" to "active",
    "X-Target-Payload-Bytes" to largeRequestTargetBytes.toString(),
    "X-Retry-Attempt" to "0",
    "X-Demo-Header-Note" to "large-request-30-headers",
)

private val largeCatalogResponseHeaders = listOf(
    "Content-Type" to "application/json;charset=UTF-8",
    "X-Cache" to "MISS",
    "X-Request-Id" to "req-large-catalog-90210",
    "X-Correlation-Id" to "corr-7f8a9b0c-1d2e-3f4a",
    "X-Trace-Id" to "4bf92f3577b34da6a3ce929d0e0e4736",
    "X-Span-Id" to "00f067aa0ba902b7",
    "X-Server-Region" to "ap-southeast-1",
    "X-Edge-Pop" to "SIN-04",
    "X-Backend-Cluster" to "catalog-prod-blue",
    "X-Backend-Node" to "catalog-node-17",
    "X-Response-Time" to "184ms",
    "X-Upstream-Latency" to "142ms",
    "X-Serialization-Time" to "28ms",
    "X-RateLimit-Limit" to "1000",
    "X-RateLimit-Remaining" to "842",
    "X-RateLimit-Reset" to "1735548600",
    "X-Quota-Tier" to "enterprise",
    "X-Catalog-Version" to "2026.12.30-rc2",
    "X-Schema-Version" to "v4",
    "X-Target-Payload-Bytes" to largeResponseTargetBytes.toString(),
    "X-Compression" to "none",
    "Cache-Control" to "private, max-age=60, must-revalidate",
    "Vary" to "Accept-Encoding, Accept-Language",
    "ETag" to "\"catalog-10mb-sha256-9a3f1c\"",
    "Content-Language" to "en-US",
    "Strict-Transport-Security" to "max-age=31536000; includeSubDomains",
    "X-Content-Type-Options" to "nosniff",
    "X-Frame-Options" to "DENY",
    "X-XSS-Protection" to "0",
    "X-Demo-Header-Note" to "large-response-30-headers",
)

private fun buildLargeRequestPayloadJson(): String =
    buildString(capacity = largeRequestTargetBytes + 1_024) {
        append("""{"batchId":"BATCH-SAMPLE-01","accountCode":"DEMO-1001","submittedAt":"2026-12-25T10:15:00Z","channel":"ANDROID_SAMPLE","tasks":[""")
        var i = 0
        while (length < largeRequestTargetBytes) {
            i++
            if (i > 1) append(',')
            val points = 10 + (i * 13) % 200
            val source = if (i % 3 == 0) "MOBILE" else "WEB"
            append(
                """{"taskId":"TSK-${500000 + i}","owner":"user_${100 + (i % 50)}","source":"$source","category":"cat-${1 + (i % 12)}","points":$points,"priority":${i % 4},"retryCount":${i % 3},"notes":"Sample task item #$i generated locally by the AppTrace demo app for large payload testing."}""",
            )
        }
        append("""],"totalTasks":$i}""")
    }

    private fun buildHugeCatalogJson(): String =
        buildString(capacity = largeResponseTargetBytes + 1_024) {
            val billingCycles = arrayOf("weekly", "monthly", "quarterly", "annual")
            append("""{"status":true,"generatedAt":"2026-12-25T10:15:00Z","currency":"USD","meta":{"page":1,"region":"us-east-1","cacheHit":false,"traceId":"tr-sample-0001"},"items":[""")
            var i = 0
            while (length < largeResponseTargetBytes) {
                i++
                if (i > 1) append(',')
                val available = i % 3 != 0
                val price = 19 + (i * 17) % 500
                val storageGb = 10 + (i * 5) % 500
                val seats = 1 + (i * 3) % 100
                val billingCycle = billingCycles[i % 4]
                append(
                    """{"id":"ITEM-${80000 + i}","sku":"DEMO-$i","name":"Sample Plan #$i (${storageGb}GB, $seats seats)","category":"${if (i % 2 == 0) "team" else "starter"}","price":$price,"discountPrice":${(price * 0.9).toInt()},"available":$available,"featured":${i % 7 == 0},"billingCycle":"$billingCycle","description":"Synthetic catalog item #$i created for testing large JSON parsing, search, and tree scrolling inside AppTrace.","tags":["demo","sample","plan-$billingCycle","tier-${i % 4}"],"specs":{"storageGb":$storageGb,"maxSeats":$seats,"apiCallsPerMin":${(i * 100) % 10000},"autoSync":${i % 2 == 0}},"regions":{"usEast":true,"usWest":$available,"euCentral":true,"apEast":${i % 4 != 0}},"pricingTiers":[{"tier":"standard","amount":$price},{"tier":"annual","amount":${(price * 0.85).toInt()}},{"tier":"enterprise","amount":${(price * 0.75).toInt()}}]}""",
                )
            }
            append("""],"totalCount":$i}""")
        }

    private fun installLeakWatcherIfAvailable() {
        runCatching {
            val clazz = Class.forName("com.apptrace.leaks.utils.LeakWatcher")
            val instance = clazz.getField("INSTANCE").get(null)
            clazz.getMethod("install", android.app.Application::class.java)
                .invoke(instance, application)
        }
    }

    private fun watchLeakIfAvailable(target: Any, reason: String) {
        runCatching {
            val clazz = Class.forName("com.apptrace.leaks.utils.LeakWatcher")
            val instance = clazz.getField("INSTANCE").get(null)
            clazz.getMethod("watch", Any::class.java, String::class.java)
                .invoke(instance, target, reason)
        }
    }

    companion object {
        // Intentionally retains simulated leak targets so LeakWatcher flags them after GC delay.
        private val simulatedLeaks = mutableListOf<Any>()
    }
}

/**
 * Auto-ticks every second with zero button clicks so you can immediately verify
 * Compose recomposition tracking under Device Studio → Compose.
 */
@Composable
private fun LiveRecomposeTickerCard() {
    AppTrace.trackRecomposition(name = "LiveRecomposeTickerCard", tag = "Sample")
    var tick by remember { mutableIntStateOf(value = 0) }
    LaunchedEffect(key1 = Unit) {
        while (true) {
            kotlinx.coroutines.delay(timeMillis = 1_000L)
            tick++
        }
    }
    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "Live auto-recompose tick: $tick (no click needed)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

/** Headless demo fragment used to showcase automatic Fragment lifecycle tracking in Device Studio. */
class DemoLifecycleFragment : Fragment()

/**
 * Sample Activity designed to demonstrate automatic Memory Leak detection by LeakWatcher.
 * Calling [finish] on creation while retaining a static reference causes LeakWatcher
 * to flag a real retained Activity leak in Device Studio → Leaks.
 */
class LeakingSampleActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        retainedLeakedActivity = this
        finish()
    }

    companion object {
        @Volatile
        var retainedLeakedActivity: LeakingSampleActivity? = null
    }
}

private fun recordDemoScreen(
    name: String,
    event: String = "RESUMED",
    durationMs: Long? = null,
) {
    runCatching {
        val clazz = Class.forName("com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker")
        val instance = clazz.getField("INSTANCE").get(null)
        clazz.getMethod("recordScreen", String::class.java, String::class.java, java.lang.Long::class.java)
            .invoke(instance, name, event, durationMs)
    }
}

private fun recordDemoBackgroundJobs() {
    runCatching {
        val registryClass = Class.forName("com.apptrace.feature.tools.devtools.BackgroundJobsRegistry")
        val recordClass = Class.forName("com.apptrace.feature.tools.devtools.BackgroundJobRecord")
        val statusClass = Class.forName("com.apptrace.feature.tools.devtools.BackgroundJobStatus")
        val registryInstance = registryClass.getField("INSTANCE").get(null)
        val recordMethod = registryClass.getMethod("record", recordClass)
        val ctor = recordClass.getConstructor(
            String::class.java,
            String::class.java,
            statusClass,
            Int::class.javaPrimitiveType,
            String::class.java,
            Long::class.javaPrimitiveType,
            String::class.java,
            Map::class.java,
            List::class.java,
        )
        fun enumVal(name: String): Any = statusClass.enumConstants?.first { it.toString() == name }!!
        val now = System.currentTimeMillis()

        val wmSteps = listOf(
            Triple("ENQUEUED", 0, null),
            Triple("RUNNING", 1, null),
            Triple("FAILED", 1, "SocketTimeoutException: timeout after 10s"),
            Triple("SUCCEEDED", 2, null),
        )
        wmSteps.forEachIndexed { idx, (state, attempts, error) ->
            val record = ctor.newInstance(
                "wm_demo_sync_orders",
                "SyncOrdersWorker",
                enumVal(state),
                attempts,
                error,
                now - (wmSteps.size - idx) * 2_000L,
                "WorkManager",
                mapOf(
                    "Work ID" to "demo-4f8b92c1-12ab-4cd0-8f91",
                    "State" to state,
                    "Run Attempts" to attempts.toString(),
                    "Tags" to "com.apptrace.sample.worker.SyncOrdersWorker\norders_sync",
                    "Progress" to if (state == "SUCCEEDED") "100%" else "45%",
                    "Output Data" to if (state == "SUCCEEDED") "Data {syncedCount=18, status=OK}" else "Data {}",
                ),
                emptyList<String>(),
            )
            recordMethod.invoke(registryInstance, record)
        }

        val jobRecord = ctor.newInstance(
            "job_42",
            "UploadLogsJob (#42)",
            enumVal("ENQUEUED"),
            0,
            null,
            now,
            "JobScheduler",
            mapOf(
                "Job ID" to "42",
                "Service" to "com.apptrace.sample.job.UploadLogsJobService",
                "Network" to "UNMETERED",
                "Periodic" to "true",
                "Persisted" to "true",
                "Requires Charging" to "false",
                "Requires Idle" to "false",
                "Interval" to "900000 ms",
            ),
            listOf("Scheduled periodic upload every 15 minutes"),
        )
        recordMethod.invoke(registryInstance, jobRecord)
    }
}

private data class LargeDataPreset(
    val label: String,
    val slug: String,
    val sizeBytes: Long,
)

private val FIXED_BILLING_CYCLES = arrayOf("yearly", "weekly", "annual", "custom")

private fun formatFixedLargeRequestItem(index: Int): String {
    val taskId = (1_000_000 + index).toString()
    val owner = (100 + (index % 50)).toString()
    val source = if (index % 3 == 0) "MOB" else "WEB"
    val category = (10 + (index % 12)).toString()
    val points = (10 + (index * 13) % 90).toString()
    val priority = (index % 4).toString()
    val retryCount = (index % 3).toString()
    return """{"taskId":"TSK-$taskId","owner":"user_$owner","source":"$source","category":"cat-$category","points":$points,"priority":$priority,"retryCount":$retryCount,"notes":"Sample task item #$taskId generated locally by the AppTrace demo app for large payload testing."}"""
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
private class LargeJsonSpec(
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

    fun writeTo(sink: BufferedSink) {
        sink.writeUtf8(string = prefix)
        for (i in 1..itemCount) {
            if (i > 1) sink.writeByte(b = ','.code)
            sink.writeUtf8(string = itemFormatter(i))
        }
        sink.writeUtf8(string = suffix)
    }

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
        fun forRequest(label: String, targetBytes: Long): LargeJsonSpec {
            val prefix = """{"batchId":"BATCH-LARGE-$label","targetBytes":$targetBytes,"submittedAt":"2026-12-25T10:15:00Z","channel":"ANDROID_SAMPLE","tasks":["""
            val formatter: (Int) -> String = ::formatFixedLargeRequestItem
            return LargeJsonSpec(
                prefix = prefix,
                countFieldName = "totalTasks",
                totalBytes = targetBytes,
                itemLength = formatter(1).length,
                itemFormatter = formatter,
            )
        }

        fun forResponse(label: String, targetBytes: Long): LargeJsonSpec {
            val prefix = """{"status":true,"label":"$label","targetBytes":$targetBytes,"generatedAt":"2026-12-25T10:15:00Z","currency":"USD","meta":{"page":1,"region":"us-east-1","cacheHit":false,"traceId":"tr-sample-large"},"items":["""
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

private class StreamingJsonRequestBody(
    private val mediaType: MediaType,
    private val spec: LargeJsonSpec,
) : RequestBody() {
    override fun contentType(): MediaType = mediaType
    override fun contentLength(): Long = spec.totalBytes
    override fun writeTo(sink: BufferedSink) {
        spec.writeTo(sink = sink)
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

@Composable
private fun SampleWebViewSection(
    activity: FragmentActivity,
    onStatusChange: (String) -> Unit,
) {
    var activeWebView by remember { mutableStateOf<WebView?>(null) }
    var activeSessionId by remember { mutableStateOf<String?>(null) }

    Text(
        text = "WebView Toolkit & Mock Studio Demos",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )

    Text(
        text = "Test live WebView discovery, client delegation, DOM/storage snapshots, JS bridge registration, fetch interception, and local Mock Website Studio previews.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Surface(
        tonalElevation = 2.dp,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
    ) {
        AndroidView(
            factory = { ctx ->
                val (wv, sid) = WebViewToolkit.createManagedWebView(
                    context = ctx,
                    label = "Sample Managed WebView",
                    screenName = "SampleWebScreen",
                )
                activeWebView = wv
                activeSessionId = sid
                WebViewToolkit.recordJsBridge(sid, "SampleJsBridge")
                wv.addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun postMessage(msg: String) {
                            WebViewRegistry.recordConsole(sid, WebViewConsoleLevel.INFO, "JS Bridge postMessage: $msg", "SampleJsBridge")
                        }
                    },
                    "SampleJsBridge",
                )
                wv.loadDataWithBaseURL(
                    "https://example.com",
                    """
                    <!DOCTYPE html>
                    <html>
                    <head><title>AppTrace Web Sample</title></head>
                    <body style="font-family: sans-serif; padding: 12px;">
                        <h3>AppTrace Managed WebView Demo</h3>
                        <p>This page demonstrates live DOM snapshots, storage reading, JS bridge calls, and fetch interception.</p>
                        <button onclick="if(window.SampleJsBridge) SampleJsBridge.postMessage('Hello from WebView!');">Call Native JS Bridge</button>
                        <button onclick="fetch('/api/v1/profile').then(r => r.json()).then(d => alert(JSON.stringify(d))).catch(e => alert(e));">Fetch /api/v1/profile</button>
                    </body>
                    </html>
                    """.trimIndent(),
                    "text/html",
                    "UTF-8",
                    null,
                )
                wv
            },
            modifier = Modifier.fillMaxSize(),
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedButton(
            onClick = {
                val sid = activeSessionId ?: return@OutlinedButton
                WebViewRegistry.captureDomSnapshot(sessionId = sid)
                onStatusChange("Captured DOM snapshot — check Web Studio → Inspector → Elements")
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = "Snapshot DOM")
        }
        OutlinedButton(
            onClick = {
                val sid = activeSessionId ?: return@OutlinedButton
                WebViewRegistry.captureStorageSnapshot(sessionId = sid)
                onStatusChange("Read cookies & storage — check Web Studio → Inspector → Storage")
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = "Read Storage")
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedButton(
            onClick = {
                val sid = activeSessionId ?: return@OutlinedButton
                val findings = WebViewRegistry.runSecurityAudit(sessionId = sid)
                onStatusChange("Ran Security Audit (${findings.size} findings) — check Web Studio → Inspector → Security")
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = "Run Security Audit")
        }
        OutlinedButton(
            onClick = {
                val sid = activeSessionId ?: return@OutlinedButton
                WebViewRegistry.injectNetworkObserver(sessionId = sid)
                onStatusChange("Injected Fetch/XHR observer — check Web Studio → Inspector → Network")
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = "Inject Fetch Observer")
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedButton(
            onClick = {
                WebViewToolkit.hintActivity(activity)
                val count = WebViewToolkit.scanViewHierarchy()
                onStatusChange("Scanned view hierarchy ($count new WebViews discovered)")
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = "Scan Screen WebViews")
        }
        OutlinedButton(
            onClick = {
                val wv = activeWebView ?: return@OutlinedButton
                wv.post {
                    wv.evaluateJavascript(
                        "fetch('/api/v1/profile').then(r => r.json()).then(d => console.log('MockedResponse', d));",
                        null,
                    )
                }
                onStatusChange("Triggered in-page fetch('/api/v1/profile') — check Web Studio → Console/Network")
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = "In-Page Fetch Call")
        }
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

    Text(
        text = "Local Mock Website Studio Demo",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )

    OutlinedButton(
        onClick = {
            val store = MockSiteProjectStore(baseDir = activity.filesDir)
            val page = MockSitePage(
                id = "p_sample",
                routePath = "/index.html",
                title = "Sample Mock Site",
                components = listOf(
                    MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HEADER),
                    MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HERO_SECTION),
                    MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.API_BLOCK),
                ),
            )
            val proj = MockSiteProject(
                id = "site_sample_demo",
                name = "Sample Mock Site",
                sourceType = MockSiteSourceType.VISUAL_BUILDER,
                pages = listOf(page),
            )
            val html = MockSiteBuilderEngine.renderPageHtml(proj, page)
            store.writeRenderedEntry(proj, html)
            store.upsert(proj)
            val dir = store.projectDir(proj.id)
            val wv = activeWebView
            if (wv != null) {
                val assetLoader = MockSiteLocalRuntime.createAssetLoader(proj, dir)
                wv.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): WebResourceResponse? {
                        val uri = request?.url ?: return null
                        return assetLoader.shouldInterceptRequest(uri)
                    }
                }
                wv.loadUrl(MockSiteLocalRuntime.virtualStartUrl(proj))
            }
            onStatusChange("Loaded local Mock Website Studio site over virtual HTTPS origin!")
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = "Load Mock Website Studio Site in WebView")
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Button(
            onClick = {
                AppTrace.openInspector(context = activity)
                AppTrace.container.inspectorStore.dispatch(
                    com.apptrace.feature.inspector.mvi.InspectorIntent.PushRoute(
                        WebStudioRoute(),
                    ),
                )
                onStatusChange("Navigated directly to Web Studio inside AppTrace Inspector!")
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = "Open Web Studio")
        }
    }
}
