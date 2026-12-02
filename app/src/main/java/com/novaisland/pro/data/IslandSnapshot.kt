package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent

/**
 * Compact on-disk form of the capsule queue, so the island comes back after the process is killed
 * instead of emptying itself. PendingIntents, bitmaps and reply inputs cannot be serialised; a
 * restored slot is therefore display-only.
 */
object IslandSnapshot {
    private const val RECORD = '\u001E'
    private const val FIELD = '\u001F'
    private const val FIELDS = 16

    fun encode(events: List<IslandEvent>): String = events.joinToString(RECORD.toString()) { one(it) }

    fun decode(raw: String?): List<IslandEvent> {
        if (raw.isNullOrEmpty()) return emptyList()
        return raw.split(RECORD).mapNotNull { record ->
            runCatching { parse(record) }.getOrNull()
        }
    }

    private fun one(event: IslandEvent): String = listOf(
        escape(event.type),
        escape(event.title),
        escape(event.text),
        escape(event.icon),
        escape(event.colorStr),
        escape(event.appLabel),
        escape(event.notificationKey.orEmpty()),
        escape(event.packageName.orEmpty()),
        event.progress?.toString().orEmpty(),
        event.timerEnd?.toString().orEmpty(),
        event.callStart?.toString().orEmpty(),
        event.createdAt.toString(),
        event.staleAt?.toString().orEmpty(),
        event.endsAt?.toString().orEmpty(),
        event.dismissal.name,
        event.isCall.toString()
    ).joinToString(FIELD.toString())

    private fun parse(record: String): IslandEvent {
        val parts = record.split(FIELD)
        require(parts.size == FIELDS) { "corrupt record" }
        return IslandEvent(
            type = unescape(parts[0]),
            title = unescape(parts[1]),
            text = unescape(parts[2]),
            icon = unescape(parts[3]),
            colorStr = unescape(parts[4]),
            appLabel = unescape(parts[5]),
            notificationKey = unescape(parts[6]).ifEmpty { null },
            packageName = unescape(parts[7]).ifEmpty { null },
            progress = parts[8].toIntOrNull(),
            timerEnd = parts[9].toLongOrNull(),
            callStart = parts[10].toLongOrNull(),
            createdAt = parts[11].toLongOrNull() ?: System.currentTimeMillis(),
            staleAt = parts[12].toLongOrNull(),
            endsAt = parts[13].toLongOrNull(),
            dismissal = runCatching { DismissalPolicy.valueOf(parts[14]) }.getOrDefault(DismissalPolicy.DEFAULT),
            isCall = parts[15].toBoolean()
        )
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace(RECORD.toString(), "\\r")
        .replace(FIELD.toString(), "\\f")
        .replace("\n", "\\n")

    private fun unescape(value: String): String {
        val out = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    'r' -> out.append(RECORD)
                    'f' -> out.append(FIELD)
                    'n' -> out.append('\n')
                    else -> out.append(value[i + 1])
                }
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }
}
