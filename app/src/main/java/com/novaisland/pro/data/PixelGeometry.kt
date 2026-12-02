package com.novaisland.pro.data

/** Where the resting pill sits, in dp, relative to the window's centre and its top. */
data class IslandGeometry(val widthDp: Int, val heightDp: Int, val xDp: Int, val yDp: Int)

/**
 * Works out the pill from the display cutout, so it lands exactly on the punch hole of a phone
 * whose status bar cannot be touched (Pixel 8 and friends).
 */
object PixelGeometry {
    /** Black margin between the punch hole and the edge of the capsule. */
    const val RING_DP = 12

    fun fromCutout(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        screenWidthPx: Int,
        density: Float,
        marginDp: Int = RING_DP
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
            // The hole sits on the top edge, so the capsule has no room above it: the ring goes
            // left, right and below, and the top edge of the pill is the top edge of the screen.
            heightDp = (holeHeightDp + marginDp).toInt(),
            xDp = (holeCenterDp - screenCenterDp).toInt(),
            yDp = (top / density).toInt()
        )
    }
}
