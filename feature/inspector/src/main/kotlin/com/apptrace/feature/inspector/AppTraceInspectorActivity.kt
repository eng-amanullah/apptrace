package com.apptrace.feature.inspector

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.composable.BiometricLockGateContent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.security.InspectorBiometricSession
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.ui.InspectorHubScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Host activity launched from the persistent notification or `AppTrace.openInspector(context)`.
 */
open class AppTraceInspectorActivity : FragmentActivity() {
    private var isFromBubble by mutableStateOf(value = false)
    private var resumeEpoch by mutableIntStateOf(value = 0)
    private var isAuthenticating = false
    private var hasCompletedInitialCreate = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isFromBubble = this is AppTraceBubbleActivity ||
            intent?.getBooleanExtra(AppTraceConstants.EXTRA_FROM_BUBBLE, false) == true
        // Skip enableEdgeToEdge inside embedded OS Bubble windows to avoid blank rendering.
        if (!isFromBubble) {
            enableEdgeToEdge()
        }
        renderInspector()
    }

    override fun onStart() {
        super.onStart()
        if (hasCompletedInitialCreate) {
            resumeEpoch++
        } else {
            hasCompletedInitialCreate = true
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Update state in place instead of calling setContent() again inside an embedded Bubble.
        isFromBubble = this is AppTraceBubbleActivity ||
            intent.getBooleanExtra(AppTraceConstants.EXTRA_FROM_BUBBLE, false)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && data != null) {
            when (requestCode) {
                REQUEST_CODE_OPEN_TREE -> {
                    val uri = data.data ?: return
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    runCatching {
                        contentResolver.takePersistableUriPermission(uri, flags)
                    }
                    val uriString = uri.toString()
                    InspectorActivityHolder.onBackupTreeSelected?.invoke(uriString)
                }
                REQUEST_CODE_CREATE_DOC -> {
                    val uri = data.data ?: return
                    InspectorActivityHolder.onBackupDocumentCreated?.invoke(uri.toString())
                }
                REQUEST_CODE_OPEN_DOC -> {
                    val uri = data.data ?: return
                    InspectorActivityHolder.onBackupDocumentOpened?.invoke(uri.toString())
                }
            }
        }
    }

    private fun renderInspector() {
        setContent {
            var store by remember {
                mutableStateOf(value = InspectorActivityHolder.storeProvider?.invoke())
            }
            var initFailed by remember { mutableStateOf(value = false) }
            var retryTrigger by remember { mutableIntStateOf(value = 0) }
            val activeStore = store

            if (activeStore != null) {
                val state by activeStore.state.collectAsState()
                AppTraceTheme(
                    themeMode = state.settings.themeMode,
                    lightPalette = InspectorActivityHolder.interfaces.lightPaletteFor(
                        id = state.settings.interfaceId,
                    ),
                    darkPalette = InspectorActivityHolder.interfaces.darkPaletteFor(
                        id = state.settings.interfaceId,
                    ),
                ) {
                    val palette = LocalAppTracePalette.current
                    val requiresAuth = state.settings.biometricLockEnabled
                    val biometricAvailable = remember {
                        AppTracePermissionUtils.canAuthenticateBiometric(
                            context = this@AppTraceInspectorActivity,
                        )
                    }
                    // Keep unlocked state independent of biometricLockEnabled toggles so enabling
                    // biometric inside Settings never flashes a lock screen behind the prompt.
                    var isUnlocked by remember {
                        mutableStateOf(
                            value = !requiresAuth || InspectorBiometricSession.isUnlocked(
                                gracePeriodSeconds = state.settings.biometricGracePeriodSeconds,
                            ),
                        )
                    }

                    // Re-evaluate lock when returning to an existing activity/bubble after grace expires.
                    LaunchedEffect(key1 = resumeEpoch) {
                        if (resumeEpoch > 0 && requiresAuth) {
                            val stillUnlocked = InspectorBiometricSession.isUnlocked(
                                gracePeriodSeconds = state.settings.biometricGracePeriodSeconds,
                            )
                            if (!stillUnlocked) {
                                isUnlocked = false
                            }
                        }
                    }

                    LaunchedEffect(key1 = requiresAuth) {
                        if (!requiresAuth) {
                            InspectorBiometricSession.clear()
                            isUnlocked = true
                        } else if (isUnlocked) {
                            // User verified biometric to enable lock while already inside AppTrace;
                            // mark the current session unlocked so they aren't re-prompted immediately.
                            InspectorBiometricSession.markUnlocked()
                        }
                    }
                    LaunchedEffect(key1 = requiresAuth, key2 = biometricAvailable) {
                        if (requiresAuth && !biometricAvailable) {
                            activeStore.dispatch(
                                intent = InspectorIntent.UpdateSettings(
                                    transform = { cur -> cur.copy(biometricLockEnabled = false) },
                                ),
                            )
                            InspectorBiometricSession.clear()
                            isUnlocked = true
                        }
                    }

                    if (!requiresAuth || isUnlocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color = palette.background),
                        ) {
                            InspectorHubScreen(
                                store = activeStore,
                                showSettingsTab = true,
                                isolateNavigation = true,
                            )
                        }
                    } else {
                        var showRetryScreen by remember { mutableStateOf(value = false) }
                        var authError by remember { mutableStateOf<String?>(value = null) }
                        var promptTrigger by remember { mutableIntStateOf(value = 0) }
                        var preferCredential by remember { mutableStateOf(value = false) }

                        LaunchedEffect(key1 = requiresAuth, key2 = isUnlocked, key3 = resumeEpoch) {
                            if (!isAuthenticating && biometricAvailable && !showRetryScreen) {
                                preferCredential = false
                                promptTrigger++
                            }
                        }

                        LaunchedEffect(key1 = promptTrigger) {
                            if (promptTrigger > 0 && !isAuthenticating && biometricAvailable) {
                                isAuthenticating = true
                                showRetryScreen = false
                                authError = null
                                authenticate(
                                    preferCredential = preferCredential,
                                    onSuccess = {
                                        isAuthenticating = false
                                        showRetryScreen = false
                                        authError = null
                                        InspectorBiometricSession.markUnlocked()
                                        isUnlocked = true
                                    },
                                    onDismiss = {
                                        isAuthenticating = false
                                        showRetryScreen = true
                                    },
                                    onError = { message ->
                                        isAuthenticating = false
                                        authError = message
                                        showRetryScreen = true
                                    },
                                )
                            }
                        }

                        if (showRetryScreen) {
                            val hostAppName = remember {
                                runCatching {
                                    applicationInfo.loadLabel(packageManager).toString()
                                }.getOrDefault(defaultValue = "")
                            }
                            val activePlugin = remember(key1 = state.settings.interfaceId) {
                                InspectorActivityHolder.interfaces.resolve(id = state.settings.interfaceId)
                            }
                            if (activePlugin?.hasCustomBiometricLock() == true) {
                                activePlugin.RenderBiometricLock(
                                    palette = palette,
                                    hostAppName = hostAppName,
                                    hiddenCount = state.logs.size + state.events.size,
                                    gracePeriodLabel = formatGracePeriod(
                                        seconds = state.settings.biometricGracePeriodSeconds,
                                    ),
                                    errorMessage = authError,
                                    onRetryBiometric = {
                                        if (!biometricAvailable) {
                                            authError = getString(R.string.apptrace_lock_not_available)
                                        } else {
                                            preferCredential = false
                                            promptTrigger++
                                        }
                                    },
                                    onUseDeviceCredential = {
                                        preferCredential = true
                                        promptTrigger++
                                    },
                                    onReturnToHost = { finish() },
                                )
                            } else {
                                BiometricLockGateContent(
                                    hostAppName = hostAppName,
                                    hiddenCount = state.logs.size + state.events.size,
                                    gracePeriodLabel = formatGracePeriod(
                                        seconds = state.settings.biometricGracePeriodSeconds,
                                    ),
                                    errorMessage = authError,
                                    palette = palette,
                                    onRetryBiometric = {
                                        if (!biometricAvailable) {
                                            authError = getString(R.string.apptrace_lock_not_available)
                                        } else {
                                            preferCredential = false
                                            promptTrigger++
                                        }
                                    },
                                    onUseDeviceCredential = {
                                        preferCredential = true
                                        promptTrigger++
                                    },
                                    onReturnToHost = { finish() },
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(color = palette.background),
                            ) {
                                SyncSystemBarIcons(
                                    statusBarBackground = palette.background,
                                    navigationBarBackground = palette.background,
                                )
                            }
                        }
                    }
                }
            } else {
                LaunchedEffect(key1 = retryTrigger) {
                    initFailed = false
                    var resolved = InspectorActivityHolder.storeProvider?.invoke()
                    if (resolved == null) {
                        withContext(Dispatchers.IO) {
                            tryAutoInitAppTrace()
                        }
                    }
                    repeat(times = 100) {
                        resolved = InspectorActivityHolder.storeProvider?.invoke()
                        if (resolved != null) {
                            store = resolved
                            return@LaunchedEffect
                        }
                        delay(timeMillis = 50L)
                    }
                    Log.e(
                        "AppTrace",
                        "InspectorActivityHolder.storeProvider is null after auto-init. Call AppTrace.init(context) in Application.onCreate().",
                    )
                    initFailed = true
                }

                AppTraceTheme(themeMode = AppTraceThemeMode.SYSTEM) {
                    val palette = LocalAppTracePalette.current
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.background)
                            .padding(all = 24.dp),
                    ) {
                        SyncSystemBarIcons(
                            statusBarBackground = palette.background,
                            navigationBarBackground = palette.background,
                        )
                        if (initFailed) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_not_initialized),
                                    color = palette.onSurface,
                                )
                                CommonButton(
                                    text = stringResource(id = android.R.string.ok),
                                    palette = palette,
                                    onClick = { retryTrigger++ },
                                )
                            }
                        } else {
                            CircularProgressIndicator(color = palette.primary)
                        }
                    }
                }
            }
        }
    }

    private fun tryAutoInitAppTrace() {
        if (InspectorActivityHolder.storeProvider?.invoke() != null) return
        runCatching {
            val clazz = Class.forName("com.apptrace.AppTrace")
            val instance = clazz.getField("INSTANCE").get(null)
            val configClass = Class.forName("com.apptrace.core.config.AppTraceConfig")
            val defaultConfig = configClass.getDeclaredConstructor().newInstance()
            clazz.getMethod(
                "init",
                Context::class.java,
                configClass,
                Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
            ).invoke(instance, applicationContext, defaultConfig, true, true, true)
        }.onFailure { err ->
            Log.w("AppTrace", "Auto-init from Bubble/Inspector failed", err)
        }
    }

    private fun formatGracePeriod(seconds: Int): String = when {
        seconds <= 0 -> "0s"
        seconds % 60 == 0 -> "${seconds / 60}m"
        else -> "${seconds}s"
    }

    private fun authenticate(
        preferCredential: Boolean = false,
        onSuccess: () -> Unit,
        onDismiss: () -> Unit,
        onError: (message: String) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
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
                        onDismiss()
                        return
                    }
                    onError(errString.toString())
                }
            },
        )
        val allowedAuthenticators = if (preferCredential && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.apptrace_lock_title))
            .setSubtitle(getString(R.string.apptrace_lock_subtitle))
            .setAllowedAuthenticators(allowedAuthenticators)
            .setConfirmationRequired(false)
            .build()
        biometricPrompt.authenticate(promptInfo)
    }
}

const val REQUEST_CODE_OPEN_TREE = 4001
const val REQUEST_CODE_CREATE_DOC = 4002
const val REQUEST_CODE_OPEN_DOC = 4003
