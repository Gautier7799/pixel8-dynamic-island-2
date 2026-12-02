package com.novaisland.pro.data

/** Pure numbers behind the capsule's background, outline and shadow, kept testable. */
object CapsulePaint {
    private const val GRADIENT_SHARE = 0.45f

    /** Alpha of the accent colour at the bottom of the gradient, derived from the opacity. */
    fun gradientEndAlpha(opacity: Float): Float =
        (GRADIENT_SHARE * opacity).coerceIn(0f, 1f)

    fun outlineWidthDp(outline: Boolean): Float = if (outline) 1.5f else 0.5f

    fun shadowElevationDp(shadow: Boolean): Float = if (shadow) 14f else 0f
}
