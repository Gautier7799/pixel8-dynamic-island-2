package com.novaisland.pro.data

import android.app.Notification
import android.app.NotificationManager

/**
 * Decides which posted notifications deserve the capsule.
 *
 * Silent channels (music controls, background services, "app is running") were showing up like a
 * real message, which made the island look random. Calls, media and navigation are system-level
 * activities and always get through.
 */
object NotificationClassifier {
    fun isSilent(
        importance: Int?,
        isAmbient: Boolean = false,
        priority: Int = Notification.PRIORITY_DEFAULT
    ): Boolean {
        if (isAmbient) return true
        if (importance != null && importance != NotificationManager.IMPORTANCE_UNSPECIFIED) {
            return importance < NotificationManager.IMPORTANCE_DEFAULT
        }
        return priority < Notification.PRIORITY_DEFAULT
    }

    /** Percentage for a determinate progress notification, or null when there is none. */
    fun progressPercent(progress: Int, max: Int, indeterminate: Boolean): Int? {
        if (indeterminate || max <= 0 || progress < 0) return null
        return (progress.toLong() * 100 / max).toInt().coerceIn(0, 100)
    }
}
