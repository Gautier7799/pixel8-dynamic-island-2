package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PixelGeometryTest {

    private val density = 2.625f // Pixel 8, 1080 x 2400

    @Test
    fun aCentredPunchHoleNeedsNoHorizontalOffset() {
        val geometry = PixelGeometry.fromCutout(511, 0, 569, 58, 1080, density)

        assertEquals(0, geometry.xDp)
        assertEquals(0, geometry.yDp)
        assertEquals(22 + PixelGeometry.MARGIN_DP * 2, geometry.widthDp)
        assertEquals(22 + PixelGeometry.MARGIN_DP * 2, geometry.heightDp)
    }

    @Test
    fun anOffsetHoleMovesThePillTowardsIt() {
        val geometry = PixelGeometry.fromCutout(0, 0, 58, 58, 1080, density)

        assertEquals(-194, geometry.xDp)
    }

    @Test
    fun aHoleBelowTheTopEdgePushesThePillDown() {
        val geometry = PixelGeometry.fromCutout(511, 26, 569, 84, 1080, density)

        assertEquals(9 - PixelGeometry.MARGIN_DP, geometry.yDp)
    }

    @Test
    fun aHoleOnTheTopEdgeNeverLeavesTheScreen() {
        assertEquals(0, PixelGeometry.fromCutout(511, 0, 569, 58, 1080, density).yDp)
    }

    @Test
    fun aMissingCutoutProducesNothing() {
        assertEquals(IslandGeometry(0, 0, 0, 0), PixelGeometry.fromCutout(0, 0, 0, 0, 1080, density))
        assertEquals(IslandGeometry(0, 0, 0, 0), PixelGeometry.fromCutout(10, 0, 5, 5, 1080, density))
    }
}
