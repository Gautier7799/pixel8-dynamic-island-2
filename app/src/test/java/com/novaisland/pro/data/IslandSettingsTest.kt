package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandSettingsTest {

    @Test
    fun anUntouchedInstallMovesToTheReferencePill() {
        assertEquals(CapsuleStyle.IPHONE, IslandSettingsStore.migrateStyle(null, false))
        assertEquals(CapsuleStyle.IPHONE, IslandSettingsStore.migrateStyle(CapsuleStyle.AUTO, false))
    }

    @Test
    fun anExplicitChoiceIsNeverOverwritten() {
        assertEquals(CapsuleStyle.LARGE, IslandSettingsStore.migrateStyle(CapsuleStyle.LARGE, false))
        assertEquals(CapsuleStyle.CUSTOM, IslandSettingsStore.migrateStyle(CapsuleStyle.CUSTOM, false))
        assertEquals(CapsuleStyle.AUTO, IslandSettingsStore.migrateStyle(CapsuleStyle.AUTO, true))
    }

    @Test
    fun aFreshInstallStartsOnTheReferencePill() {
        assertEquals(CapsuleStyle.IPHONE, IslandSettingsStore.migrateStyle(null, true))
    }
}
