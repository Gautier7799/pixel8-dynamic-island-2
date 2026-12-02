package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CapsulePaintTest {

    @Test
    fun theGradientIsProportionalToTheOpacity() {
        assertEquals(0.45f, CapsulePaint.gradientEndAlpha(1f), 0.001f)
        assertEquals(0.225f, CapsulePaint.gradientEndAlpha(0.5f), 0.001f)
    }

    @Test
    fun theGradientNeverGoesPastOpaque() {
        assertEquals(1f, CapsulePaint.gradientEndAlpha(4f), 0.001f)
        assertEquals(0f, CapsulePaint.gradientEndAlpha(-1f), 0.001f)
    }

    @Test
    fun theOutlineAndShadowAreOffByDefault() {
        assertEquals(0.5f, CapsulePaint.outlineWidthDp(false), 0.001f)
        assertEquals(1.5f, CapsulePaint.outlineWidthDp(true), 0.001f)
        assertEquals(0f, CapsulePaint.shadowElevationDp(false), 0.001f)
        assertEquals(14f, CapsulePaint.shadowElevationDp(true), 0.001f)
    }
}
