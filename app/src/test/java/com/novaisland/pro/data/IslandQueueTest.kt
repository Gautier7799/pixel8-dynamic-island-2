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
    fun repeatingTheSameLabTestDoesNotStackCopies() {
        val labEvent = IslandEvent(type = "MSG", title = "Message", text = "Salut", appLabel = "Message")

        val merged = IslandQueue.merge(listOf(labEvent), labEvent)

        assertEquals(1, merged.size)
    }
}
