package com.novaisland.pro.data

/** What the measured leading/trailing halves of the compact island can safely display. */
enum class SlotContent { NONE, ICON_ONLY, ICON_AND_TITLE, VALUE }

data class CapsuleSlots(
    val leadingWidthDp: Int,
    val trailingWidthDp: Int,
    val leading: SlotContent,
    val trailing: SlotContent
)

/**
 * Measures the compact island around the physical camera hole.
 *
 * The full bar stays between the clock and the right-side status icons. Each content slot is
 * measured independently; if the trailing value cannot fit, its width returns to the leading slot.
 */
object CapsuleSlotMetrics {
    const val CLOCK_RESERVE_DP = 48
    const val STATUS_ICONS_RESERVE_DP = 40
    const val SCREEN_MARGIN_DP = 24
    const val LEADING_TITLE_MIN_DP = 110
    const val LEADING_ICON_MIN_DP = 26
    const val TRAILING_VALUE_MIN_DP = 34
    const val LEADING_SLOT_SHARE = 0.72f

    fun barWidthDp(
        style: String,
        customWidthDp: Int,
        screenWidthDp: Int,
        cutoutWidthDp: Int
    ): Int {
        if (screenWidthDp <= 0) return 0
        val maxWidth = (screenWidthDp - SCREEN_MARGIN_DP).coerceAtLeast(0)
        val betweenStatusIcons = screenWidthDp - CLOCK_RESERVE_DP - STATUS_ICONS_RESERVE_DP
        val requested = when (style) {
            CapsuleStyle.LARGE -> 200
            CapsuleStyle.CUSTOM -> customWidthDp.coerceIn(120, 340)
            else -> betweenStatusIcons
        }
        val minimumForCamera = cutoutWidthDp.coerceAtLeast(0) + 2 * TRAILING_VALUE_MIN_DP
        return minOf(maxOf(requested, minimumForCamera), maxWidth)
    }

    fun slots(
        barWidthDp: Int,
        cutoutWidthDp: Int,
        horizontalPaddingDp: Int = 8
    ): CapsuleSlots {
        val usable = (
            barWidthDp.coerceAtLeast(0) -
                horizontalPaddingDp.coerceAtLeast(0) * 2 -
                cutoutWidthDp.coerceAtLeast(0)
            ).coerceAtLeast(0)
        // The right side of Pixel's status bar is visually busier. Keep the compact
        // information weighted left and reserve only a small, useful value slot on the right.
        val requestedTrailing = (usable * (1f - LEADING_SLOT_SHARE)).toInt()
        val trailingWidth = if (requestedTrailing >= TRAILING_VALUE_MIN_DP) {
            requestedTrailing
        } else {
            0
        }
        val leadingWidth = usable - trailingWidth

        val leading = when {
            leadingWidth >= LEADING_TITLE_MIN_DP -> SlotContent.ICON_AND_TITLE
            leadingWidth >= LEADING_ICON_MIN_DP -> SlotContent.ICON_ONLY
            else -> SlotContent.NONE
        }
        val trailing = if (trailingWidth >= TRAILING_VALUE_MIN_DP) {
            SlotContent.VALUE
        } else {
            SlotContent.NONE
        }
        return CapsuleSlots(leadingWidth, trailingWidth, leading, trailing)
    }
}
