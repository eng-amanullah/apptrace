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
    val bestPractices: com.apptrace.domain.bestpractices.BestPracticesAnalyzer by lazy {
        object : com.apptrace.domain.bestpractices.BestPracticesAnalyzer {
            override fun getCatalog() = emptyList<com.apptrace.domain.bestpractices.RuleDefinition>()
            override fun getProfiles() = emptyList<com.apptrace.domain.bestpractices.AnalysisProfile>()
            override fun validateProfile(profile: com.apptrace.domain.bestpractices.AnalysisProfile) = true
            override fun saveProfile(profile: com.apptrace.domain.bestpractices.AnalysisProfile) = Unit
            override fun deleteProfile(profileId: String) = Unit
            override fun importCustomRulePack(jsonOrYamlContent: String) = com.apptrace.domain.bestpractices.CustomRulePack("noop", "NoOp", "1.0", "System", "NoOp")
            override fun getCustomRulePacks() = emptyList<com.apptrace.domain.bestpractices.CustomRulePack>()
            override fun toggleCustomRulePack(packId: String, enabled: Boolean) = Unit
            override fun removeCustomRulePack(packId: String) = Unit
            override fun runAnalysis(
                profile: com.apptrace.domain.bestpractices.AnalysisProfile,
                sourceFiles: Map<String, String>,
                gitHistory: List<Map<String, String>>?,
                onProgress: ((progress: Float, stage: String) -> Unit)?,
            ): com.apptrace.domain.bestpractices.BestPracticesAnalysisResult = com.apptrace.domain.bestpractices.BestPracticesAnalysisResult(
                analyzedAtMillis = 0L,
                durationMs = 0L,
                profileName = "NoOp",
                scannedFileCount = 0,
                totalFindingsCount = 0,
                findings = emptyList(),
                recommendations = emptyList(),
                stabilityReport = com.apptrace.domain.bestpractices.StabilityAssessmentReport(100, "STABLE"),
                variabilityReport = com.apptrace.domain.bestpractices.VariabilityAssessmentReport("LOW"),
                maintainabilityReport = com.apptrace.domain.bestpractices.MaintainabilityAssessmentReport(100, 0, 0f, 0f),
            )
        }
    }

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
