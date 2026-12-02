package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsuleSpecTest {

    private val pixel8 = CapsuleSpecMapper.metrics(CapsuleStyle.AUTO, cutoutDp = 22, 0, 0, 412)

    @Test
    fun theBarSpansFromTheLteIconToTheClock() {
        assertEquals(
            412 - CapsuleSpecMapper.CLOCK_RESERVE_DP - CapsuleSpecMapper.LTE_RESERVE_DP,
            pixel8.barWidthDp
        )
        assertEquals(324, pixel8.barWidthDp)
        assertEquals(30, pixel8.barHeightDp)
        assertEquals(151, pixel8.besideHoleDp)
        assertTrue(pixel8.compactFits)
    }

    @Test
    fun theCardIsTallEnoughForItsActionRow() {
        // The answer, media and message buttons sit at the bottom: the card may never shrink under
        // header + gap + body + actions + margins, or they are clipped.
        assertTrue(CapsuleSpecMapper.CARD_HEIGHT_DP >= CapsuleSpecMapper.CARD_MIN_CONTENT_DP)
        assertEquals(CapsuleSpecMapper.CARD_HEIGHT_DP, pixel8.cardHeightDp)
    }

    @Test
    fun bothSlotsOpenOnAPixel8() {
        val slots = CapsuleSpecMapper.slots(pixel8)

        assertEquals(151, slots.leadingWidthDp)
        assertEquals(151, slots.trailingWidthDp)
        assertEquals(SlotContent.ICON_AND_TITLE, slots.leading)
        assertEquals(SlotContent.VALUE, slots.trailing)
    }

    @Test
    fun aNarrowHalfKeepsTheIconAndDropsTheTitle() {
        // 260 dp: 172 dp bar, 75 dp on each side.
        val slots = CapsuleSpecMapper.slots(CapsuleSpecMapper.metrics(CapsuleStyle.AUTO, 22, 0, 0, 260))

        assertEquals(75, slots.leadingWidthDp)
        assertEquals(SlotContent.ICON_ONLY, slots.leading)
        assertEquals(SlotContent.VALUE, slots.trailing)
    }

    @Test
    fun aClosedTrailingSlotGivesItsWidthToTheLeadingOne() {
        // 100 dp: the bar is clamped to 76 dp, so each side has 27 dp and a value no longer fits.
        val metrics = CapsuleSpecMapper.metrics(CapsuleStyle.AUTO, 22, 0, 0, 100)
        val slots = CapsuleSpecMapper.slots(metrics)

        assertEquals(27, metrics.besideHoleDp)
        assertEquals(0, slots.trailingWidthDp)
        assertEquals(54, slots.leadingWidthDp)
        assertEquals(SlotContent.ICON_ONLY, slots.leading)
        assertEquals(SlotContent.NONE, slots.trailing)
    }

    @Test
    fun theRestingCapsuleIsABarAndNotADisc() {
        assertEquals(90, pixel8.idleWidthDp)
        assertEquals(30, pixel8.idleHeightDp)
        assertTrue(
            "the idle capsule must read as a bar",
            pixel8.idleWidthDp >= 3 * pixel8.idleHeightDp
        )
    }

    @Test
    fun theBarNeverGrowsWiderThanTheHoleNeeds() {
        // A narrow phone keeps room on both sides of the camera instead of covering the icons.
        val narrow = CapsuleSpecMapper.metrics(CapsuleStyle.AUTO, 22, 0, 0, 320)

        assertEquals(232, narrow.barWidthDp)
        assertEquals(105, narrow.besideHoleDp)
        assertTrue(
            narrow.barWidthDp <=
                320 - CapsuleSpecMapper.CLOCK_RESERVE_DP - CapsuleSpecMapper.LTE_RESERVE_DP
        )
    }

    @Test
    fun theCardNeverGrowsWiderThanTheScreen() {
        val narrow = CapsuleSpecMapper.metrics(CapsuleStyle.AUTO, 22, 0, 0, 320)

        assertEquals(296, narrow.cardWidthDp)
        assertEquals(176, narrow.cardHeightDp)
    }

    @Test
    fun aBarTooNarrowToSplitFallsBackToTheMinimalPresentation() {
        val tiny = CapsuleSpecMapper.metrics(CapsuleStyle.AUTO, 22, 0, 0, 150)

        assertFalse(tiny.compactFits)
        val spec = CapsuleSpecMapper.spec(CapsuleMoment.COMPACT, tiny)
        assertTrue(spec.minimalOnly)
        assertEquals(tiny.idleWidthDp, spec.widthDp)
    }

    @Test
    fun theCustomPresetKeepsTheUserSizes() {
        val custom = CapsuleSpecMapper.metrics(CapsuleStyle.CUSTOM, 22, 200, 50, 412)

        assertEquals(200, custom.idleWidthDp)
        assertEquals(50, custom.idleHeightDp)
        assertEquals(200, custom.barWidthDp)
        assertEquals(50, custom.barHeightDp)
    }

    @Test
    fun thePresetsKeepTheirHistoricSizes() {
        assertEquals(84, CapsuleSpecMapper.idleWidth(CapsuleStyle.COMPACT, 22, 0))
        assertEquals(26, CapsuleSpecMapper.idleHeight(CapsuleStyle.COMPACT, 22, 0))
        assertEquals(126, CapsuleSpecMapper.idleWidth(CapsuleStyle.IPHONE, 22, 0))
        assertEquals(37, CapsuleSpecMapper.idleHeight(CapsuleStyle.IPHONE, 22, 0))
        assertEquals(158, CapsuleSpecMapper.idleWidth(CapsuleStyle.LARGE, 22, 0))
        assertEquals(200, CapsuleSpecMapper.barWidth(CapsuleStyle.LARGE, 0, 412, 22))
    }

    @Test
    fun eachPresentationKeepsItsOwnMargins() {
        assertEquals(7, CapsuleSpecMapper.margins(CapsuleMoment.IDLE).horizontalDp)
        assertEquals(8, CapsuleSpecMapper.margins(CapsuleMoment.COMPACT).horizontalDp)
        assertEquals(16, CapsuleSpecMapper.margins(CapsuleMoment.EXPANDED).horizontalDp)
        assertEquals(16, CapsuleSpecMapper.margins(CapsuleMoment.EXPANDED).verticalDp)
    }

    @Test
    fun theExpandedCardIsReadTopDown() {
        val spec = CapsuleSpecMapper.spec(CapsuleMoment.EXPANDED, pixel8)

        assertEquals(371, spec.widthDp)
        assertEquals(176, spec.heightDp)
        assertEquals(
            listOf(RegionPosition.CENTER, RegionPosition.BOTTOM),
            spec.regions.map { it.position }
        )
        assertTrue(spec.regions[0].priority > spec.regions[1].priority)
        assertEquals(Placement.DEFAULT, spec.regions[0].placement)
    }
}
