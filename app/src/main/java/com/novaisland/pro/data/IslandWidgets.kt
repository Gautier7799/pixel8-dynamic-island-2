package com.novaisland.pro.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Reads the live values for the idle widgets and formats them. */
object IslandWidgets {
    private const val UNREAD_WINDOW_MS = 12 * 60 * 60 * 1000L

    fun enabled(settings: IslandSettings): List<IslandWidget> =
        IslandWidget.values().filter { it.key in settings.widgets }

    fun values(context: Context, prefs: SharedPreferences): Map<IslandWidget, String> {
        val battery = battery(context)
        val now = Date()
        val locale = Locale.getDefault()
        val use24h = DateFormat.is24HourFormat(context)
        val unread = NotificationLog.read(prefs).count {
            it.timestamp > System.currentTimeMillis() - UNREAD_WINDOW_MS
        }
        val network = network(context)

        return mapOf(
            IslandWidget.BATTERY to WidgetFormat.battery(battery.first, battery.second),
            IslandWidget.CLOCK to WidgetFormat.clock(
                SimpleDateFormat("H", locale).format(now).toIntOrNull() ?: 0,
                SimpleDateFormat("m", locale).format(now).toIntOrNull() ?: 0,
                use24h
            ),
            IslandWidget.DATE to WidgetFormat.date(
                SimpleDateFormat("EEE", locale).format(now),
                SimpleDateFormat("d", locale).format(now).toIntOrNull() ?: 0,
                SimpleDateFormat("MMM", locale).format(now)
            ),
            IslandWidget.UNREAD to WidgetFormat.unread(unread),
            IslandWidget.NETWORK to WidgetFormat.network(network.first, network.second)
        )
    }

    private fun battery(context: Context): Pair<Int, Boolean> {
        val status = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return -1 to false
        val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val state = status.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val charging = state == BatteryManager.BATTERY_STATUS_CHARGING ||
            state == BatteryManager.BATTERY_STATUS_FULL
        return percent to charging
    }

    private fun network(context: Context): Pair<Boolean, Boolean> {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false to false
        val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false to false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) to
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }
}
