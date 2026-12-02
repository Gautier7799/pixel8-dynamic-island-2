package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandQueueTest {

    private fun message(key: String, text: String) =
        IslandEvent(type = "MSG", title = "Titre", text = text, appLabel = "App", notificationKey = key)

    @Test
    fun anUpdatedNotificationReplacesItsOwnSlot() {
        val merged = IslandQueue.merge(listOf(message("k1", "v1")), message("k1", "v2"))

        assertEquals(1, merged.size)
        assertEquals("v2", merged[0].text)
    }

    @Test
    fun theNewestMessageIsTheOneOnScreen() {
        val merged = IslandQueue.merge(listOf(message("k1", "ancien")), message("k2", "nouveau"))

        assertEquals(listOf("nouveau", "ancien"), merged.map { it.text })
    }

    @Test
    fun aHigherRelevanceScoreWinsWithinTheSameRank() {
        val quiet = message("k1", "bruit").copy(relevance = 10f)
        val important = message("k2", "important").copy(relevance = 90f)

        val merged = IslandQueue.merge(listOf(quiet), important)

        assertEquals("important", merged.first().text)
    }

    @Test
    fun relevanceNeverBeatsTheRankOfACall() {
        val message = message("k1", "bavard").copy(relevance = 100f)
        val call = IslandEvent(type = "CALL", title = "Appel", appLabel = "Téléphone", notificationKey = "k2", isCall = true)

        assertEquals("CALL", IslandQueue.merge(listOf(message), call).first().type)
    }

    @Test
    fun aCallStaysInFrontOfMessages() {
        val call = IslandEvent(type = "CALL", title = "Appel", appLabel = "Téléphone", notificationKey = "k2", isCall = true)

        val merged = IslandQueue.merge(listOf(message("k1", "message")), call)

        assertEquals("CALL", merged[0].type)
    }

    @Test
    fun onlyTheThreeNewestActivitiesAreKept() {
        var queue = emptyList<IslandEvent>()
        (1..5).forEach { queue = IslandQueue.merge(queue, message("k$it", "m$it")) }

        assertEquals(IslandQueue.MAX, queue.size)
        assertEquals(listOf("m5", "m4", "m3"), queue.map { it.text })
    }

    @Test
    fun anImmediateDismissalFreesTheSlot() {
        val event = message("k1", "v1").copy(dismissal = DismissalPolicy.IMMEDIATE)

        assertEquals(0, IslandQueue.end(listOf(event), "k1", 1_000L).size)
    }

    @Test
    fun anAfterDismissalKeepsTheSlotForItsGrace() {
        val event = message("k1", "v1").copy(dismissal = DismissalPolicy.AFTER)

        val ended = IslandQueue.end(listOf(event), "k1", 1_000L)

        assertEquals(1, ended.size)
        assertEquals(1_000L + IslandQueue.AFTER_GRACE_MS, ended[0].endsAt)
    }

    @Test
    fun endingAnotherKeyLeavesTheQueueAlone() {
        val event = message("k1", "v1").copy(dismissal = DismissalPolicy.IMMEDIATE)

        assertEquals(listOf(event), IslandQueue.end(listOf(event), "k2", 1_000L))
    }

    @Test
    fun aRestoredQueueDropsWhatExpiredMeanwhile() {
        val live = message("k1", "v1").copy(createdAt = 5_000L)
        val dead = message("k2", "v2").copy(endsAt = 0L)

        assertEquals(listOf(live), IslandQueue.restore(listOf(live, dead), 5_000L))
    }

    @Test
    fun repeatingTheSameLabTestDoesNotStackCopies() {
        val labEvent = IslandEvent(type = "MSG", title = "Message", text = "Salut", appLabel = "Message")

        val merged = IslandQueue.merge(listOf(labEvent), labEvent)

        assertEquals(1, merged.size)
    }
}
