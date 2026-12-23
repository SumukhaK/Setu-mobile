package dev.setu.mobile.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import dev.genadb.sdk.NotificationContent
import dev.setu.mobile.MainActivity
import dev.setu.mobile.R

/**
 * Builds the hosting notification (P06, AD-2). It has no state and never calls
 * the SDK: only [NotificationContent.publicText] reaches either variant, so a
 * pairing code cannot appear on the lock screen. Tapping it opens Setu, and its
 * one action stops hosting (A09).
 */
object HostingNotification {
    const val NOTIFICATION_ID = 1
    const val CHANNEL_ID = "hosting"

    fun build(context: Context, content: NotificationContent): Notification {
        val publicVersion = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(content.title)
            .setContentText(content.publicText)
            .build()

        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(content.title)
            .setContentText(content.publicText)
            .setVisibility(Notification.VISIBILITY_SECRET)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPublicVersion(publicVersion)
            .setContentIntent(openSetu(context))
            .addAction(stopAction(context))
            .build()
    }

    /** The launcher's own intent, so an open Setu comes back as it was. */
    private fun openSetu(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun stopAction(context: Context): Notification.Action {
        val stop = PendingIntent.getService(
            context,
            0,
            HostingService.stopIntent(context),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Action.Builder(null as Icon?, context.getString(R.string.hosting_stop), stop).build()
    }

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.hosting_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
