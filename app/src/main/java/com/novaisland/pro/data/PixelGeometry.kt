package com.novaisland.pro.data

/** Where the capsule sits, in dp, as an offset from the screen centre and from the top edge. */
data class IslandGeometry(val xDp: Int, val yDp: Int)

/**
 * Places the capsule on the display cutout, so it lands on the punch hole of a phone whose status
 * bar cannot be touched (Pixel 8 and friends) instead of relying on a hand-tuned preset.
 */
object PixelGeometry {
    fun fromCutout(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        screenWidthPx: Int,
        density: Float
    ): IslandGeometry {
        if (density <= 0f || right <= left || bottom <= top) return IslandGeometry(0, 0)
        val holeCenterDp = ((left + right) / 2f) / density
        val screenCenterDp = (screenWidthPx / 2f) / density
        return IslandGeometry(
            xDp = (holeCenterDp - screenCenterDp).toInt(),
            yDp = (top / density).toInt()
        )
    }
}
