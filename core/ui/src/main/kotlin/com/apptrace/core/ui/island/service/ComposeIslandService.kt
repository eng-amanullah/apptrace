package com.apptrace.core.ui.island.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.apptrace.core.ui.R

/**
 * Foreground [Service] hosting the standard `TYPE_APPLICATION_OVERLAY` Dynamic Island capsule.
 * Anchored cleanly below the StatusBar so every tap expands, collapses, hides, or inspects
 * without Android's StatusBar window intercepting touch events.
 */
class ComposeIslandService : Service() {

    private var overlayHelper: IslandOverlayWindowHelper? = null
    private var isForegroundStarted = false

    override fun onCreate() {
        super.onCreate()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        overlayHelper = IslandOverlayWindowHelper(
            context = this,
            overlayType = overlayType,
            positionOverCutout = false,
            tag = TAG,
        ).also { it.onCreate() }
        startForegroundNotification()
        overlayHelper?.attach()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isForegroundStarted) {
            startForegroundNotification()
        }
        overlayHelper?.attach()
        overlayHelper?.resume()
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.apptrace_island_service_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.apptrace_island_service_channel_description)
                    setShowBadge(false)
                },
            )
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_apptrace_logo)
            .setContentTitle(getString(R.string.apptrace_island_service_title))
            .setContentText(getString(R.string.apptrace_island_service_subtitle))
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setOngoing(true)
            .build()

        runCatching {
            val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                foregroundServiceType,
            )
            isForegroundStarted = true
        }.onFailure { err ->
            Log.w(TAG, "Unable to promote ComposeIslandService to foreground: ${err.message}")
            stopSelf()
        }
    }

    override fun onDestroy() {
        overlayHelper?.destroy()
        overlayHelper = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "ComposeIslandService"
        private const val CHANNEL_ID = "apptrace_island_overlay_channel"
        private const val NOTIFICATION_ID = 7110
    }
}
