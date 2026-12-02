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

    /** Grace given to an activity whose policy is AFTER before its slot disappears. */
    const val AFTER_GRACE_MS = 4_000L

    /**
     * Applies the dismissal policy when an activity ends: IMMEDIATE and DEFAULT free the slot,
     * AFTER keeps it until [IslandEvent.endsAt] so the person can still tap it.
     */
    fun end(current: List<IslandEvent>, key: String, now: Long): List<IslandEvent> =
        current.mapNotNull { event ->
            if (event.notificationKey != key) return@mapNotNull event
            when (event.dismissal) {
                DismissalPolicy.AFTER -> event.copy(endsAt = event.endsAt ?: now + AFTER_GRACE_MS)
                else -> null
            }
        }

    /** Restores the queue after a process death, dropping whatever expired meanwhile. */
    fun restore(saved: List<IslandEvent>, now: Long): List<IslandEvent> =
        IslandExpiry.prune(now, saved).sortedByDescending { it.priority }.take(MAX)

    fun merge(current: List<IslandEvent>, incoming: IslandEvent): List<IslandEvent> {
        val kept = current.filterNot { identity(it) == identity(incoming) }
        // current is stored newest first, so prepending keeps every rank in time order.
        return IslandPriority.sort(listOf(incoming) + kept) { it.priority }.take(MAX)
    }
}
