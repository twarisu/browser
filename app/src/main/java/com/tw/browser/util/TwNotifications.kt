package com.tw.browser.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Chrome-style notification plumbing: two channels (downloads + site alerts) and
 * small helpers. Everything is best-effort; a missing permission never crashes.
 */
object TwNotifications {

    const val CHANNEL_DOWNLOADS = "tw_downloads"
    const val CHANNEL_SITES = "tw_sites"

    private const val ID_DOWNLOAD = 1001
    private const val ID_GENERAL = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_DOWNLOADS,
                    "Downloads",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = "Download progress and finished files" },
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SITES,
                    "Site notifications",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = "Alerts from websites you allowed" },
            )
        }
    }

    fun notifyDownloadStarted(context: Context, fileName: String) {
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloading")
            .setContentText(fileName.ifBlank { "File" })
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        post(context, ID_DOWNLOAD, notification)
    }

    fun notifyGeneral(context: Context, title: String, message: String) {
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_SITES)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        post(context, ID_GENERAL, notification)
    }

    private fun post(context: Context, id: Int, notification: android.app.Notification) {
        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}
