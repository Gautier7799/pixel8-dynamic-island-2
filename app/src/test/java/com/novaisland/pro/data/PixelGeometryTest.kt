package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PixelGeometryTest {

    @Test
    fun expandedContentKeepsTwentyFourDpOnEachSide() {
        assertEquals(363, PixelGeometry.maxContentWidthDp(411))
    }

    @Test
    fun safeContentWidthNeverBecomesNegative() {
        assertEquals(0, PixelGeometry.maxContentWidthDp(40))
    }

    @Test
    fun invalidScreenWidthProducesZeroSafeWidth() {
        assertEquals(0, PixelGeometry.maxContentWidthDp(0))
        assertEquals(0, PixelGeometry.maxContentWidthDp(-1))
    }

    @Test
    fun zeroInsetPreservesTheFullScreenWidth() {
        assertEquals(411, PixelGeometry.maxContentWidthDp(411, 0))
    }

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
    fun capsuleHeightIsCentredOnTheCameraHole() {
        val geometry = PixelGeometry.fromCutout(
            left = 511,
            top = 26,
            right = 569,
            bottom = 84,
            screenWidthPx = 1080,
            density = density,
            capsuleHeightDp = 37f
        )

        assertEquals(0, geometry.xDp)
        assertEquals(2, geometry.yDp)
    }

    @Test
    fun capsuleTopIsClampedToTheDisplayBoundary() {
        val geometry = PixelGeometry.fromCutout(
            left = 511,
            top = 0,
            right = 569,
            bottom = 30,
            screenWidthPx = 1080,
            density = 2.5f,
            capsuleHeightDp = 37f
        )

        assertEquals(0, geometry.yDp)
    }

    @Test
    fun invalidDensityProducesNoOffset() {
        assertEquals(
            IslandGeometry(0, 0),
            PixelGeometry.fromCutout(511, 0, 569, 58, 1080, 0f, 37f)
        )
    }

    @Test
    fun aMissingCutoutProducesNoOffset() {
        assertEquals(IslandGeometry(0, 0), PixelGeometry.fromCutout(0, 0, 0, 0, 1080, density))
        assertEquals(IslandGeometry(0, 0), PixelGeometry.fromCutout(10, 0, 5, 5, 1080, density))
    }
}
