package com.apptrace

import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

class AppTraceApiParityTest {

    @Test
    fun verifyDebugAppTracePublicReflectionApiSurface() {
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
            "method setOnCrashListener(AppTraceCrashListener): void",
            "method openInspector(Context): void",
            "method getContainer(): AppTraceContainer",
            "method getConfig(): AppTraceConfig",
        )

        requiredSignatures.forEach { signature ->
            assertTrue("Missing expected public method signature: $signature", publicMethods.contains(signature))
        }
    }
}
