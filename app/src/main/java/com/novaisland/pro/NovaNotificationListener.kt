package com.novaisland.pro

import android.app.Notification
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.graphics.Bitmap
import android.graphics.Canvas
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.novaisland.pro.data.AppFilter
import com.novaisland.pro.data.IslandSettings
import com.novaisland.pro.data.IslandSettingsStore
import com.novaisland.pro.data.LoggedNotification
import com.novaisland.pro.data.MediaSessionBridge
import com.novaisland.pro.data.NotificationLog

/**
 * Turns posted notifications into island events and keeps a local history of them.
 * Nothing is uploaded anywhere; the log lives in SharedPreferences on the device.
 */
class NovaNotificationListener : NotificationListenerService() {

    private val prefs by lazy { IslandSettingsStore.prefs(this) }

    /** The capsule asks for the system notification to be dismissed as well. */
    private val cancelReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val key = intent?.getStringExtra("key") ?: return
            runCatching { cancelNotification(key) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter("com.novaisland.pro.CANCEL_NOTIFICATION")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // An exported receiver let any app dismiss arbitrary notifications through
            // cancelNotification(key).
            registerReceiver(cancelReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(cancelReceiver, filter)
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(cancelReceiver) }
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getString(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getString("android.title")?.toString()
            ?: return
        // Plenty of notifications carry a title only; an empty body must not drop the event.
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence("android.text")?.toString()
            ?: ""

        val isMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MediaStyle") == true
        val isCall = notification.category == Notification.CATEGORY_CALL
        val isNav = notification.category == Notification.CATEGORY_NAVIGATION

        if (!isMedia && !isCall && !isNav) {
            if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0 || sbn.isOngoing) return
        }

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName)

        NotificationLog.append(
            prefs,
            LoggedNotification(
                packageName = sbn.packageName,
                appLabel = appLabel,
                title = title,
                text = text,
                timestamp = System.currentTimeMillis(),
                isMedia = isMedia
            )
        )

        if (isMedia) runCatching { MediaSessionBridge.refresh(this) }

        // Media, calls and navigation are system-level activities: they always get through.
        // Plain messages only surface for apps the user allowed.
        if (!isMedia && !isCall && !isNav && !AppFilter.allows(prefs, sbn.packageName)) return

        val actions = notification.actions?.take(2)?.mapNotNull { action ->
            val title = action.title?.toString() ?: return@mapNotNull null
            val pending = action.actionIntent ?: return@mapNotNull null
            title to pending
        } ?: emptyList()

        val replyAction = notification.actions?.firstOrNull { !it.remoteInputs.isNullOrEmpty() }

        val intent = Intent("com.novaisland.pro.EVENT").apply {
            putExtra("type", when {
                isCall -> "CALL"
                isNav -> "NAV"
                isMedia -> "MUSIC"
                else -> "MSG"
            })
            putExtra("title", title)
            putExtra("text", text)
            putExtra("icon", when {
                isCall -> "📞"
                isNav -> "🧭"
                isMedia -> "🎵"
                else -> "💬"
            })
            putExtra("color", when {
                isCall -> "#34C759"
                isNav -> "#0A84FF"
                isMedia -> "#00E676"
                else -> colorFor(sbn.packageName)
            })
            putExtra("appLabel", appLabel)
            putExtra("appIcon", appIcon(sbn.packageName))
            notification.contentIntent?.let { putExtra("contentIntent", it) }
            putStringArrayListExtra("actionTitles", ArrayList(actions.map { it.first }))
            putParcelableArrayListExtra("actionIntents", ArrayList(actions.map { it.second }))
            putExtra("notificationKey", sbn.key)
            putExtra("packageName", sbn.packageName)
            replyAction?.let { reply ->
                putExtra("replyActionIntent", reply.actionIntent)
                putExtra("replyInputs", reply.remoteInputs)
                putExtra("replyResultKey", reply.remoteInputs?.firstOrNull()?.resultKey)
            }
        }
        sendBroadcast(intent)

        // Optional: drop the original notification so the user does not read the same thing twice.
        if (prefs.getBoolean(IslandSettings.KEY_SILENCE, false) && !isMedia && !isCall) {
            runCatching { cancelNotification(sbn.key) }
        }
    }

    /** Brand colour of the posting app, used for the island accents. */
    private fun colorFor(pkg: String): String = when {
        pkg.contains("whatsapp") -> "#25D366"
        pkg.contains("facebook") || pkg.contains("messenger") -> "#1877F2"
        pkg.contains("instagram") -> "#E1306C"
        pkg.contains("telegram") -> "#0088CC"
        pkg.contains("snapchat") -> "#FFFC00"
        pkg.contains("youtube") -> "#FF0000"
        pkg.contains("gmail") || pkg.contains("gm") -> "#EA4335"
        pkg.contains("twitter") || pkg.endsWith(".x") -> "#1DA1F2"
        pkg.contains("tiktok") -> "#00F2FE"
        else -> "#FFFFFF"
    }

    private fun appIcon(pkg: String): Bitmap? = runCatching {
        val drawable = packageManager.getApplicationIcon(pkg)
        val size = (resources.displayMetrics.density * 48).toInt().coerceAtLeast(48)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        bitmap
    }.getOrNull()
}
