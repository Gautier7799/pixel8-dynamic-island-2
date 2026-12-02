package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandPriorityTest {

    @Test
    fun callOutranksEveryOtherActivity() {
        val ranks = listOf(
            IslandPriority.rank("MSG"),
            IslandPriority.rank("MUSIC"),
            IslandPriority.rank("NAV"),
            IslandPriority.rank("MSG", isTimer = true),
            IslandPriority.rank("CALL")
        )
        assertEquals(IslandPriority.CALL, ranks.max())
    }

    @Test
    fun timerOutranksNavigationAndMedia() {
        val timer = IslandPriority.rank("MSG", isTimer = true)
        assertEquals(true, timer > IslandPriority.rank("NAV"))
        assertEquals(true, timer > IslandPriority.rank("MUSIC"))
    }

    @Test
    fun downloadOutranksPlainMessage() {
        val download = IslandPriority.rank("MSG", hasProgress = true)
        assertEquals(true, download > IslandPriority.rank("MSG"))
        assertEquals(IslandPriority.DOWNLOAD, download)
    }

    @Test
    fun plainMessageIsLast() {
        val all = listOf(
            IslandPriority.rank("CALL"),
            IslandPriority.rank("NAV"),
            IslandPriority.rank("MUSIC"),
            IslandPriority.rank("MSG")
        )
        assertEquals(IslandPriority.MESSAGE, all.min())
    }

    @Test
    fun sortingKeepsTheOrderItWasGivenInsideARank() {
        data class Item(val id: String, val rank: Int)

        val queued = listOf(
            Item("new-msg", IslandPriority.MESSAGE),
            Item("call", IslandPriority.CALL),
            Item("old-msg", IslandPriority.MESSAGE)
        )
        val sorted = IslandPriority.sort(queued) { it.rank }
        assertEquals(listOf("call", "new-msg", "old-msg"), sorted.map { it.id })
    }

    @Test
    fun onlyThreeActivitiesAreKept() {
        val kept = IslandPriority.keepTop(listOf(0, 5, 2, 3, 4), max = 3)
        assertEquals(listOf(5, 4, 3), kept)
    }
}
