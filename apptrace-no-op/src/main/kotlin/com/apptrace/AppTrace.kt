package com.apptrace

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import okhttp3.Interceptor

/**
 * Lightweight container placeholder for release builds.
 */
class AppTraceContainer

/**
 * No-op implementation of [AppTrace] for release builds.
 * Pair `debugImplementation(project(":apptrace"))` with
 * `releaseImplementation(project(":apptrace-no-op"))` so zero inspector UI,
 * permissions, crash/ANR hooks, or tracking ship in release APKs.
 */
object AppTrace {
    @JvmStatic
    var container: AppTraceContainer = AppTraceContainer()
        private set

    @JvmStatic
    var config: AppTraceConfig = AppTraceConfig(enabled = false)
        private set

    const val NOTIFICATION_PERMISSION_REQUEST_CODE = 7102

    @JvmStatic
    @JvmOverloads
    fun init(
        context: Context,
        config: AppTraceConfig = AppTraceConfig(enabled = false),
        enableCrashHandler: Boolean = false,
        enableAnrWatchdog: Boolean = false,
        enableNotifications: Boolean = false,
    ) {
        this.config = config.copy(enabled = false)
    }

    /** Pass-through OkHttp [Interceptor] that forwards requests untouched. */
    @JvmStatic
    fun okhttpInterceptor(): Interceptor = Interceptor { chain ->
        chain.proceed(chain.request())
    }

    @JvmStatic
    @JvmOverloads
    fun logEvent(
        title: String,
        subtitle: String = "",
        meta: String = "Analytics",
        details: String? = null,
    ) = Unit

    @JvmStatic
    @JvmOverloads
    fun logCrash(
        throwable: Throwable,
        subtitle: String = "",
        meta: String = "Uncaught Exception",
    ) = Unit

    @JvmStatic
    @JvmOverloads
    fun logAnr(
        title: String,
        blockedMs: Long? = null,
        subtitle: String = "",
        stackTrace: String? = null,
    ) = Unit

    @JvmStatic
    @JvmOverloads
    fun trackRecomposition(name: String, tag: String = "") = Unit

    @JvmStatic
    @JvmOverloads
    fun watchLeak(target: Any, reason: String = "Object destroyed") = Unit

    @JvmStatic
    @JvmOverloads
    fun recordScreen(name: String, event: String = "RESUMED", durationMs: Long? = null) = Unit

    @JvmStatic
    fun addMockRule(rule: MockRule) = Unit
    @JvmStatic
    fun toggleMockRule(id: String) = Unit
    @JvmStatic
    fun removeMockRule(id: String) = Unit

    @JvmStatic
    fun registerDbTable(table: DbTable) = Unit
    @JvmStatic
    fun refreshDbTables() = Unit
    @JvmStatic
    fun clearDbTable(name: String) = Unit

    @JvmStatic
    fun pruneExpiredLogs() = Unit

    @JvmStatic
    fun clearAll() = Unit
    @JvmStatic
    @JvmOverloads
    fun shutdown(clearData: Boolean = false) = Unit

    @JvmStatic
    fun hasNotificationPermission(context: Context): Boolean = false

    @JvmStatic
    @JvmOverloads
    fun requestNotificationPermission(
        activity: Activity,
        requestCode: Int = NOTIFICATION_PERMISSION_REQUEST_CODE,
    ) = Unit

    @JvmStatic
    fun refreshNotification() = Unit

    @JvmStatic
    @JvmOverloads
    fun openAsBubble(context: Context, autoExpand: Boolean = true) = Unit

    @JvmStatic
    fun openInspector(context: Context) = Unit

    @Composable
    fun Overlay(
        context: Context,
        title: String = "AppTrace",
        content: @Composable () -> Unit,
    ) {
        content()
    }
}
