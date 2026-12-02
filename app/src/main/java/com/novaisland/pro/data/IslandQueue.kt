package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent

/**
 * The live activities shown in the capsule.
 *
 * A notification that is updated (download progress, an edited message, a reposted media session)
 * arrives again with the same key. It must refresh its slot instead of stacking a copy of itself,
 * which is what made the capsule look like it was showing random old notifications.
 */
object IslandQueue {
    const val MAX = 3

    fun identity(event: IslandEvent): String =
        event.notificationKey ?: "${event.type}|${event.appLabel}|${event.title}|${event.text}"

    fun merge(current: List<IslandEvent>, incoming: IslandEvent): List<IslandEvent> {
        val kept = current.filterNot { identity(it) == identity(incoming) }
        // current is stored newest first, so prepending keeps every rank in time order.
        return IslandPriority.sort(listOf(incoming) + kept) { it.priority }.take(MAX)
    }
}
