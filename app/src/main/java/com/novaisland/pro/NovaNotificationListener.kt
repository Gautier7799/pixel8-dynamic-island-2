package com.novaisland.pro

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.Intent
import android.media.session.MediaSession
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NovaNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Rehydrate the island with notifications that were already active before reconnect.
        activeNotifications?.forEach { notification ->
            runCatching { onNotificationPosted(notification) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // Never mirror this app's own foreground/service notifications.
        if (sbn.packageName == packageName) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val notification = sbn.notification
        val extras = notification.extras
        val appLabel = sbn.packageName.substringAfterLast('.')
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: appLabel
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        // Ignore empty placeholders, but keep ongoing notifications such as
        // navigation, calls, downloads and transfers as live island events.
        if (text.isBlank() && title == appLabel) return

        val category = notification.category.orEmpty()
        val isMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            extras.getString(Notification.EXTRA_TEMPLATE) ==
            "android.app.Notification\$MediaStyle"
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        // Progress values are stored in Notification.extras, not public Notification fields.
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val hasProgress = progressMax > 0
        val isLiveActivity = category == "progress" ||
            category == "service" ||
            (isOngoing && hasProgress)

        val type = when {
            isMedia -> "MUSIC"
            category == Notification.CATEGORY_CALL -> "CALL"
            category == Notification.CATEGORY_NAVIGATION -> "NAVIGATION"
            isLiveActivity -> "LIVE"
            else -> "MSG"
        }

        val pkg = sbn.packageName.lowercase()
        val iconAccentColor = resolveAppIconAccent(sbn.packageName)
        val colorHex = iconAccentColor ?: when {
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

        val persistent = isOngoing || isMedia ||
            type == "CALL" || type == "NAVIGATION" || type == "LIVE"

        // Forward only actions explicitly supplied by the source notification.
        // Their labels are inspected so the island never guesses answer/decline order.
        val notificationActions = notification.actions.orEmpty()
        fun actionLabel(action: Notification.Action?): String =
            action?.title?.toString()?.takeIf { it.isNotBlank() }.orEmpty()
        val answerAction = if (type == "CALL") notificationActions.firstOrNull { action ->
            val label = actionLabel(action).lowercase()
            action.actionIntent != null && listOf("answer", "accept", "pick up", "répond", "قبول", "رد").any { keyword -> label.contains(keyword) }
        } else null
        val declineAction = if (type == "CALL") notificationActions.firstOrNull { action ->
            val label = actionLabel(action).lowercase()
            action.actionIntent != null && listOf("decline", "reject", "hang up", "end call", "refus", "رفض", "إنهاء").any(label::contains)
        } else null
        val navigationAction = if (type == "NAVIGATION") notificationActions.firstOrNull { it.actionIntent != null } else null

        val eventIntent = Intent(ACTION_EVENT)
            .setPackage(packageName)
            .putExtra("eventKey", sbn.key)
            .putExtra("sourcePackage", sbn.packageName)
            .putExtra("persistent", persistent)
            .putExtra("progress", progress)
            .putExtra("progressMax", progressMax)
            .putExtra("type", type)
            .putExtra("title", title)
            .putExtra("text", text)
            .putExtra("icon", icon)
            .putExtra("color", if (isMedia) "#00E676" else colorHex)

        answerAction?.let {
            eventIntent.putExtra("primaryActionIntent", it.actionIntent)
            eventIntent.putExtra("primaryActionLabel", actionLabel(it))
        }
        declineAction?.let {
            eventIntent.putExtra("secondaryActionIntent", it.actionIntent)
            eventIntent.putExtra("secondaryActionLabel", actionLabel(it))
        }
        navigationAction?.let {
            eventIntent.putExtra("primaryActionIntent", it.actionIntent)
            eventIntent.putExtra("primaryActionLabel", actionLabel(it))
        }

        // For incoming calls prefer the full-screen call UI when provided.
        val openIntent = notification.fullScreenIntent ?: notification.contentIntent
        openIntent?.let {
            eventIntent.putExtra("contentIntent", it)
        }

        // Forward the active media session so the island can control real playback.
        val mediaToken = extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
        if (mediaToken != null) eventIntent.putExtra("mediaSessionToken", mediaToken)

        sendBroadcast(eventIntent)
    }

    private fun resolveAppIconAccent(packageName: String): String? = runCatching {
        val drawable = packageManager.getApplicationIcon(packageName)
        val size = 32
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)

        val hsv = FloatArray(3)
        var bestColor: Int? = null
        var bestScore = 0f
        for (y in 0 until size step 2) {
            for (x in 0 until size step 2) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(pixel) < 160) continue
                android.graphics.Color.colorToHSV(pixel, hsv)
                val saturation = hsv[1]
                val value = hsv[2]
                if (saturation < 0.28f || value < 0.22f || value > 0.98f) continue
                val score = saturation * (1f - kotlin.math.abs(value - 0.72f) * 0.35f)
                if (score > bestScore) {
                    bestScore = score
                    bestColor = pixel
                }
            }
        }
        bitmap.recycle()
        bestColor?.let { String.format("#%06X", 0xFFFFFF and it) }
    }.getOrNull()

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Remove the exact notification; other active activities must remain visible.
        sendBroadcast(
            Intent(ACTION_REMOVE)
                .setPackage(packageName)
                .putExtra("eventKey", sbn.key)
        )
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
    }

    private companion object {
        const val ACTION_EVENT = "com.novaisland.pro.EVENT"
        const val ACTION_REMOVE = "com.novaisland.pro.REMOVE"
        const val ACTION_CLEAR = "com.novaisland.pro.CLEAR"
    }
}
