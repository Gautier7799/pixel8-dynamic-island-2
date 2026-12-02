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

    /**
     * Rank first, so a call is never pushed out by a message; then the relevance score, which is how
     * ActivityKit picks the activity to show when several are live; then the newest.
     */
    private fun ordered(events: List<IslandEvent>): List<IslandEvent> = events.sortedWith(
        compareByDescending<IslandEvent> { it.priority }
            .thenByDescending { it.relevance }
            .thenByDescending { it.createdAt }
    )

    /** Restores the queue after a process death, dropping whatever expired meanwhile. */
    fun restore(saved: List<IslandEvent>, now: Long): List<IslandEvent> =
        ordered(IslandExpiry.prune(now, saved)).take(MAX)

    fun merge(current: List<IslandEvent>, incoming: IslandEvent): List<IslandEvent> {
        val kept = current.filterNot { identity(it) == identity(incoming) }
        return ordered(listOf(incoming) + kept).take(MAX)
    }
}
