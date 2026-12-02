package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandSnapshotTest {

    private val t0 = 1_700_000_000_000L

    @Test
    fun aQueueSurvivesTheRoundTrip() {
        val events = listOf(
            IslandEvent(
                type = "MSG",
                title = "Titre | avec un tube",
                text = "ligne\nsuite \\ fin \u001F et \u001E",
                icon = "💬",
                colorStr = "#FF0000",
                appLabel = "App",
                notificationKey = "k1",
                packageName = "com.app",
                progress = 42,
                createdAt = t0,
                staleAt = t0 + 1_000,
                endsAt = t0 + 2_000,
                dismissal = DismissalPolicy.AFTER
            ),
            IslandEvent(type = "CALL", title = "Appel", appLabel = "Téléphone", isCall = true, createdAt = t0 + 5)
        )

        val restored = IslandSnapshot.decode(IslandSnapshot.encode(events))

        assertEquals(2, restored.size)
        assertEquals(events[0].title, restored[0].title)
        assertEquals(events[0].text, restored[0].text)
        assertEquals(events[0].notificationKey, restored[0].notificationKey)
        assertEquals(events[0].packageName, restored[0].packageName)
        assertEquals(42, restored[0].progress)
        assertEquals(t0 + 1_000, restored[0].staleAt)
        assertEquals(t0 + 2_000, restored[0].endsAt)
        assertEquals(DismissalPolicy.AFTER, restored[0].dismissal)
        assertEquals("CALL", restored[1].type)
        assertEquals(true, restored[1].isCall)
        assertNull(restored[1].progress)
    }

    @Test
    fun anEmptyOrCorruptSnapshotDecodesToNothing() {
        assertEquals(emptyList<IslandEvent>(), IslandSnapshot.decode(null))
        assertEquals(emptyList<IslandEvent>(), IslandSnapshot.decode(""))
        assertEquals(emptyList<IslandEvent>(), IslandSnapshot.decode("n'importe quoi"))
        assertEquals(emptyList<IslandEvent>(), IslandSnapshot.encode(emptyList()).let { IslandSnapshot.decode(it) })
    }
}
