package com.novaisland.pro.data

/**
 * Picks the body a notification really wants to show: a big text when the app provides one, the
 * last line of an inbox conversation, and only then the short ticker text.
 */
object NotificationText {
    fun body(
        text: CharSequence?,
        bigText: CharSequence?,
        lines: List<CharSequence>?
    ): String {
        bigText?.toString()?.takeIf { it.isNotBlank() }?.let { return it }
        lines?.lastOrNull()?.toString()?.takeIf { it.isNotBlank() }?.let { return it }
        return text?.toString().orEmpty()
    }
}
