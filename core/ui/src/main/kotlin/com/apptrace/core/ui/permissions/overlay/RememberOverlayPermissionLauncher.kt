package com.apptrace.core.ui.permissions.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apptrace.core.ui.permissions.AppTracePermissionUtils

/**
 * Controller class returned by [rememberOverlayPermissionLauncher] that allows triggering overlay permission navigation
 * and observes real-time permission status upon returning to the host application.
 */
class OverlayPermissionLauncherState internal constructor(
    private val isGrantedState: State<Boolean>,
    private val onPermissionResult: (granted: Boolean) -> Unit,
    private val launchAction: () -> OverlayPermissionResult,
) {
    /** True when overlay permission is currently granted. */
    val isGranted: Boolean get() = isGrantedState.value

    /** Launches overlay permission navigation settings for the host application. */
    fun launch(): OverlayPermissionResult {
        val result = launchAction()
        if (result == OverlayPermissionResult.ALREADY_GRANTED) {
            onPermissionResult(true)
        }
        return result
    }
}

/**
 * Lifecycle-aware Jetpack Compose composable helper that auto-detects when the user returns
 * from system settings, re-checks [AppTracePermissionUtils.canDrawOverlays], updates state,
 * and triggers [onPermissionResult] automatically.
 */
@Composable
fun rememberOverlayPermissionLauncher(
    onPermissionResult: (granted: Boolean) -> Unit = {},
): OverlayPermissionLauncherState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isGranted = remember { mutableStateOf(value = AppTracePermissionUtils.canDrawOverlays(context = context)) }

    DisposableEffect(key1 = lifecycleOwner, key2 = context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val current = AppTracePermissionUtils.canDrawOverlays(context = context)
                if (isGranted.value != current) {
                    isGranted.value = current
                    onPermissionResult(current)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer = observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer = observer) }
    }

    return remember(key1 = context) {
        OverlayPermissionLauncherState(
            isGrantedState = isGranted,
            onPermissionResult = onPermissionResult,
            launchAction = { AppTracePermissionUtils.openOverlaySettingsWithResult(context = context) },
        )
    }
}
