package com.novaisland.pro
import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NovaNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: sbn.packageName.substringAfterLast('.')
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val intent = Intent("com.novaisland.pro.EVENT").setPackage(packageName)
        
        val contentIntent = sbn.notification.contentIntent
        if (contentIntent != null) intent.putExtra("contentIntent", contentIntent)

        val isMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) || extras.getString(Notification.EXTRA_TEMPLATE) == "android.app.Notification\$MediaStyle"
        if (isMedia) {
            intent.putExtra("type", "MUSIC"); intent.putExtra("title", title); intent.putExtra("text", text); intent.putExtra("icon", "🎵"); intent.putExtra("color", "#00E676")
        } else {
            if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0 || sbn.isOngoing) return
            if (text.isBlank() && title == sbn.packageName.substringAfterLast('.')) return
            val pkg = sbn.packageName
            val colorHex = when {
                pkg.contains("facebook") || pkg.contains("messenger") -> "#1877F2"
                pkg.contains("whatsapp") -> "#25D366"
                pkg.contains("instagram") -> "#E1306C"
                pkg.contains("twitter") || pkg.contains("x") -> "#1DA1F2"
                pkg.contains("snapchat") -> "#FFFC00"
                pkg.contains("tiktok") -> "#00F2FE"
                pkg.contains("youtube") -> "#FF0000"
                pkg.contains("gmail") -> "#EA4335"
                pkg.contains("telegram") -> "#0088CC"
                else -> "#FFFFFF"
            }
            intent.putExtra("type", "MSG"); intent.putExtra("title", title); intent.putExtra("text", text); intent.putExtra("icon", "💬"); intent.putExtra("color", colorHex)
        }
        sendBroadcast(intent)
    }
}
