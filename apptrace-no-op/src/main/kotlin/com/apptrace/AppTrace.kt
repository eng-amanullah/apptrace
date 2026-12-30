package com.apptrace

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.listener.AppTraceCrashListener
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
    var container: AppTraceContainer = AppTraceContainer()
        private set

    var config: AppTraceConfig = AppTraceConfig(enabled = false)
        private set

    @Volatile
    private var crashListener: AppTraceCrashListener? = null

    const val NOTIFICATION_PERMISSION_REQUEST_CODE = 7102

    @JvmOverloads
    fun init(
        context: Context,
        config: AppTraceConfig = AppTraceConfig(enabled = false),
        enableCrashHandler: Boolean = false,
        enableAnrWatchdog: Boolean = false,
        enableNotifications: Boolean = false,
        onCrashListener: AppTraceCrashListener? = null,
    ) {
        this.config = config.copy(enabled = false)
        this.crashListener = onCrashListener
    }

    fun setOnCrashListener(listener: AppTraceCrashListener?) {
        this.crashListener = listener
    }

    /** Pass-through OkHttp [Interceptor] that forwards requests untouched. */
    fun okhttpInterceptor(): Interceptor = Interceptor { chain ->
        chain.proceed(chain.request())
    }

    @JvmOverloads
    fun logEvent(
        title: String,
        subtitle: String = "",
        meta: String = "Analytics",
        details: String? = null,
    ) = Unit

    @JvmOverloads
    fun logCrash(
        throwable: Throwable,
        subtitle: String = "",
        meta: String = "Uncaught Exception",
    ) = Unit

    @JvmOverloads
    fun logAnr(
        title: String,
        blockedMs: Long? = null,
        subtitle: String = "",
        stackTrace: String? = null,
    ) = Unit

    @JvmOverloads
    fun trackRecomposition(name: String, tag: String = "") = Unit

    @JvmOverloads
    fun watchLeak(target: Any, reason: String = "Object destroyed") = Unit

    @JvmOverloads
    fun recordScreen(name: String, event: String = "RESUMED", durationMs: Long? = null) = Unit

    fun addMockRule(rule: MockRule) = Unit
    fun toggleMockRule(id: String) = Unit
    fun removeMockRule(id: String) = Unit

    fun registerDbTable(table: DbTable) = Unit
    fun refreshDbTables() = Unit
    fun clearDbTable(name: String) = Unit

    fun pruneExpiredLogs() = Unit

    fun clearAll() = Unit
    @JvmOverloads
    fun shutdown(clearData: Boolean = false) {
        this.crashListener = null
    }

    fun hasNotificationPermission(context: Context): Boolean = false

    @JvmOverloads
    fun requestNotificationPermission(
        activity: Activity,
        requestCode: Int = NOTIFICATION_PERMISSION_REQUEST_CODE,
    ) = Unit

    fun refreshNotification() = Unit

    @JvmOverloads
    fun openAsBubble(context: Context, autoExpand: Boolean = true) = Unit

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
