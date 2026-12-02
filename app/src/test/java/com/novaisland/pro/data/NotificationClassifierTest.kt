package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationClassifierTest {

    @Test
    fun progressStyleUsesItsFullSegmentLengthAsTheMaximum() {
        assertEquals(45, NotificationClassifier.progressPercent(450, 1000, false))
    }

    @Test
    fun progressIsClampedToTheVisibleRange() {
        assertEquals(100, NotificationClassifier.progressPercent(120, 100, false))
        assertEquals(0, NotificationClassifier.progressPercent(-1, 100, false) ?: 0)
    }

    @Test
    fun indeterminateProgressDoesNotInventAPercentage() {
        assertNull(NotificationClassifier.progressPercent(0, 100, true))
    }

    @Test
    fun missingMaximumDoesNotProduceAFalseProgressValue() {
        assertNull(NotificationClassifier.progressPercent(50, 0, false))
    }

    @Test
    fun progressStyleUsesItsFullSegmentLengthAsTheMaximum() {
        assertEquals(45, NotificationClassifier.progressPercent(450, 1000, false)!!)
    }

    @Test
    fun progressAboveItsMaximumIsClamped() {
        assertEquals(100, NotificationClassifier.progressPercent(120, 100, false)!!)
    }

    @Test
    fun indeterminateProgressDoesNotInventAPercentage() {
        assertNull(NotificationClassifier.progressPercent(0, 100, true))
    }
}
