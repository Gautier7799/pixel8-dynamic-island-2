package com.novaisland.pro.data

import android.app.Notification
import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationClassifierTest {

    @Test
    fun aQuietChannelIsSilent() {
        assertTrue(NotificationClassifier.isSilent(NotificationManager.IMPORTANCE_LOW))
        assertTrue(NotificationClassifier.isSilent(NotificationManager.IMPORTANCE_MIN))
    }

    @Test
    fun aNormalOrLoudChannelIsNotSilent() {
        assertFalse(NotificationClassifier.isSilent(NotificationManager.IMPORTANCE_DEFAULT))
        assertFalse(NotificationClassifier.isSilent(NotificationManager.IMPORTANCE_HIGH))
    }

    @Test
    fun ambientNotificationsAreSilent() {
        assertTrue(NotificationClassifier.isSilent(NotificationManager.IMPORTANCE_HIGH, isAmbient = true))
    }

    @Test
    fun priorityIsTheFallbackWhenTheRankingIsMissing() {
        assertTrue(NotificationClassifier.isSilent(null, priority = Notification.PRIORITY_LOW))
        assertFalse(NotificationClassifier.isSilent(null, priority = Notification.PRIORITY_DEFAULT))
        assertFalse(
            NotificationClassifier.isSilent(
                NotificationManager.IMPORTANCE_UNSPECIFIED,
                priority = Notification.PRIORITY_HIGH
            )
        )
    }

    @Test
    fun progressBecomesAPercentage() {
        assertEquals(45, NotificationClassifier.progressPercent(45, 100, false)!!)
        assertEquals(50, NotificationClassifier.progressPercent(1, 2, false)!!)
    }

    @Test
    fun anIndeterminateOrBrokenProgressIsIgnored() {
        assertNull(NotificationClassifier.progressPercent(10, 100, indeterminate = true))
        assertNull(NotificationClassifier.progressPercent(10, 0, indeterminate = false))
        assertNull(NotificationClassifier.progressPercent(-1, 100, indeterminate = false))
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
