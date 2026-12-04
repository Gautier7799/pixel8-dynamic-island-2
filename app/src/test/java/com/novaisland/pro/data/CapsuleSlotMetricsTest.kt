package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsuleSlotMetricsTest {
    @Test
    fun pixel8UsesTheSpaceBetweenStatusBarClusters() {
        val width = CapsuleSlotMetrics.barWidthDp(CapsuleStyle.AUTO, 126, 412, 22)
        assertEquals(324, width)
        val slots = CapsuleSlotMetrics.slots(width, 22)
        assertEquals(206, slots.leadingWidthDp)
        assertEquals(80, slots.trailingWidthDp)
        assertEquals(SlotContent.ICON_AND_TITLE, slots.leading)
        assertEquals(SlotContent.VALUE, slots.trailing)
    }

    @Test
    fun narrowDisplayDropsTitleBeforeClippingTheCameraGap() {
        val width = CapsuleSlotMetrics.barWidthDp(CapsuleStyle.AUTO, 126, 260, 22)
        assertEquals(172, width)
        val slots = CapsuleSlotMetrics.slots(width, 22)
        assertEquals(97, slots.leadingWidthDp)
        assertEquals(37, slots.trailingWidthDp)
        assertEquals(SlotContent.ICON_ONLY, slots.leading)
        assertEquals(SlotContent.VALUE, slots.trailing)
    }

    @Test
    fun trailingSlotReturnsItsSpaceWhenValueCannotFit() {
        val slots = CapsuleSlotMetrics.slots(barWidthDp = 82, cutoutWidthDp = 22)
        assertEquals(44, slots.leadingWidthDp)
        assertEquals(0, slots.trailingWidthDp)
        assertEquals(SlotContent.ICON_ONLY, slots.leading)
        assertEquals(SlotContent.NONE, slots.trailing)
    }

    @Test
    fun barNeverExceedsTheScreenSafeMaximum() {
        val width = CapsuleSlotMetrics.barWidthDp(CapsuleStyle.AUTO, 126, 150, 22)
        assertEquals(90, width)
        assertTrue(width <= 150 - CapsuleSlotMetrics.SCREEN_MARGIN_DP)
    }

    @Test
    fun invalidScreenAndNegativeInputsStaySafe() {
        assertEquals(0, CapsuleSlotMetrics.barWidthDp(CapsuleStyle.AUTO, 126, 0, 22))
        val slots = CapsuleSlotMetrics.slots(-10, -4, -2)
        assertEquals(0, slots.leadingWidthDp)
        assertEquals(0, slots.trailingWidthDp)
        assertEquals(SlotContent.NONE, slots.leading)
        assertEquals(SlotContent.NONE, slots.trailing)
    }
}
