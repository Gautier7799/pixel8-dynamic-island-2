package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandWidgetTest {

    @Test
    fun theBatteryShowsTheChargeState() {
        assertEquals("82%", WidgetFormat.battery(82, charging = false))
        assertEquals("82% ⚡", WidgetFormat.battery(82, charging = true))
        assertEquals("", WidgetFormat.battery(-1, charging = false))
    }

    @Test
    fun theClockFollowsTheSystemSetting() {
        assertEquals("14:05", WidgetFormat.clock(14, 5, use24h = true))
        assertEquals("2:05 PM", WidgetFormat.clock(14, 5, use24h = false))
        assertEquals("12:00 AM", WidgetFormat.clock(0, 0, use24h = false))
        assertEquals("12:30 PM", WidgetFormat.clock(12, 30, use24h = false))
    }

    @Test
    fun theDateJoinsItsParts() {
        assertEquals("mar. 2 déc.", WidgetFormat.date("mar.", 2, "déc."))
        assertEquals("2 déc.", WidgetFormat.date("", 2, "déc."))
    }

    @Test
    fun unreadCountsStopAtNine() {
        assertEquals("", WidgetFormat.unread(0))
        assertEquals("3", WidgetFormat.unread(3))
        assertEquals("9+", WidgetFormat.unread(42))
    }

    @Test
    fun theNetworkPrefersWifi() {
        assertEquals("Wi-Fi", WidgetFormat.network(wifi = true, mobile = true))
        assertEquals("4G", WidgetFormat.network(wifi = false, mobile = true))
        assertEquals("", WidgetFormat.network(wifi = false, mobile = false))
    }

    @Test
    fun theEnabledKeysSurviveThePreferenceString() {
        assertEquals(listOf("BATTERY", "CLOCK"), IslandWidget.parse("BATTERY,CLOCK"))
        assertEquals(listOf("BATTERY", "CLOCK"), IslandWidget.parse(" BATTERY , CLOCK ,NOPE,BATTERY"))
        assertEquals("BATTERY,CLOCK", IslandWidget.format(listOf("CLOCK", "BATTERY", "CLOCK")))
        assertEquals(listOf<String>(), IslandWidget.parse(""))
    }
}
