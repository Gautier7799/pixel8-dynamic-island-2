package com.novaisland.pro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTextTest {

    @Test
    fun aBigTextReplacesTheShortTicker() {
        assertEquals(
            "Version longue du message",
            NotificationText.body("Version courte", "Version longue du message", null)
        )
    }

    @Test
    fun aConversationShowsItsLastLine() {
        assertEquals(
            "À tout à l'heure",
            NotificationText.body("2 nouveaux messages", null, listOf("Salut", "À tout à l'heure"))
        )
    }

    @Test
    fun thePlainTextIsTheFallback() {
        assertEquals("Coucou", NotificationText.body("Coucou", null, null))
        assertEquals("Coucou", NotificationText.body("Coucou", "  ", emptyList()))
    }

    @Test
    fun aTitleOnlyNotificationHasAnEmptyBody() {
        assertEquals("", NotificationText.body(null, null, null))
    }
}
