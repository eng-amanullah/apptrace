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
            "method static init(Context,AppTraceConfig,boolean,boolean,boolean): void",
            "method static init(Context,AppTraceConfig,boolean,boolean): void",
            "method static init(Context,AppTraceConfig,boolean): void",
            "method static init(Context,AppTraceConfig): void",
            "method static init(Context): void",
            "method static okhttpInterceptor(): Interceptor",
            "method static logEvent(String,String,String,String): void",
            "method static logEvent(String,String,String): void",
            "method static logEvent(String,String): void",
            "method static logEvent(String): void",
            "method static logCrash(Throwable,String,String): void",
            "method static logCrash(Throwable,String): void",
            "method static logCrash(Throwable): void",
            "method static logAnr(String,Long,String,String): void",
            "method static logAnr(String,Long,String): void",
            "method static logAnr(String,Long): void",
            "method static logAnr(String): void",
            "method static trackRecomposition(String,String): void",
            "method static trackRecomposition(String): void",
            "method static watchLeak(Object,String): void",
            "method static watchLeak(Object): void",
            "method static recordScreen(String,String,Long): void",
            "method static recordScreen(String,String): void",
            "method static recordScreen(String): void",
            "method static getBestPractices(): BestPracticesAnalyzer",
            "method static addMockRule(MockRule): void",
            "method static toggleMockRule(String): void",
            "method static removeMockRule(String): void",
            "method static registerDbTable(DbTable): void",
            "method static refreshDbTables(): void",
            "method static clearDbTable(String): void",
            "method static pruneExpiredLogs(): void",
            "method static clearAll(): void",
            "method static shutdown(boolean): void",
            "method static shutdown(): void",
            "method static hasNotificationPermission(Context): boolean",
            "method static requestNotificationPermission(Activity,int): void",
            "method static requestNotificationPermission(Activity): void",
            "method static refreshNotification(): void",
            "method static openAsBubble(Context,boolean): void",
            "method static openAsBubble(Context): void",
            "method static openInspector(Context): void",
            "method static getContainer(): AppTraceContainer",
            "method static getConfig(): AppTraceConfig",
        )

        requiredSignatures.forEach { signature ->
            assertTrue("Missing expected public method signature in no-op: $signature", publicMethods.contains(signature))
        }
    }
}
