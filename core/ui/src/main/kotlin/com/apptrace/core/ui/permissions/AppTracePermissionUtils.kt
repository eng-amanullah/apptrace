package com.apptrace.core.ui.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus

/**
 * Helper utilities for checking and opening Android system Settings screens
 * for AppTrace notification and display-over-other-apps permissions.
 */
object AppTracePermissionUtils {
    const val BIOMETRIC_AUTHENTICATORS: Int =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    private const val LAUNCH_DEBOUNCE_MS: Long = 1000L
    private var lastOverlayLaunchTimeMs: Long = 0L

    /** True when notifications are permitted (API 33+ runtime permission + OS toggle). */
    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** True when the app is allowed to draw over other apps. */
    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    /** Opens the system notification settings for this app (or App Details fallback). */
    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            appDetailsIntent(context)
        }
        launchSafely(context, intent)
    }

    /**
     * Opens Android's "Display over other apps" settings screen safely with fallback intents,
     * debouncing, API-level awareness, and dynamic guidance instructions for Android 11+.
     *
     * @return true if a settings activity was successfully launched, false if permission was already granted or launch failed.
     */
    fun openOverlaySettings(context: Context): Boolean {
        if (canDrawOverlays(context)) {
            return false
        }

        val currentTimeMs = System.currentTimeMillis()
        if (currentTimeMs - lastOverlayLaunchTimeMs < LAUNCH_DEBOUNCE_MS) {
            return false
        }
        lastOverlayLaunchTimeMs = currentTimeMs

        val appName = context.applicationInfo.loadLabel(context.packageManager).toString()

        // Android 11+ (API 30+) ignores package Uri in ACTION_MANAGE_OVERLAY_PERMISSION
        // and navigates to the general list screen. Show dynamic guidance toast before opening.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val guidanceText = context.getString(
                R.string.apptrace_perm_overlay_guidance_android11,
                appName,
            )
            AppTraceMessageBus.show(text = guidanceText, isLong = true)
        }

        val primaryIntent = createPrimaryOverlayIntent(context)
        val launched = launchWithFallbacks(context, primaryIntent)
        if (!launched) {
            AppTraceMessageBus.show(
                text = context.getString(R.string.apptrace_perm_overlay_unavailable),
                isLong = false,
            )
        }
        return launched
    }

    internal fun createPrimaryOverlayIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT in Build.VERSION_CODES.M..Build.VERSION_CODES.Q) {
            // Android 6–10 (API 23–29): Direct app-specific package URI navigation supported
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.fromParts("package", context.packageName, null),
            )
        } else {
            // Android 11+ (API 30+): Open general overlay permission list screen
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        }
    }

    internal fun createFallbackOverlayIntents(context: Context): List<Intent> {
        return listOf(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
            appDetailsIntent(context),
            Intent(Settings.ACTION_SETTINGS),
        )
    }

    private fun launchWithFallbacks(context: Context, primaryIntent: Intent): Boolean {
        val intentsToTry = buildList {
            add(primaryIntent)
            addAll(createFallbackOverlayIntents(context))
        }

        for (intent in intentsToTry) {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val result = runCatching { context.startActivity(intent) }
            if (result.isSuccess) {
                return true
            }
        }
        return false
    }

    fun biometricAvailability(context: Context): Int {
        return BiometricManager.from(context).canAuthenticate(BIOMETRIC_AUTHENTICATORS)
    }

    fun canAuthenticateBiometric(context: Context): Boolean {
        return biometricAvailability(context) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Prompts biometric / device credential authentication using the hosting [FragmentActivity]
     * unwrapped through any [ContextWrapper] (e.g. localization wrappers).
     */
    fun authenticateBiometric(
        context: Context,
        title: String,
        subtitle: String,
        fallbackError: String,
        onSuccess: () -> Unit,
        onCancel: () -> Unit = {},
        onError: (message: String) -> Unit = {},
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            onError(fallbackError)
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        onCancel()
                        return
                    }
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError(fallbackError)
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BIOMETRIC_AUTHENTICATORS)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(promptInfo)
    }

    private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }

    private fun appDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }

    private fun launchSafely(context: Context, intent: Intent) {
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
