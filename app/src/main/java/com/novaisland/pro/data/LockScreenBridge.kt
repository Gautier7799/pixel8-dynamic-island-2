package com.novaisland.pro.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.novaisland.pro.MainActivity
import com.novaisland.pro.R
import com.novaisland.pro.ui.tr

/**
 * Mirrors the current island activity on the lock screen as a silent, ongoing notification.
 * It is a plain notification — no service, no polling, no network.
 */
object LockScreenBridge {
    private const val CHANNEL_ID = "island_live_activity"
    private const val NOTIFICATION_ID = 0x1515

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            tr("Activité de l'île"),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = tr("État de l'activité en cours sur l'écran de verrouillage")
            setShowBadge(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(
        context: Context,
        title: String,
        text: String,
        appLabel: String,
        icon: Bitmap?,
        progress: Int?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)

        val views = RemoteViews(context.packageName, R.layout.lock_activity).apply {
            setTextViewText(R.id.lock_title, title)
            setTextViewText(R.id.lock_text, text.ifBlank { appLabel })
            if (icon != null) {
                setImageViewBitmap(R.id.lock_icon, icon)
            } else {
                setImageViewResource(R.id.lock_icon, R.mipmap.ic_launcher)
            }
            if (progress != null) {
                setViewVisibility(R.id.lock_progress, android.view.View.VISIBLE)
                setProgressBar(R.id.lock_progress, 100, progress.coerceIn(0, 100), false)
            } else {
                setViewVisibility(R.id.lock_progress, android.view.View.GONE)
            }
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setCustomContentView(views)
            .setCustomBigContentView(views)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .build()

        runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, notification)
        }
    }

    fun clear(context: Context) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
    }
}
