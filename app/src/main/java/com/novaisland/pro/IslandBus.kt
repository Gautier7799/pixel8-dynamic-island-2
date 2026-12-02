package com.novaisland.pro

import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArrayList

/**
 * In-process delivery for island events.
 *
 * The notification listener, the simulation lab and the tile all run in the same process as the
 * overlay, so a direct call is both cheaper than a broadcast (no PendingIntent/Bitmap round-trip
 * through the parcel) and immune to the export rules that govern runtime receivers.
 * Delivery is always re-posted to the main thread, which is where the overlay state lives.
 */
object IslandBus {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val eventListeners = CopyOnWriteArrayList<(IslandEvent) -> Unit>()
    private val clearListeners = CopyOnWriteArrayList<() -> Unit>()
    private val cancelListeners = CopyOnWriteArrayList<(String) -> Unit>()

    /** True while the overlay service is attached, i.e. while posted events can be shown. */
    val isConnected: Boolean
        get() = eventListeners.isNotEmpty()

    fun onEvent(listener: (IslandEvent) -> Unit) {
        eventListeners.addIfAbsent(listener)
    }

    fun offEvent(listener: (IslandEvent) -> Unit) {
        eventListeners.remove(listener)
    }

    fun post(event: IslandEvent) = onMain { eventListeners.forEach { runCatching { it(event) } } }

    fun onClear(listener: () -> Unit) {
        clearListeners.addIfAbsent(listener)
    }

    fun offClear(listener: () -> Unit) {
        clearListeners.remove(listener)
    }

    fun clear() = onMain { clearListeners.forEach { runCatching { it() } } }

    fun onCancel(listener: (String) -> Unit) {
        cancelListeners.addIfAbsent(listener)
    }

    fun offCancel(listener: (String) -> Unit) {
        cancelListeners.remove(listener)
    }

    fun cancel(key: String) = onMain { cancelListeners.forEach { runCatching { it(key) } } }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }
}
