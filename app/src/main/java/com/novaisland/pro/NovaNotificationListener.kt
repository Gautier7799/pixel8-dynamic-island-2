package com.novaisland.pro

import android.app.Notification
import android.content.Intent
import android.media.session.MediaSession
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NovaNotificationListener : NotificationListenerService() {

    @Volatile
    private var activeNotificationKey: String? = null

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // Never mirror this app's own foreground/service notifications.
        if (sbn.packageName == packageName) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = sbn.notification.extras
        val appLabel = sbn.packageName.substringAfterLast('.')
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: appLabel
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        // Ignore empty placeholders, but keep ongoing notifications such as
        // navigation and downloads because they represent live activities.
        if (text.isBlank() && title == appLabel) return

        val category = sbn.notification.category.orEmpty()
        val isMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            extras.getString(Notification.EXTRA_TEMPLATE) ==
            "android.app.Notification\$MediaStyle"

        val type = when {
            isMedia -> "MUSIC"
            category == Notification.CATEGORY_CALL -> "CALL"
            category == Notification.CATEGORY_NAVIGATION -> "NAVIGATION"
            category == "progress" || category == "service" -> "LIVE"
            else -> "MSG"
        }

        val pkg = sbn.packageName.lowercase()
        val colorHex = when {
            pkg.contains("facebook") || pkg.contains("messenger") -> "#1877F2"
            pkg.contains("whatsapp") -> "#25D366"
            pkg.contains("instagram") -> "#E1306C"
            pkg.contains("twitter") || pkg.endsWith(".x") -> "#1DA1F2"
            pkg.contains("snapchat") -> "#FFFC00"
            pkg.contains("tiktok") -> "#00F2FE"
            pkg.contains("youtube") -> "#FF0000"
            pkg.contains("gmail") -> "#EA4335"
            pkg.contains("telegram") -> "#0088CC"
            else -> "#FFFFFF"
        }

        val icon = when (type) {
            "MUSIC" -> "🎵"
            "CALL" -> "📞"
            "NAVIGATION" -> "🧭"
            "LIVE" -> "⏳"
            else -> "💬"
        }

        val eventIntent = Intent(ACTION_EVENT)
            .setPackage(packageName)
            .putExtra("type", type)
            .putExtra("title", title)
            .putExtra("text", text)
            .putExtra("icon", icon)
            .putExtra("color", if (isMedia) "#00E676" else colorHex)

        sbn.notification.contentIntent?.let {
            eventIntent.putExtra("contentIntent", it)
        }
        // Forward the active media session so the island can control real playback.
        val mediaToken = extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
        if (mediaToken != null) eventIntent.putExtra("mediaSessionToken", mediaToken)

        activeNotificationKey = sbn.key
        sendBroadcast(eventIntent)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Clear only when the notification currently represented by the island
        // is removed; removing an older notification must not hide a newer one.
        if (activeNotificationKey == sbn.key) {
            activeNotificationKey = null
            sendBroadcast(Intent(ACTION_CLEAR).setPackage(packageName))
        }
    }

    override fun onListenerDisconnected() {
        activeNotificationKey = null
        super.onListenerDisconnected()
    }

    private companion object {
        const val ACTION_EVENT = "com.novaisland.pro.EVENT"
        const val ACTION_CLEAR = "com.novaisland.pro.CLEAR"
    }
}
