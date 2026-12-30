package com.apptrace.core.ui.island.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.oem.util.HyperIslandPayloadBuilder

/**
 * Notification adapter supporting Android 16+ (API 36+) promoted Live Updates with
 * `ProgressStyle`, optional Xiaomi HyperOS 3+ HyperIsland (`miui.focus.param`) metadata,
 * and standard notification shade fallbacks.
 */
object AppTraceIslandNotification {

    const val CHANNEL_ID = "apptrace_island_channel"
    const val LIVE_UPDATE_CHANNEL_ID = "apptrace_island_live_update_channel"
    private const val NOTIFICATION_ID = 7109
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    private const val PROGRESS_MAX = 100

    /** Returns true when Android 16+ promoted Live Update notifications are permitted. */
    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return runCatching { manager.canPostPromotedNotifications() }.getOrDefault(false)
    }

    /** Creates an intent opening Android's promoted notification settings screen on API 36+. */
    fun createPromotedNotificationSettingsIntent(context: Context): Intent {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * Posts an Android 16+ promoted Live Update notification using `ProgressStyle` (and
     * Xiaomi HyperIsland extras when supported/allowed); falls back to a standard notification.
     */
    fun postLiveUpdateOrNotification(
        context: Context,
        event: AppTraceIslandEvent,
        eventCount: Int = 1,
        contentIntent: PendingIntent? = null,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && canPostPromotedNotifications(context)) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
            ensureLiveUpdateChannel(context = context, manager = manager)
            val labels = IslandDisplayFormatter.formatCompactLabels(
                event = event,
                eventCount = eventCount,
            )
            val shortChipText = IslandDisplayFormatter.formatShortChipText(labels = labels)
            val progressColor = colorIntFor(event.category)
            val progressStyle = Notification.ProgressStyle()
                .setStyledByProgress(false)
                .addProgressSegment(
                    Notification.ProgressStyle.Segment(PROGRESS_MAX).setColor(progressColor),
                )
                .setProgress(PROGRESS_MAX)
            val extras = Bundle().apply {
                putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
                if (HyperIslandPayloadBuilder.isHyperIslandSupported(context)) {
                    putString(
                        HyperIslandPayloadBuilder.EXTRA_FOCUS_PARAM,
                        HyperIslandPayloadBuilder.buildJson(
                            event = event,
                            eventCount = eventCount,
                        ),
                    )
                    putBundle(
                        HyperIslandPayloadBuilder.EXTRA_FOCUS_PICS,
                        Bundle().apply {
                            putParcelable(
                                HyperIslandPayloadBuilder.KEY_PIC_LOGO,
                                Icon.createWithResource(context, R.drawable.ic_apptrace_logo),
                            )
                        },
                    )
                }
            }
            val notification = Notification.Builder(context, LIVE_UPDATE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_apptrace_logo)
                .setContentTitle(event.title)
                .setContentText(event.subtitle.ifBlank { event.category.name })
                .setStyle(progressStyle)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setColorized(false)
                .setGroupSummary(false)
                .setShowWhen(false)
                .setShortCriticalText(shortChipText)
                .addExtras(extras)
                .apply {
                    if (contentIntent != null) {
                        setContentIntent(contentIntent)
                    }
                }
                .build()
            manager.notify(NOTIFICATION_ID, notification)
            return true
        }
        postNotification(context = context, event = event, contentIntent = contentIntent)
        return false
    }

    /** Posts a standard notification shade fallback for the latest debugging event. */
    fun postNotification(
        context: Context,
        event: AppTraceIslandEvent,
        contentIntent: PendingIntent? = null,
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.apptrace_island_service_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.apptrace_island_service_channel_description)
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
            .apply {
                if (contentIntent != null) {
                    setContentIntent(contentIntent)
                }
            }

        manager.notify(NOTIFICATION_ID, builder.build())
    }

    /** Cancels any active Live Update or fallback Dynamic Island notification. */
    fun clearNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(NOTIFICATION_ID)
    }

    private fun ensureLiveUpdateChannel(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            LIVE_UPDATE_CHANNEL_ID,
            context.getString(R.string.apptrace_island_live_update_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.apptrace_island_live_update_channel_description)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun colorIntFor(category: AppTraceIslandCategory): Int {
        return when (category) {
            AppTraceIslandCategory.CRASH,
            AppTraceIslandCategory.ANR,
            AppTraceIslandCategory.HTTP_ERROR,
            -> 0xFFFF6B6B.toInt()

            AppTraceIslandCategory.HTTP_SUCCESS -> 0xFF34D399.toInt()
            AppTraceIslandCategory.MOCK -> 0xFFFBBF24.toInt()
            AppTraceIslandCategory.PERFORMANCE,
            AppTraceIslandCategory.DATABASE,
            -> 0xFF38BDF8.toInt()

            AppTraceIslandCategory.ANALYTICS -> 0xFF818CF8.toInt()
        }
    }
}
