package com.apptrace.core.ui.permissions.overlay

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus

/**
 * Universal Display Over Other Apps permission navigation engine.
 * Coordinates pre-checks, debouncing, direct app-specific intents, verified OEM routes,
 * and cascade fallback launching.
 */
object OverlayPermissionNavigator {

    internal const val ACTION_MANAGE_APP_OVERLAY_PERMISSION: String =
        "android.settings.MANAGE_APP_OVERLAY_PERMISSION"
    private const val LAUNCH_DEBOUNCE_MS: Long = 1000L
    private var lastLaunchTimeMs: Long = 0L

    /** Checks whether overlay permission is granted for the host application. */
    fun isPermissionGranted(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    /**
     * Navigates to the host application's overlay permission screen.
     * Returns structured [OverlayPermissionResult] describing the exact outcome.
     */
    fun navigateToOverlaySettings(context: Context): OverlayPermissionResult {
        if (isPermissionGranted(context)) {
            return OverlayPermissionResult.ALREADY_GRANTED
        }

        val currentTimeMs = System.currentTimeMillis()
        if (currentTimeMs - lastLaunchTimeMs < LAUNCH_DEBOUNCE_MS) {
            return OverlayPermissionResult.NAVIGATION_FAILED
        }
        lastLaunchTimeMs = currentTimeMs

        // Display pre-navigation guidance toast for Android 11+ / HyperOS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val instructions = OverlayManualInstructionProvider.getInstructions(context)
            AppTraceMessageBus.show(text = instructions, isLong = true)
        }

        // 1. Try direct single-app overlay screen where permitted by the OS/ROM.
        //    (On stock Android 11+ / HyperOS 3 this requires INTERNAL_SYSTEM_WINDOW and throws
        //    SecurityException, which is caught cleanly so we fall through immediately.)
        val directAppOverlayIntent = createManageAppOverlayIntent(context)
        if (tryLaunchIntent(context, directAppOverlayIntent)) {
            return OverlayPermissionResult.OPENED_STANDARD_APP_PERMISSION
        }

        // 2. Try verified active OEM specific-app route (e.g. Xiaomi PermissionsEditorActivity).
        val activeOemRoute = OemNavigationRegistry.resolveActiveRoute()
        if (activeOemRoute != null) {
            val oemIntent = createIntentFromRoute(context, activeOemRoute)
            if (tryLaunchIntent(context, oemIntent)) {
                return OverlayPermissionResult.OPENED_OEM_APP_PERMISSION
            }
        }

        // 3. Try standard Android package-specific overlay intent
        val standardPackageIntent = createStandardPackageOverlayIntent(context)
        if (tryLaunchIntent(context, standardPackageIntent)) {
            return OverlayPermissionResult.OPENED_STANDARD_APP_PERMISSION
        }

        // 4. Fallback to host app's App Info settings page directly
        val appInfoIntent = createAppInfoIntent(context)
        if (tryLaunchIntent(context, appInfoIntent)) {
            return OverlayPermissionResult.OPENED_APP_INFO
        }

        // 5. Fallback to general overlay permission list screen
        val generalOverlayIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        if (tryLaunchIntent(context, generalOverlayIntent)) {
            return OverlayPermissionResult.OPENED_GENERAL_PERMISSION_LIST
        }

        // 6. Fallback to general system settings
        val systemSettingsIntent = Intent(Settings.ACTION_SETTINGS)
        if (tryLaunchIntent(context, systemSettingsIntent)) {
            return OverlayPermissionResult.OPENED_GENERAL_PERMISSION_LIST
        }

        AppTraceMessageBus.show(
            text = context.getString(R.string.apptrace_perm_overlay_unavailable),
            isLong = false,
        )
        return OverlayPermissionResult.NAVIGATION_FAILED
    }

    internal fun createManageAppOverlayIntent(context: Context): Intent {
        return Intent(
            ACTION_MANAGE_APP_OVERLAY_PERMISSION,
            Uri.fromParts("package", context.packageName, null),
        )
    }

    internal fun createIntentFromRoute(context: Context, route: OverlayRouteConfig): Intent {
        return Intent(route.intentAction).apply {
            if (!route.intentPackage.isNullOrBlank() && !route.intentComponent.isNullOrBlank()) {
                setClassName(route.intentPackage, route.intentComponent)
            } else if (!route.intentPackage.isNullOrBlank()) {
                setPackage(route.intentPackage)
            }
            if (route.intentAction == Settings.ACTION_MANAGE_OVERLAY_PERMISSION) {
                data = Uri.fromParts("package", context.packageName, null)
            }
            if (!route.packageExtraKey.isNullOrBlank()) {
                putExtra(route.packageExtraKey, context.packageName)
            }
        }
    }

    internal fun createStandardPackageOverlayIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            putExtra("package", context.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }
    }

    internal fun createAppInfoIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }

    private fun tryLaunchIntent(context: Context, intent: Intent): Boolean {
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
