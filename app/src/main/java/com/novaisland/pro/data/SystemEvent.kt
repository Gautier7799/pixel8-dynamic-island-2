package com.novaisland.pro.data

import com.novaisland.pro.IslandEvent

/**
 * Device-level events that are worth a glance in the capsule. Each one is a short state change
 * (charging, headphones, USB, unlock) rather than a notification from an app.
 */
enum class SystemEvent(
    val label: String,
    val icon: String,
    val color: String
) {
    CHARGING_STARTED("En charge", "⚡", "#34C759"),
    CHARGING_STOPPED("Charge arrêtée", "🔌", "#FF9F0A"),
    BATTERY_LOW("Batterie faible", "🪫", "#FF453A"),
    HEADPHONES_CONNECTED("Écouteurs branchés", "🎧", "#5E5CE6"),
    HEADPHONES_DISCONNECTED("Écouteurs débranchés", "🔇", "#8E8E93"),
    USB_CONNECTED("USB connecté", "🔗", "#0A84FF"),
    USB_DISCONNECTED("USB retiré", "⏏️", "#8E8E93"),
    DEVICE_UNLOCKED("Appareil déverrouillé", "🔓", "#34C759");

    fun toEvent(text: String = "", styles: Map<String, String> = emptyMap()): IslandEvent = IslandEvent(
        type = "SYSTEM",
        title = label,
        text = text,
        icon = EventStyles.icon(styles, name, icon),
        colorStr = EventStyles.color(styles, name, color),
        appLabel = "Système"
    )
}
