package com.apptrace.core.ui.island.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.island.model.AppTraceIslandEvent

/**
 * Lightweight notification shade fallback adapter for the Dynamic Island developer debugging interface.
 */
object AppTraceIslandNotification {

    const val CHANNEL_ID = "apptrace_island_channel"
    private const val NOTIFICATION_ID = 7109

    fun postNotification(context: Context, event: AppTraceIslandEvent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AppTrace Live Island",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Live developer activity notifications"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_apptrace_logo)
            .setContentTitle("[${event.category.name}] ${event.title}")
            .setContentText(event.subtitle)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)

        manager.notify(NOTIFICATION_ID, builder.build())
    }

    fun clearNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(NOTIFICATION_ID)
    }
}
