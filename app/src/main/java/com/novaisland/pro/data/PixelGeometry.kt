package com.novaisland.pro.data

/** Position of the capsule in dp, relative to the display centre and top edge. */
data class IslandGeometry(val xDp: Int, val yDp: Int)

/**
 * Aligns the capsule's centre with the physical display cutout.
 *
 * DisplayCutout bounds are supplied in physical display pixels. The overlay uses a
 * top/centre-horizontal gravity, so x is a centre-relative offset and y is the
 * capsule's top edge after centring it vertically over the cutout.
 */
object PixelGeometry {
    /** Maximum content width after reserving equal safe margins on both sides. */
    fun maxContentWidthDp(screenWidthDp: Int, horizontalInsetDp: Int = 24): Int {
        if (screenWidthDp <= 0 || horizontalInsetDp < 0) return 0
        return (screenWidthDp - horizontalInsetDp * 2).coerceAtLeast(0)
    }

    fun fromCutout(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        screenWidthPx: Int,
        density: Float,
        capsuleHeightDp: Float = if (density > 0f) (bottom - top).coerceAtLeast(0) / density else 0f
    ): IslandGeometry {
        if (
            density <= 0f ||
            right <= left ||
            bottom <= top ||
            screenWidthPx <= 0 ||
            capsuleHeightDp < 0f
        ) {
            return IslandGeometry(0, 0)
        }

        val cutoutCenterXDp = (left + right) / 2f / density
        val screenCenterXDp = screenWidthPx / 2f / density
        val cutoutCenterYDp = (top + bottom) / 2f / density
        val capsuleTopDp = cutoutCenterYDp - capsuleHeightDp / 2f

        return IslandGeometry(
            xDp = (cutoutCenterXDp - screenCenterXDp).toInt(),
            yDp = capsuleTopDp.coerceAtLeast(0f).toInt()
        )
    }
}
