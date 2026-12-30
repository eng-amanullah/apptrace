package com.apptrace.core.ui.island.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.apptrace.core.ui.island.model.IslandDeliveryTier
import com.apptrace.core.ui.island.state.IslandStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Optional [AccessibilityService] hosting the Dynamic Island capsule using
 * [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] so it renders and receives
 * taps directly above the StatusBar around the physical camera punch-hole.
 * Does not inspect or retrieve window content.
 */
class AppTraceIslandAccessibilityService : AccessibilityService() {

    private var overlayHelper: IslandOverlayWindowHelper? = null
    private var serviceScope: CoroutineScope? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
        val helper = IslandOverlayWindowHelper(
            context = this,
            overlayType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            positionOverCutout = true,
            tag = TAG,
        ).also { it.onCreate() }
        overlayHelper = helper

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        serviceScope = scope
        scope.launch {
            IslandStateHolder.state
                .map { state -> state.isVisible && state.deliveryTier == IslandDeliveryTier.ACCESSIBILITY_OVERLAY }
                .distinctUntilChanged()
                .collect { shouldAttach ->
                    if (shouldAttach) {
                        helper.attach()
                    } else {
                        helper.detach()
                    }
                }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        overlayHelper?.detach()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    private fun teardown() {
        isConnected = false
        serviceScope?.cancel()
        serviceScope = null
        overlayHelper?.destroy()
        overlayHelper = null
    }

    companion object {
        private const val TAG = "IslandAccessibilitySvc"

        @Volatile
        internal var isConnected: Boolean = false
            private set

        /** Returns true when this accessibility overlay service is active and bound. */
        fun isEnabled(context: Context): Boolean {
            if (isConnected) return true
            return runCatching {
                val expected = ComponentName(context, AppTraceIslandAccessibilityService::class.java)
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                ).orEmpty()
                enabledServices.split(':')
                    .mapNotNull(ComponentName::unflattenFromString)
                    .any { it == expected }
            }.getOrDefault(false)
        }

        /** Creates an intent opening Android Accessibility Settings so the user can opt in. */
        fun createSettingsIntent(): Intent {
            return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
