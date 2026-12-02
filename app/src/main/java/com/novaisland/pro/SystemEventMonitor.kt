package com.novaisland.pro

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import com.novaisland.pro.data.SystemEvent

/**
 * Turns device broadcasts into capsule events: charging, low battery, headphones, USB, unlock.
 * Registration lives and dies with the accessibility service, and nothing is stored.
 */
class SystemEventMonitor(
    private val context: Context,
    private val enabled: () -> Boolean,
    private val styles: () -> Map<String, String> = { emptyMap() },
    private val emit: (IslandEvent) -> Unit
) {
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!enabled()) return
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED ->
                    emit(SystemEvent.CHARGING_STARTED.toEvent(batteryPercent(), styles()))
                Intent.ACTION_POWER_DISCONNECTED ->
                    emit(SystemEvent.CHARGING_STOPPED.toEvent(styles = styles()))
                Intent.ACTION_BATTERY_LOW ->
                    emit(SystemEvent.BATTERY_LOW.toEvent(batteryPercent(), styles()))
                AudioManager.ACTION_HEADSET_PLUG -> {
                    val plugged = intent.getIntExtra("state", 0) == 1
                    val event = if (plugged) SystemEvent.HEADPHONES_CONNECTED else SystemEvent.HEADPHONES_DISCONNECTED
                    emit(event.toEvent(intent.getStringExtra("name").orEmpty(), styles()))
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED ->
                    emit(SystemEvent.USB_CONNECTED.toEvent(styles = styles()))
                UsbManager.ACTION_USB_DEVICE_DETACHED ->
                    emit(SystemEvent.USB_DISCONNECTED.toEvent(styles = styles()))
                Intent.ACTION_USER_PRESENT ->
                    emit(SystemEvent.DEVICE_UNLOCKED.toEvent(styles = styles()))
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        registered = true
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    private fun batteryPercent(): String {
        val status = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return ""
        val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return ""
        return "${level * 100 / scale}%"
    }
}
