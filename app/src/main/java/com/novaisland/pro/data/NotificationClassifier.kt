package com.novaisland.pro.data

import android.app.Notification
import android.app.NotificationManager
import android.os.Bundle

/**
 * Decides which posted notifications deserve the capsule.
 *
 * Silent channels (music controls, background services, "app is running") were showing up like a
 * real message, which made the island look random. Calls, media and navigation are system-level
 * activities and always get through.
 */
data class NotificationProgressSegment(val length: Int, val color: Int)
data class NotificationProgressPoint(val position: Int, val color: Int)

object NotificationClassifier {
    /** Android 16+ ProgressStyle extras; keys mirror the public notification payload. */
    @Suppress("DEPRECATION")
    fun progressSegments(extras: Bundle): List<NotificationProgressSegment> =
        extras.getParcelableArrayList<Bundle>("android.progressSegments").orEmpty().mapNotNull { item ->
            val length = item.getInt("length")
            if (length <= 0) null else NotificationProgressSegment(length, item.getInt("colorInt", 0))
        }

    @Suppress("DEPRECATION")
    fun progressPoints(extras: Bundle): List<NotificationProgressPoint> =
        extras.getParcelableArrayList<Bundle>("android.progressPoints").orEmpty().mapNotNull { item ->
            val position = item.getInt("position", -1)
            if (position < 0) null else NotificationProgressPoint(position, item.getInt("colorInt", 0))
        }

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
