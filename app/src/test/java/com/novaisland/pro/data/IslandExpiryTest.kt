package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandExpiryTest {

    private val t0 = 1_700_000_000_000L

    private fun event(createdAt: Long = t0, staleAt: Long? = null, endsAt: Long? = null) =
        IslandEvent(type = "MSG", createdAt = createdAt, staleAt = staleAt, endsAt = endsAt)

    @Test
    fun dataGoesStaleBeforeItExpires() {
        val event = event(staleAt = t0 + 1_000)

        assertFalse(IslandExpiry.isStale(t0 + 999, event))
        assertTrue(IslandExpiry.isStale(t0 + 1_000, event))
        assertFalse(IslandExpiry.isExpired(t0 + 1_000, event))
    }

    @Test
    fun anActivityNeverOutlivesEightHours() {
        val event = event()

        assertFalse(IslandExpiry.isExpired(t0 + IslandExpiry.MAX_MS - 1, event))
        assertTrue(IslandExpiry.isExpired(t0 + IslandExpiry.MAX_MS, event))
    }

    @Test
    fun anExplicitEndRetiresTheSlot() {
        val event = event(endsAt = t0 + 5_000)

        assertTrue(IslandExpiry.isExpired(t0 + 5_000, event))
    }

    @Test
    fun theCapWinsOverALateEnd() {
        val event = event(endsAt = t0 + IslandExpiry.MAX_MS * 2)

        assertEquals(t0 + IslandExpiry.MAX_MS, IslandExpiry.expiresAt(event))
    }

    @Test
    fun pruningKeepsLiveActivitiesInOrder() {
        val live = event()
        val dead = event(endsAt = t0)

        assertEquals(listOf(live), IslandExpiry.prune(t0 + 1, listOf(live, dead)))
    }
}
