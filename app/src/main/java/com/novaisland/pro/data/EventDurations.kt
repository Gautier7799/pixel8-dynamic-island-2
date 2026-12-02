package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent

/**
 * How long each kind of activity stays on screen. A type the user tuned wins; everything else
 * follows the global "Repli automatique" delay.
 */
object EventDurations {
    const val GLOBAL = 0

    val TYPES = listOf("MSG", "MUSIC", "CALL", "NAV", "TIMER", "SYSTEM", "BATTERY")

    fun typeOf(event: IslandEvent): String = if (event.timerEnd != null) "TIMER" else event.type

    fun secondsFor(settings: IslandSettings, event: IslandEvent): Int {
        val override = settings.durations[typeOf(event)] ?: GLOBAL
        return if (override > 0) override else settings.collapseSeconds
    }

    /** `MSG=5;MUSIC=0` — compact enough to live in one preference string. */
    fun parse(raw: String): Map<String, Int> = raw.split(';')
        .mapNotNull { part ->
            val key = part.substringBefore('=', "").trim()
            val value = part.substringAfter('=', "").trim().toIntOrNull()
            if (key.isEmpty() || value == null) null else key to value
        }
        .toMap()

    fun format(durations: Map<String, Int>): String = durations.entries
        .filter { it.value != GLOBAL }
        .joinToString(";") { "${it.key}=${it.value}" }
}
