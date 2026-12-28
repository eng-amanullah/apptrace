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
            assertTrue("Missing expected public method signature: $signature", publicMethods.contains(signature))
        }
    }
}
