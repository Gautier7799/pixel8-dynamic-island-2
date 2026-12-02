package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class EventDurationsTest {

    private val settings = IslandSettings(collapseSeconds = 5, durations = mapOf("MSG" to 9, "TIMER" to 12))

    @Test
    fun aTunedTypeKeepsItsOwnDelay() {
        assertEquals(9, EventDurations.secondsFor(settings, IslandEvent(type = "MSG", title = "Salut")))
    }

    @Test
    fun anUntunedTypeFollowsTheGlobalDelay() {
        assertEquals(5, EventDurations.secondsFor(settings, IslandEvent(type = "MUSIC", title = "Titre")))
    }

    @Test
    fun aCountdownUsesTheTimerDelayWhateverItsType() {
        val event = IslandEvent(type = "MSG", title = "Minuteur", timerEnd = 1L)
        assertEquals("TIMER", EventDurations.typeOf(event))
        assertEquals(12, EventDurations.secondsFor(settings, event))
    }

    @Test
    fun durationsSurviveThePreferenceString() {
        val stored = mapOf("MSG" to 5, "CALL" to 0, "NAV" to 8)

        assertEquals(mapOf("MSG" to 5, "NAV" to 8), EventDurations.parse(EventDurations.format(stored)))
    }

    @Test
    fun aBrokenPreferenceStringKeepsTheValidEntries() {
        assertEquals(mapOf("MSG" to 3), EventDurations.parse("MSG=3;oops;=7;NAV=x"))
        assertEquals(emptyMap<String, Int>(), EventDurations.parse(""))
    }
}
