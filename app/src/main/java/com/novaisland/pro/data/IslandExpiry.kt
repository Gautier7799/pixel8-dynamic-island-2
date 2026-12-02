package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent

/** What happens to the capsule slot when the activity behind it ends. */
enum class DismissalPolicy {
    /** Drop the slot immediately, for activities that must not linger at all. */
    IMMEDIATE,

    /** Drop the slot when the activity ends; the capsule animates out with its last frame. */
    DEFAULT,

    /** Keep the slot until [IslandEvent.endsAt] so it can still be tapped. */
    AFTER
}

/**
 * Lifetime of a live activity, following ActivityKit: an activity can go stale before it expires,
 * and nothing stays in the capsule longer than eight hours.
 */
object IslandExpiry {
    const val MAX_MS = 8L * 60 * 60 * 1000

    /** When the slot must disappear: the activity's own end, capped at eight hours. */
    fun expiresAt(event: IslandEvent): Long = minOf(event.endsAt ?: Long.MAX_VALUE, event.createdAt + MAX_MS)

    /** True once the data is outdated but the activity is still running (the capsule dims). */
    fun isStale(now: Long, event: IslandEvent): Boolean = event.staleAt?.let { now >= it } ?: false

    fun isExpired(now: Long, event: IslandEvent): Boolean = now >= expiresAt(event)

    fun prune(now: Long, events: List<IslandEvent>): List<IslandEvent> = events.filterNot { isExpired(now, it) }
}
