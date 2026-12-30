package com.apptrace.core.ui.island.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.apptrace.core.ui.island.AppTraceIslandManager
import com.apptrace.core.ui.island.composable.DynamicIslandOverlayComposable
import com.apptrace.core.ui.island.util.AppTraceCutoutDetector
import com.apptrace.core.ui.island.util.IslandDisplayFormatter
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Shared WindowManager Compose overlay controller reused by both [ComposeIslandService]
 * (below-StatusBar overlay) and [AppTraceIslandAccessibilityService] (camera-hole overlay).
 */
internal class IslandOverlayWindowHelper(
    private val context: Context,
    private val overlayType: Int,
    private val positionOverCutout: Boolean,
    private val tag: String,
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private var composeView: ComposeView? = null
    private var isCreated = false

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    /** Initializes lifecycle state before attaching the overlay view. */
    fun onCreate() {
        if (isCreated) return
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        isCreated = true
    }

    /** Attaches the Dynamic Island [ComposeView] window if it is not already attached. */
    fun attach(): Boolean {
        if (!isCreated) onCreate()
        if (composeView != null) {
            resume()
            return true
        }

        val view = ComposeView(context = context).apply {
            setViewTreeLifecycleOwner(this@IslandOverlayWindowHelper)
            setViewTreeViewModelStoreOwner(this@IslandOverlayWindowHelper)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayWindowHelper)
            setContent {
                AppTraceTheme(themeMode = AppTraceThemeMode.SYSTEM) {
                    DynamicIslandOverlayComposable(
                        onInspectClick = { event ->
                            AppTraceIslandManager.onInspectClicked(context, event)
                        },
                        onHideClick = {
                            AppTraceIslandManager.clear(context)
                        },
                    )
                }
            }
        }

        val params = buildLayoutParams()
        composeView = view
        return runCatching {
            windowManager.addView(view, params)
            resume()
            true
        }.getOrElse { err ->
            Log.w(tag, "Unable to attach Dynamic Island overlay: ${err.message}")
            composeView = null
            false
        }
    }

    /** Moves the overlay lifecycle to resumed so animations and collectors stay active. */
    fun resume() {
        if (!isCreated) return
        if (lifecycleRegistry.currentState < Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
        if (lifecycleRegistry.currentState < Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    /** Detaches the overlay window without destroying the helper so it can reattach later. */
    fun detach() {
        val view = composeView ?: return
        composeView = null
        if (lifecycleRegistry.currentState >= Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState >= Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        runCatching { windowManager.removeView(view) }
    }

    /** Detaches the overlay and tears down all lifecycle and ViewModel resources. */
    fun destroy() {
        detach()
        if (isCreated && lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        store.clear()
        isCreated = false
    }

    private fun buildLayoutParams(): WindowManager.LayoutParams {
        val cutoutInfo = AppTraceCutoutDetector.detect(context)
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val topOffsetPx = if (positionOverCutout) {
            val capsuleHeightPx = (IslandDisplayFormatter.DEFAULT_CAPSULE_HEIGHT_DP * density).toInt()
            IslandDisplayFormatter.computeOverlayTopOffsetPx(
                cutoutHeightPx = cutoutInfo.cutoutHeightPx,
                statusBarHeightPx = cutoutInfo.statusBarHeightPx,
                capsuleHeightPx = capsuleHeightPx,
            )
        } else {
            val gapPx = (IslandDisplayFormatter.DEFAULT_BELOW_STATUS_BAR_GAP_DP * density).toInt()
            IslandDisplayFormatter.computeBelowStatusBarOffsetPx(
                statusBarHeightPx = cutoutInfo.statusBarHeightPx,
                gapPx = gapPx,
            )
        }

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
            if (positionOverCutout) WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS else 0

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = topOffsetPx
            if (positionOverCutout) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
    }
}
