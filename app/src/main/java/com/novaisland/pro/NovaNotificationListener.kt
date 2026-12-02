package com.novaisland.pro

import android.app.Notification
import android.os.SystemClock
import android.graphics.Bitmap
import android.graphics.Canvas
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.Ranking
import android.service.notification.StatusBarNotification
import com.novaisland.pro.data.AppFilter
import com.novaisland.pro.data.IslandSettings
import com.novaisland.pro.data.IslandSettingsStore
import com.novaisland.pro.data.LoggedNotification
import com.novaisland.pro.data.MediaSessionBridge
import com.novaisland.pro.data.NotificationClassifier
import com.novaisland.pro.data.NotificationText
import com.novaisland.pro.data.NotificationLog

/**
 * Turns posted notifications into island events and keeps a local history of them.
 * Nothing is uploaded anywhere; the log lives in SharedPreferences on the device.
 */
class NovaNotificationListener : NotificationListenerService() {

    private val prefs by lazy { IslandSettingsStore.prefs(this) }

    private companion object {
        /** Not exposed as a public constant on Notification. */
        const val CHRONOMETER_BASE = "android.chronometerBase"
    }

    /** The capsule asks for the system notification to be dismissed as well. */
    private val cancelListener: (String) -> Unit = { key ->
        runCatching { cancelNotification(key) }
    }

    override fun onCreate() {
        super.onCreate()
        IslandBus.onCancel(cancelListener)
    }

    override fun onDestroy() {
        IslandBus.offCancel(cancelListener)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getString(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getString("android.title")?.toString()
            ?: return
        // Plenty of notifications carry a title only; an empty body must not drop the event.
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.toList()
        val text = NotificationText.body(
            text = extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequence("android.text"),
            bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
            lines = lines
        )

        val isMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MediaStyle") == true
        val isCall = notification.category == Notification.CATEGORY_CALL
        val isNav = notification.category == Notification.CATEGORY_NAVIGATION

        // A download reports itself as ongoing with a progress bar; it is exactly what the user
        // wants to watch, so ongoing only disqualifies notifications without progress.
        val progressIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val progressSegments = NotificationClassifier.progressSegments(extras)
        val progressPoints = NotificationClassifier.progressPoints(extras)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0).takeIf { it > 0 }
            ?: progressSegments.sumOf { it.length }.takeIf { it > 0 }
        val progress = NotificationClassifier.progressPercent(
            progress = extras.getInt(Notification.EXTRA_PROGRESS, -1),
            max = progressMax ?: 0,
            indeterminate = progressIndeterminate
        )
        val ranking = rankingOf(sbn.key)
        val silent = NotificationClassifier.isSilent(
            importance = ranking?.importance,
            isAmbient = ranking?.isAmbient ?: false,
            priority = notification.priority
        )

        if (!isMedia && !isCall && !isNav) {
            // A progress activity remains useful even when its notification channel is quiet.
            if (silent && progress == null && !progressIndeterminate) return
            if (progress == null && !progressIndeterminate &&
                ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0 || sbn.isOngoing)
            ) return
        }

        // Clock and timer apps post a count-down chronometer whose base is an elapsedRealtime stamp.
        val timerEnd = if (extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false) &&
            extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        ) {
            val base = extras.getLong(CHRONOMETER_BASE, 0L)
            if (base > 0L) System.currentTimeMillis() + (base - SystemClock.elapsedRealtime()) else null
        } else {
            null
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

        // Same process as the overlay: hand the event over directly, no parcel round-trip and no
        // broadcast export rules in the way.
        IslandBus.post(
            IslandEvent(
                type = when {
                    isCall -> "CALL"
                    isNav -> "NAV"
                    isMedia -> "MUSIC"
                    else -> "MSG"
                },
                title = title,
                text = text,
                icon = when {
                    isCall -> "\uD83D\uDCDE"
                    isNav -> "\uD83E\uDDED"
                    isMedia -> "\uD83C\uDFB5"
                    else -> "\uD83D\uDCAC"
                },
                colorStr = when {
                    isCall -> "#34C759"
                    isNav -> "#0A84FF"
                    isMedia -> "#00E676"
                    else -> colorFor(sbn.packageName)
                },
                pendingIntent = notification.contentIntent,
                appLabel = appLabel,
                appIcon = appIcon(sbn.packageName),
                progress = progress,
                progressMax = progressMax,
                progressSegments = progressSegments,
                progressPoints = progressPoints,
                progressIndeterminate = progressIndeterminate,
                timerEnd = timerEnd,
                actions = actions.map { IslandAction(it.first, it.second) },
                isCall = isCall,
                callStart = if (isCall) System.currentTimeMillis() else null,
                notificationKey = sbn.key,
                packageName = sbn.packageName,
                replyAction = replyAction?.actionIntent,
                replyInputs = replyAction?.remoteInputs,
                replyResultKey = replyAction?.remoteInputs?.firstOrNull()?.resultKey
            )
        )

        // Optional: drop the original notification so the user does not read the same thing twice.
        if (prefs.getBoolean(IslandSettings.KEY_SILENCE, false) && !isMedia && !isCall) {
            runCatching { cancelNotification(sbn.key) }
        }
    }

    private fun rankingOf(key: String): Ranking? {
        val out = Ranking()
        val found = runCatching { currentRanking.getRanking(key, out) }.getOrDefault(false)
        return if (found) out else null
    }

    /** A notification leaving the shade must leave the capsule too. */
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        IslandBus.dismissed(sbn.key)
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
