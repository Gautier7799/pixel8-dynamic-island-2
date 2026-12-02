package com.novaisland.pro.data

/**
 * Small pieces of live information shown on both sides of the camera hole while the island rests.
 */
enum class IslandWidget(val key: String, val label: String, val hint: String, val icon: String) {
    BATTERY("BATTERY", "Batterie", "Niveau et état de charge", "🔋"),
    CLOCK("CLOCK", "Heure", "Heure courante", "🕐"),
    DATE("DATE", "Date", "Jour et mois", "📅"),
    UNREAD("UNREAD", "Non lues", "Notifications reçues dans les 12 dernières heures", "✉️"),
    NETWORK("NETWORK", "Réseau", "Wi-Fi ou données mobiles", "📶");

    companion object {
        fun parse(raw: String): List<String> = raw.split(',')
            .map { it.trim() }
            .filter { key -> values().any { it.key == key } }
            .distinct()

        fun format(keys: List<String>): String = keys
            .filter { key -> values().any { it.key == key } }
            .distinct()
            .joinToString(",")
    }
}

/** Pure formatting for the widget values, so the wording can be tested without Android. */
object WidgetFormat {
    fun battery(level: Int, charging: Boolean): String {
        if (level < 0) return ""
        return if (charging) "$level% ⚡" else "$level%"
    }

    fun clock(hour: Int, minute: Int, use24h: Boolean): String {
        val h = if (use24h) hour else (if (hour % 12 == 0) 12 else hour % 12)
        val suffix = if (use24h) "" else if (hour < 12) " AM" else " PM"
        return "%d:%02d%s".format(h, minute, suffix)
    }

    fun date(weekday: String, day: Int, month: String): String =
        listOf(weekday, "$day", month).filter { it.isNotBlank() }.joinToString(" ")

    fun unread(count: Int): String = when {
        count <= 0 -> ""
        count > 9 -> "9+"
        else -> count.toString()
    }

    fun network(wifi: Boolean, mobile: Boolean): String = when {
        wifi -> "Wi-Fi"
        mobile -> "4G"
        else -> ""
    }
}
