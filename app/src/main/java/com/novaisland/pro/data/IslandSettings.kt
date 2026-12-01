package com.novaisland.pro.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Everything the overlay needs to draw itself. Values are stored in one SharedPreferences file so
 * the service can react to changes while it is running.
 */
data class IslandSettings(
    val widthDp: Int = 126,
    val heightDp: Int = 37,
    val posXDp: Int = 0,
    val posYDp: Int = 12,
    val cornerDp: Int = 18,
    val opacity: Float = 1f,
    val dynamicColor: Boolean = true,
    val privacyMode: Boolean = false,
    val autoExpand: Boolean = true,
    val hideOnLockScreen: Boolean = true,
    val swipeUpToDismiss: Boolean = true,
    val swipeDownToExpand: Boolean = true,
    val collapseSeconds: Int = 6,
    val showAppIcon: Boolean = true
) {
    companion object {
        const val FILE = "nova_prefs"

        const val KEY_WIDTH = "width"
        const val KEY_HEIGHT = "height"
        const val KEY_POS_X = "pos_x"
        const val KEY_POS_Y = "pos_y"
        const val KEY_CORNER = "corner"
        const val KEY_OPACITY = "opacity"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_PRIVACY = "privacy_mode"
        const val KEY_AUTO_EXPAND = "auto_expand"
        const val KEY_HIDE_LOCK = "hide_on_lock"
        const val KEY_SWIPE_UP = "swipe_up_dismiss"
        const val KEY_SWIPE_DOWN = "swipe_down_expand"
        const val KEY_COLLAPSE_SECONDS = "collapse_seconds"
        const val KEY_SHOW_ICON = "show_app_icon"
    }
}

object IslandSettingsStore {
    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(IslandSettings.FILE, Context.MODE_PRIVATE)

    fun load(prefs: SharedPreferences): IslandSettings = IslandSettings(
        widthDp = prefs.getInt(IslandSettings.KEY_WIDTH, 126),
        heightDp = prefs.getInt(IslandSettings.KEY_HEIGHT, 37),
        posXDp = prefs.getInt(IslandSettings.KEY_POS_X, 0),
        posYDp = prefs.getInt(IslandSettings.KEY_POS_Y, 12),
        cornerDp = prefs.getInt(IslandSettings.KEY_CORNER, 18),
        opacity = prefs.getFloat(IslandSettings.KEY_OPACITY, 1f),
        dynamicColor = prefs.getBoolean(IslandSettings.KEY_DYNAMIC_COLOR, true),
        privacyMode = prefs.getBoolean(IslandSettings.KEY_PRIVACY, false),
        autoExpand = prefs.getBoolean(IslandSettings.KEY_AUTO_EXPAND, true),
        hideOnLockScreen = prefs.getBoolean(IslandSettings.KEY_HIDE_LOCK, true),
        swipeUpToDismiss = prefs.getBoolean(IslandSettings.KEY_SWIPE_UP, true),
        swipeDownToExpand = prefs.getBoolean(IslandSettings.KEY_SWIPE_DOWN, true),
        collapseSeconds = prefs.getInt(IslandSettings.KEY_COLLAPSE_SECONDS, 6),
        showAppIcon = prefs.getBoolean(IslandSettings.KEY_SHOW_ICON, true)
    )

    fun save(prefs: SharedPreferences, settings: IslandSettings) = prefs.edit {
        putInt(IslandSettings.KEY_WIDTH, settings.widthDp)
        putInt(IslandSettings.KEY_HEIGHT, settings.heightDp)
        putInt(IslandSettings.KEY_POS_X, settings.posXDp)
        putInt(IslandSettings.KEY_POS_Y, settings.posYDp)
        putInt(IslandSettings.KEY_CORNER, settings.cornerDp)
        putFloat(IslandSettings.KEY_OPACITY, settings.opacity)
        putBoolean(IslandSettings.KEY_DYNAMIC_COLOR, settings.dynamicColor)
        putBoolean(IslandSettings.KEY_PRIVACY, settings.privacyMode)
        putBoolean(IslandSettings.KEY_AUTO_EXPAND, settings.autoExpand)
        putBoolean(IslandSettings.KEY_HIDE_LOCK, settings.hideOnLockScreen)
        putBoolean(IslandSettings.KEY_SWIPE_UP, settings.swipeUpToDismiss)
        putBoolean(IslandSettings.KEY_SWIPE_DOWN, settings.swipeDownToExpand)
        putInt(IslandSettings.KEY_COLLAPSE_SECONDS, settings.collapseSeconds)
        putBoolean(IslandSettings.KEY_SHOW_ICON, settings.showAppIcon)
    }
}
