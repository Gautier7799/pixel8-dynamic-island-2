package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SystemEventTest {

    @Test
    fun everyEventHasItsOwnIconAndLabel() {
        val events = SystemEvent.values().toList()

        assertEquals(events.size, events.map { it.icon }.distinct().size)
        assertEquals(events.size, events.map { it.label }.distinct().size)
    }

    @Test
    fun anEventBecomesASystemIslandEvent() {
        val event = SystemEvent.CHARGING_STARTED.toEvent("85 %")

        assertEquals("SYSTEM", event.type)
        assertEquals("En charge", event.title)
        assertEquals("85 %", event.text)
        assertEquals("Système", event.appLabel)
    }

    @Test
    fun aChargingStoppedEventNeedsNoText() {
        assertEquals("", SystemEvent.CHARGING_STOPPED.toEvent().text)
    }
}
