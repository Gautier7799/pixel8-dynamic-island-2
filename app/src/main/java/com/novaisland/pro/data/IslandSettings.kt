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
    val posYDp: Int = 2,
    val cornerDp: Int = 18,
    val opacity: Float = 1f,
    val dynamicColor: Boolean = true,
    /** 0 keeps Material You; any other value is an explicit ARGB accent chosen in the swatches. */
    val accentColor: Int = 0,
    val privacyMode: Boolean = false,
    val autoExpand: Boolean = false,
    val hideOnLockScreen: Boolean = true,
    val swipeUpToDismiss: Boolean = true,
    val swipeDownToExpand: Boolean = true,
    val collapseSeconds: Int = 6,
    val showAppIcon: Boolean = true,
    val capsuleStyle: String = CapsuleStyle.AUTO,
    val glowEnabled: Boolean = true,
    val glowIntensity: Float = 0.65f,
    val discreteMode: Boolean = false,
    val showSecondActivity: Boolean = true,
    val tapOpensApp: Boolean = true,
    val enableReply: Boolean = true,
    val dismissCancelsNotification: Boolean = false,
    val enabled: Boolean = true,
    val lockActivity: Boolean = false,
    val systemIndicators: Boolean = false,
    val idleTapLocks: Boolean = false,
    val durations: Map<String, Int> = emptyMap(),
    val widgets: List<String> = emptyList(),
    val privacyDots: Boolean = false,
    val eventStyles: Map<String, String> = emptyMap(),
    val gradient: Boolean = false,
    val outline: Boolean = false,
    val shadow: Boolean = false,
    val autoAlign: Boolean = true,
    val hideInLandscape: Boolean = true,
    val silenceNotifications: Boolean = false,
    /** Off by default: blur behind a window that resizes every frame is expensive. */
    val blurBehind: Boolean = false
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
        const val KEY_ACCENT = "accent_color"
        const val KEY_PRIVACY = "privacy_mode"
        const val KEY_AUTO_EXPAND = "auto_expand"
        const val KEY_HIDE_LOCK = "hide_on_lock"
        const val KEY_SWIPE_UP = "swipe_up_dismiss"
        const val KEY_SWIPE_DOWN = "swipe_down_expand"
        const val KEY_COLLAPSE_SECONDS = "collapse_seconds"
        const val KEY_SHOW_ICON = "show_app_icon"
        const val KEY_CAPSULE_STYLE = "capsule_style"

        /** One-shot: installs that never picked a style move from the 90x30 pill to the 126x37 one. */
        const val KEY_STYLE_IPHONE = "style_iphone_default"
        const val KEY_GLOW_ENABLED = "glow_enabled"
        const val KEY_GLOW_INTENSITY = "glow_intensity"
        const val KEY_DISCRETE = "discrete_mode"
        const val KEY_SECOND_ACTIVITY = "show_second_activity"
        const val KEY_TAP_OPENS_APP = "tap_opens_app"
        const val KEY_ENABLE_REPLY = "enable_reply"
        const val KEY_DISMISS_CANCELS = "dismiss_cancels"
        const val KEY_ENABLED = "island_enabled"
        const val KEY_LOCK_ACTIVITY = "lock_activity"
        const val KEY_SYSTEM_INDICATORS = "system_indicators"
        const val KEY_IDLE_TAP_LOCKS = "idle_tap_locks"
        const val KEY_DURATIONS = "event_durations"
        const val KEY_WIDGETS = "idle_widgets"
        const val KEY_PRIVACY_DOTS = "privacy_dots"
        const val KEY_EVENT_STYLES = "event_styles"
        const val KEY_GRADIENT = "capsule_gradient"
        const val KEY_OUTLINE = "capsule_outline"
        const val KEY_SHADOW = "capsule_shadow"
        const val KEY_AUTO_ALIGN = "auto_align"
        const val KEY_HIDE_LANDSCAPE = "hide_landscape"
        const val KEY_SILENCE = "silence_shown"
        const val KEY_BLUR_BEHIND = "blur_behind"

        /** Last event the overlay actually handled, shown in the app's diagnostic card. */
        const val KEY_LAST_EVENT_TS = "last_event_ts"
        const val KEY_LAST_EVENT_TYPE = "last_event_type"
        const val KEY_LAST_EVENT_APP = "last_event_app"
        const val KEY_LAST_TEST_REPLY = "last_test_reply"
    }
}

/** Capsule presets. AUTO hugs the camera cutout, which is what a Pixel 8 punch hole needs. */
object CapsuleStyle {
    const val AUTO = "AUTO"
    const val COMPACT = "COMPACT"
    const val IPHONE = "IPHONE"
    const val LARGE = "LARGE"
    const val CUSTOM = "CUSTOM"

    val all = listOf(AUTO, COMPACT, IPHONE, LARGE, CUSTOM)

    fun label(style: String): String = when (style) {
        AUTO -> "Encoche"
        COMPACT -> "Compacte"
        IPHONE -> "iPhone"
        LARGE -> "Large"
        CUSTOM -> "Personnalisée"
        else -> style
    }
}

object IslandSettingsStore {
    private const val DIAGNOSTICS_FILE = "nova_diagnostics"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(IslandSettings.FILE, Context.MODE_PRIVATE)

    /** Kept out of the settings file: writing there would wake the settings listener on every event. */
    fun diagnostics(context: Context): SharedPreferences =
        context.getSharedPreferences(DIAGNOSTICS_FILE, Context.MODE_PRIVATE)

    fun load(prefs: SharedPreferences): IslandSettings {
        val stored = prefs.getString(IslandSettings.KEY_CAPSULE_STYLE, null)
        val style = migratedStyle(prefs, stored)
        return read(prefs, style)
    }

    /**
     * The reference island is 126 x 37. "Encoche" is 90 x 30 and does not read as one, so an install
     * that still carries the old default is moved once; an explicit choice is never overwritten.
     */
    private fun migratedStyle(prefs: SharedPreferences, stored: String?): String {
        val done = prefs.getBoolean(IslandSettings.KEY_STYLE_IPHONE, false)
        val style = migrateStyle(stored, done)
        if (!done) {
            runCatching {
                prefs.edit()
                    .putBoolean(IslandSettings.KEY_STYLE_IPHONE, true)
                    .putString(IslandSettings.KEY_CAPSULE_STYLE, style)
                    .apply()
            }
        }
        return style
    }

    /** An explicit style is kept; the old untouched default moves to the reference pill once. */
    fun migrateStyle(stored: String?, alreadyMigrated: Boolean): String = when {
        alreadyMigrated -> stored ?: CapsuleStyle.IPHONE
        stored == null || stored == CapsuleStyle.AUTO -> CapsuleStyle.IPHONE
        else -> stored
    }

    private fun read(prefs: SharedPreferences, capsuleStyle: String): IslandSettings = IslandSettings(
        widthDp = prefs.getInt(IslandSettings.KEY_WIDTH, 126),
        heightDp = prefs.getInt(IslandSettings.KEY_HEIGHT, 37),
        posXDp = prefs.getInt(IslandSettings.KEY_POS_X, 0),
        posYDp = prefs.getInt(IslandSettings.KEY_POS_Y, 2),
        cornerDp = prefs.getInt(IslandSettings.KEY_CORNER, 18),
        opacity = prefs.getFloat(IslandSettings.KEY_OPACITY, 1f),
        dynamicColor = prefs.getBoolean(IslandSettings.KEY_DYNAMIC_COLOR, true),
        accentColor = prefs.getInt(IslandSettings.KEY_ACCENT, 0),
        privacyMode = prefs.getBoolean(IslandSettings.KEY_PRIVACY, false),
        autoExpand = prefs.getBoolean(IslandSettings.KEY_AUTO_EXPAND, false),
        hideOnLockScreen = prefs.getBoolean(IslandSettings.KEY_HIDE_LOCK, true),
        swipeUpToDismiss = prefs.getBoolean(IslandSettings.KEY_SWIPE_UP, true),
        swipeDownToExpand = prefs.getBoolean(IslandSettings.KEY_SWIPE_DOWN, true),
        collapseSeconds = prefs.getInt(IslandSettings.KEY_COLLAPSE_SECONDS, 6),
        showAppIcon = prefs.getBoolean(IslandSettings.KEY_SHOW_ICON, true),
        capsuleStyle = capsuleStyle,
        glowEnabled = prefs.getBoolean(IslandSettings.KEY_GLOW_ENABLED, true),
        glowIntensity = prefs.getFloat(IslandSettings.KEY_GLOW_INTENSITY, 0.65f),
        discreteMode = prefs.getBoolean(IslandSettings.KEY_DISCRETE, false),
        showSecondActivity = prefs.getBoolean(IslandSettings.KEY_SECOND_ACTIVITY, true),
        tapOpensApp = prefs.getBoolean(IslandSettings.KEY_TAP_OPENS_APP, true),
        enableReply = prefs.getBoolean(IslandSettings.KEY_ENABLE_REPLY, true),
        dismissCancelsNotification = prefs.getBoolean(IslandSettings.KEY_DISMISS_CANCELS, false),
        enabled = prefs.getBoolean(IslandSettings.KEY_ENABLED, true),
        lockActivity = prefs.getBoolean(IslandSettings.KEY_LOCK_ACTIVITY, false),
        systemIndicators = prefs.getBoolean(IslandSettings.KEY_SYSTEM_INDICATORS, false),
        idleTapLocks = prefs.getBoolean(IslandSettings.KEY_IDLE_TAP_LOCKS, false),
        durations = EventDurations.parse(prefs.getString(IslandSettings.KEY_DURATIONS, "").orEmpty()),
        widgets = IslandWidget.parse(prefs.getString(IslandSettings.KEY_WIDGETS, "").orEmpty()),
        privacyDots = prefs.getBoolean(IslandSettings.KEY_PRIVACY_DOTS, false),
        eventStyles = EventStyles.parse(prefs.getString(IslandSettings.KEY_EVENT_STYLES, "").orEmpty()),
        gradient = prefs.getBoolean(IslandSettings.KEY_GRADIENT, false),
        outline = prefs.getBoolean(IslandSettings.KEY_OUTLINE, false),
        shadow = prefs.getBoolean(IslandSettings.KEY_SHADOW, false),
        autoAlign = prefs.getBoolean(IslandSettings.KEY_AUTO_ALIGN, true),
        hideInLandscape = prefs.getBoolean(IslandSettings.KEY_HIDE_LANDSCAPE, true),
        silenceNotifications = prefs.getBoolean(IslandSettings.KEY_SILENCE, false),
        blurBehind = prefs.getBoolean(IslandSettings.KEY_BLUR_BEHIND, false)
    )

    fun save(prefs: SharedPreferences, settings: IslandSettings) = prefs.edit {
        putInt(IslandSettings.KEY_WIDTH, settings.widthDp)
        putInt(IslandSettings.KEY_HEIGHT, settings.heightDp)
        putInt(IslandSettings.KEY_POS_X, settings.posXDp)
        putInt(IslandSettings.KEY_POS_Y, settings.posYDp)
        putInt(IslandSettings.KEY_CORNER, settings.cornerDp)
        putFloat(IslandSettings.KEY_OPACITY, settings.opacity)
        putBoolean(IslandSettings.KEY_DYNAMIC_COLOR, settings.dynamicColor)
        putInt(IslandSettings.KEY_ACCENT, settings.accentColor)
        putBoolean(IslandSettings.KEY_PRIVACY, settings.privacyMode)
        putBoolean(IslandSettings.KEY_AUTO_EXPAND, settings.autoExpand)
        putBoolean(IslandSettings.KEY_HIDE_LOCK, settings.hideOnLockScreen)
        putBoolean(IslandSettings.KEY_SWIPE_UP, settings.swipeUpToDismiss)
        putBoolean(IslandSettings.KEY_SWIPE_DOWN, settings.swipeDownToExpand)
        putInt(IslandSettings.KEY_COLLAPSE_SECONDS, settings.collapseSeconds)
        putBoolean(IslandSettings.KEY_SHOW_ICON, settings.showAppIcon)
        putString(IslandSettings.KEY_CAPSULE_STYLE, settings.capsuleStyle)
        putBoolean(IslandSettings.KEY_GLOW_ENABLED, settings.glowEnabled)
        putFloat(IslandSettings.KEY_GLOW_INTENSITY, settings.glowIntensity)
        putBoolean(IslandSettings.KEY_DISCRETE, settings.discreteMode)
        putBoolean(IslandSettings.KEY_SECOND_ACTIVITY, settings.showSecondActivity)
        putBoolean(IslandSettings.KEY_TAP_OPENS_APP, settings.tapOpensApp)
        putBoolean(IslandSettings.KEY_ENABLE_REPLY, settings.enableReply)
        putBoolean(IslandSettings.KEY_DISMISS_CANCELS, settings.dismissCancelsNotification)
        putBoolean(IslandSettings.KEY_ENABLED, settings.enabled)
        putBoolean(IslandSettings.KEY_LOCK_ACTIVITY, settings.lockActivity)
        putBoolean(IslandSettings.KEY_SYSTEM_INDICATORS, settings.systemIndicators)
        putBoolean(IslandSettings.KEY_IDLE_TAP_LOCKS, settings.idleTapLocks)
        putString(IslandSettings.KEY_DURATIONS, EventDurations.format(settings.durations))
        putString(IslandSettings.KEY_WIDGETS, IslandWidget.format(settings.widgets))
        putBoolean(IslandSettings.KEY_PRIVACY_DOTS, settings.privacyDots)
        putString(IslandSettings.KEY_EVENT_STYLES, EventStyles.format(settings.eventStyles))
        putBoolean(IslandSettings.KEY_GRADIENT, settings.gradient)
        putBoolean(IslandSettings.KEY_OUTLINE, settings.outline)
        putBoolean(IslandSettings.KEY_SHADOW, settings.shadow)
        putBoolean(IslandSettings.KEY_AUTO_ALIGN, settings.autoAlign)
        putBoolean(IslandSettings.KEY_HIDE_LANDSCAPE, settings.hideInLandscape)
        putBoolean(IslandSettings.KEY_SILENCE, settings.silenceNotifications)
        putBoolean(IslandSettings.KEY_BLUR_BEHIND, settings.blurBehind)
    }
}
