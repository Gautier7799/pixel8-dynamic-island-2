package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class EventStylesTest {

    private val styles = mapOf("CHARGING_STARTED" to "🔋|#0A84FF", "BATTERY_LOW" to "🔔|#FF453A")

    @Test
    fun anOverrideReplacesBothTheIconAndTheColour() {
        assertEquals("🔋", EventStyles.icon(styles, "CHARGING_STARTED", "⚡"))
        assertEquals("#0A84FF", EventStyles.color(styles, "CHARGING_STARTED", "#34C759"))
    }

    @Test
    fun anEventWithoutOverrideKeepsItsDefaults() {
        assertEquals("🎧", EventStyles.icon(styles, "HEADPHONES_CONNECTED", "🎧"))
        assertEquals("#5E5CE6", EventStyles.color(styles, "HEADPHONES_CONNECTED", "#5E5CE6"))
    }

    @Test
    fun theOverridesSurviveThePreferenceString() {
        assertEquals(styles, EventStyles.parse(EventStyles.format(styles)))
    }

    @Test
    fun aBrokenEntryIsIgnored() {
        assertEquals(mapOf("A" to "⚡|#FF0000"), EventStyles.parse("A=⚡|#FF0000;oops;=7;B=x"))
        assertEquals(emptyMap<String, String>(), EventStyles.parse(""))
    }

    @Test
    fun aMissingHalfFallsBackOnTheDefault() {
        val partial = mapOf("A" to "|#FF0000", "B" to "⚡|nope")

        assertEquals("⚡", EventStyles.icon(partial, "A", "⚡"))
        assertEquals("#FF0000", EventStyles.color(partial, "A", "#000000"))
        assertEquals("⚡", EventStyles.icon(partial, "B", "🔋"))
        assertEquals("#000000", EventStyles.color(partial, "B", "#000000"))
    }

    @Test
    fun theEventCarriesTheOverride() {
        val event = SystemEvent.CHARGING_STARTED.toEvent("85 %", styles)

        assertEquals("🔋", event.icon)
        assertEquals("#0A84FF", event.colorStr)
        assertEquals("En charge", event.title)
        assertEquals("85 %", event.text)
    }
}
