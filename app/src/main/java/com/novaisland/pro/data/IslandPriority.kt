package com.novaisland.pro.data

/**
 * Rank of a live activity. Higher wins the capsule when several are queued: a call must never be
 * pushed out by a chat message, and a download must never cover navigation.
 */
object IslandPriority {
    const val CALL = 5
    const val TIMER = 4
    const val NAVIGATION = 3
    const val MEDIA = 2
    const val DOWNLOAD = 1
    const val MESSAGE = 0

    /** Everything at or above this rank deserves the glow when discrete mode is on. */
    const val IMPORTANT = NAVIGATION

    fun rank(type: String, isTimer: Boolean = false, hasProgress: Boolean = false): Int = when {
        type == "CALL" -> CALL
        isTimer -> TIMER
        type == "NAV" -> NAVIGATION
        type == "MUSIC" -> MEDIA
        hasProgress -> DOWNLOAD
        else -> MESSAGE
    }

    /**
     * Highest rank first, newest first inside the same rank. Callers append the incoming activity,
     * so reversing before the (stable) sort is what puts the latest one at the head of its group.
     */
    fun <T> sort(items: List<T>, rank: (T) -> Int): List<T> =
        items.asReversed().sortedByDescending(rank)

    fun keepTop(items: List<Int>, max: Int): List<Int> =
        items.sortedDescending().take(max)
}
