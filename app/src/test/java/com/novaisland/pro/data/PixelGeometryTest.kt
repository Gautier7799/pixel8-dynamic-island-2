package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PixelGeometryTest {

    private val density = 2.625f // Pixel 8, 1080 x 2400

    @Test
    fun aCentredPunchHoleNeedsNoOffset() {
        val geometry = PixelGeometry.fromCutout(511, 0, 569, 58, 1080, density)

        assertEquals(IslandGeometry(0, 0), geometry)
    }

    @Test
    fun anOffsetHoleMovesTheCapsuleTowardsIt() {
        val geometry = PixelGeometry.fromCutout(0, 0, 58, 58, 1080, density)

        assertEquals(-194, geometry.xDp)
        assertEquals(0, geometry.yDp)
    }

    @Test
    fun aHoleBelowTheTopEdgePushesTheCapsuleDown() {
        assertEquals(9, PixelGeometry.fromCutout(511, 26, 569, 84, 1080, density).yDp)
    }

    @Test
    fun theCapsuleIsCentredOnTheHole() {
        // Hole 10..32 dp, capsule 30 dp: it starts 5 dp down so the camera keeps equal margins.
        assertEquals(5, PixelGeometry.fromCutout(511, 26, 569, 84, 1080, density, capsuleHeightDp = 30).yDp)
    }

    @Test
    fun aHoleOnTheTopEdgePinsTheCapsuleToZero() {
        // Pixel 8: covering the lens wins over any margin.
        assertEquals(0, PixelGeometry.fromCutout(511, 0, 569, 58, 1080, density, capsuleHeightDp = 30).yDp)
    }

    @Test
    fun aMissingCutoutProducesNoOffset() {
        assertEquals(IslandGeometry(0, 0), PixelGeometry.fromCutout(0, 0, 0, 0, 1080, density))
        assertEquals(IslandGeometry(0, 0), PixelGeometry.fromCutout(10, 0, 5, 5, 1080, density))
    }
}
