package com.novaisland.pro

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.edit
import com.novaisland.pro.data.IslandSettings
import com.novaisland.pro.data.IslandSettingsStore

/** Quick Settings tile that turns the island on or off without opening the app. */
class IslandTileService : TileService() {

    override fun onStartListening() = refreshTile()

    override fun onClick() {
        val prefs = IslandSettingsStore.prefs(this)
        val enabled = !prefs.getBoolean(IslandSettings.KEY_ENABLED, true)
        prefs.edit { putBoolean(IslandSettings.KEY_ENABLED, enabled) }
        refreshTile()
        sendBroadcast(Intent("com.novaisland.pro.REFRESH").setPackage(packageName))
    }

    private fun refreshTile() {
        val enabled = IslandSettingsStore.prefs(this).getBoolean(IslandSettings.KEY_ENABLED, true)
        qsTile?.apply {
            state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "NOVA Island"
            updateTile()
        }
    }
}
