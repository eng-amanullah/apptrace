package com.apptrace

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

class AppTraceNoOpTest {

    @Test
    fun noOpInterceptorPassesRequestsThroughUntouched() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(202).setBody("ok-release"))
        server.start()
        try {
            val client = OkHttpClient.Builder()
                .addInterceptor(AppTrace.okhttpInterceptor())
                .build()

            client.newCall(Request.Builder().url(server.url("/health")).build()).execute().use { res ->
                assertEquals(202, res.code)
                assertEquals("ok-release", res.body?.string())
            }
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun noOpConfigStaysDisabledAndMethodsAreSafe() {
        assertFalse(AppTrace.config.enabled)
        assertEquals(7102, AppTrace.NOTIFICATION_PERMISSION_REQUEST_CODE)

        AppTrace.logEvent(title = "tap", subtitle = "home")
        AppTrace.logCrash(throwable = IllegalStateException("boom"))
        AppTrace.logAnr(title = "ANR", blockedMs = 5000L)
        AppTrace.trackRecomposition(name = "HomeScreen")
        AppTrace.watchLeak(target = Any(), reason = "noop")
        AppTrace.recordScreen(name = "HomeScreen", event = "RESUMED")
        AppTrace.addMockRule(MockRule(id = "r1", method = "GET", pathPattern = "/x", statusCode = 200))
        AppTrace.toggleMockRule("r1")
        AppTrace.removeMockRule("r1")
        AppTrace.registerDbTable(
            DbTable(
                name = "users",
                type = DbStoreType.ROOM,
                columns = listOf("id"),
                rows = emptyList(),
                updatedAtMillis = 0L,
            ),
        )
        AppTrace.refreshDbTables()
        AppTrace.clearDbTable("users")
        AppTrace.pruneExpiredLogs()
        AppTrace.clearAll()
        AppTrace.shutdown(clearData = true)
        AppTrace.refreshNotification()

        assertFalse(AppTraceConfig(enabled = false).enabled)
    }

    @Test
    fun verifyNoOpAppTracePublicReflectionApiSurface() {
        val appTraceClass = AppTrace::class.java
        val publicMethods = appTraceClass.declaredMethods
            .filter { Modifier.isPublic(it.modifiers) }
            .map { method ->
                val params = method.parameterTypes.joinToString(",") { it.simpleName }
                val isStatic = Modifier.isStatic(method.modifiers)
                "method ${if (isStatic) "static " else ""}${method.name}($params): ${method.returnType.simpleName}"
            }
            .toSet()

        val requiredSignatures = listOf(
            "method init(Context,AppTraceConfig,boolean,boolean,boolean): void",
            "method init(Context,AppTraceConfig,boolean,boolean): void",
            "method init(Context,AppTraceConfig,boolean): void",
            "method init(Context,AppTraceConfig): void",
            "method init(Context): void",
            "method okhttpInterceptor(): Interceptor",
            "method logEvent(String,String,String,String): void",
            "method logEvent(String,String,String): void",
            "method logEvent(String,String): void",
            "method logEvent(String): void",
            "method logCrash(Throwable,String,String): void",
            "method logCrash(Throwable,String): void",
            "method logCrash(Throwable): void",
            "method logAnr(String,Long,String,String): void",
            "method logAnr(String,Long,String): void",
            "method logAnr(String,Long): void",
            "method logAnr(String): void",
            "method trackRecomposition(String,String): void",
            "method trackRecomposition(String): void",
            "method watchLeak(Object,String): void",
            "method watchLeak(Object): void",
            "method recordScreen(String,String,Long): void",
            "method recordScreen(String,String): void",
            "method recordScreen(String): void",
            "method getBestPractices(): BestPracticesAnalyzer",
            "method addMockRule(MockRule): void",
            "method toggleMockRule(String): void",
            "method removeMockRule(String): void",
            "method registerDbTable(DbTable): void",
            "method refreshDbTables(): void",
            "method clearDbTable(String): void",
            "method pruneExpiredLogs(): void",
            "method clearAll(): void",
            "method shutdown(boolean): void",
            "method shutdown(): void",
            "method hasNotificationPermission(Context): boolean",
            "method requestNotificationPermission(Activity,int): void",
            "method requestNotificationPermission(Activity): void",
            "method refreshNotification(): void",
            "method openAsBubble(Context,boolean): void",
            "method openAsBubble(Context): void",
            "method openInspector(Context): void",
            "method getContainer(): AppTraceContainer",
            "method getConfig(): AppTraceConfig",
        )

        requiredSignatures.forEach { signature ->
            assertTrue("Missing expected public method signature in no-op: $signature", publicMethods.contains(signature))
        }
    }
}
