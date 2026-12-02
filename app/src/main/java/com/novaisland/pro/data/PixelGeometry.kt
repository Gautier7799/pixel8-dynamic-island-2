package com.novaisland.pro.data

/** Where the resting pill sits, in dp, relative to the window's centre and its top. */
data class IslandGeometry(val widthDp: Int, val heightDp: Int, val xDp: Int, val yDp: Int)

/**
 * Works out the pill from the display cutout, so it lands exactly on the punch hole of a phone
 * whose status bar cannot be touched (Pixel 8 and friends).
 */
object PixelGeometry {
    /** The pill is the hole plus a hair of black on each side, matching the AUTO capsule size. */
    const val MARGIN_DP = 4

    fun fromCutout(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        screenWidthPx: Int,
        density: Float,
        marginDp: Int = MARGIN_DP
    ): IslandGeometry {
        if (density <= 0f || right <= left || bottom <= top) {
            return IslandGeometry(0, 0, 0, 0)
        }
        val holeWidthDp = (right - left) / density
        val holeHeightDp = (bottom - top) / density
        val holeCenterDp = ((left + right) / 2f) / density
        val screenCenterDp = (screenWidthPx / 2f) / density
        return IslandGeometry(
            widthDp = (holeWidthDp + marginDp * 2).toInt(),
            heightDp = (holeHeightDp + marginDp * 2).toInt(),
            xDp = (holeCenterDp - screenCenterDp).toInt(),
            // A hole that touches the top edge has no room above it: the pill grows downwards.
            yDp = ((top / density).toInt() - marginDp).coerceAtLeast(0)
        )
    }
}
