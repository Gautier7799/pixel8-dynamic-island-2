package com.novaisland.pro.data

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** One entry of the on-device notification history. Nothing leaves the phone. */
data class LoggedNotification(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val isMedia: Boolean
)

object NotificationLog {
    private const val KEY = "notification_history"
    private const val LIMIT = 60

    fun read(prefs: SharedPreferences): List<LoggedNotification> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                LoggedNotification(
                    packageName = item.optString("pkg"),
                    appLabel = item.optString("app"),
                    title = item.optString("title"),
                    text = item.optString("text"),
                    timestamp = item.optLong("ts"),
                    isMedia = item.optBoolean("media")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun append(prefs: SharedPreferences, entry: LoggedNotification) {
        val updated = (listOf(entry) + read(prefs)).take(LIMIT)
        write(prefs, updated)
    }

    fun clear(prefs: SharedPreferences) = prefs.edit { remove(KEY) }

    private fun write(prefs: SharedPreferences, entries: List<LoggedNotification>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("pkg", entry.packageName)
                    .put("app", entry.appLabel)
                    .put("title", entry.title)
                    .put("text", entry.text)
                    .put("ts", entry.timestamp)
                    .put("media", entry.isMedia)
            )
        }
        prefs.edit { putString(KEY, array.toString()) }
    }
}
