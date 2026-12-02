package com.novaisland.pro.data

/**
 * Per-event icon and colour overrides, stored as one compact string (`CHARGING_STARTED=⚡|#34C759`)
 * next to the other settings so there is no extra preferences file.
 */
object EventStyles {
    private const val SEPARATOR = '|'

    fun parse(raw: String): Map<String, String> = raw.split(';')
        .mapNotNull { entry ->
            val key = entry.substringBefore('=', "").trim()
            val value = entry.substringAfter('=', "").trim()
            if (key.isEmpty() || value.indexOf(SEPARATOR) <= 0) null else key to value
        }
        .toMap()

    fun format(styles: Map<String, String>): String = styles
        .filterKeys { it.isNotBlank() }
        .filterValues { it.indexOf(SEPARATOR) > 0 }
        .entries
        .joinToString(";") { "${it.key}=${it.value}" }

    fun icon(styles: Map<String, String>, key: String, fallback: String): String =
        styles[key]?.substringBefore(SEPARATOR)?.takeIf { it.isNotBlank() } ?: fallback

    fun color(styles: Map<String, String>, key: String, fallback: String): String =
        styles[key]?.substringAfter(SEPARATOR, "")
            ?.takeIf { it.startsWith("#") && it.length >= 7 }
            ?: fallback
}
