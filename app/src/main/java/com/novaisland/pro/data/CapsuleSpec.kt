package com.novaisland.pro.data

/** The moment the capsule is in, which decides which presentation it shows. */
enum class CapsuleMoment { IDLE, COMPACT, EXPANDED }

/** Where a region sits in the expanded card, mirroring WidgetKit's expanded regions. */
enum class RegionPosition { CENTER, LEADING, TRAILING, BOTTOM }

/** What to do with a region that does not fit beside the camera hole. */
enum class Placement { DEFAULT, BELOW_IF_TOO_WIDE }

data class ExpandedRegion(
    val position: RegionPosition,
    val priority: Double,
    val placement: Placement = Placement.DEFAULT
)

data class ContentMargins(val horizontalDp: Int, val verticalDp: Int = 0)

data class CapsuleMetrics(
    val idleWidthDp: Int,
    val idleHeightDp: Int,
    val barWidthDp: Int,
    val barHeightDp: Int,
    val cardWidthDp: Int,
    val cardHeightDp: Int,
    /** Usable width on each side of the punch hole once the bar is centred on it. */
    val besideHoleDp: Int,
    val compactFits: Boolean,
)

/** What a half of the bar has room for, decided by its measured width. */
enum class SlotContent { NONE, ICON_ONLY, ICON_AND_TITLE, VALUE }

data class CapsuleSlots(
    val leadingWidthDp: Int,
    val trailingWidthDp: Int,
    val leading: SlotContent,
    val trailing: SlotContent
)

data class CapsuleSpec(
    val moment: CapsuleMoment,
    val widthDp: Int,
    val heightDp: Int,
    val besideHoleDp: Int,
    /** True when only the leading slot is shown: the bar is too narrow to split around the hole. */
    val minimalOnly: Boolean,
    val regions: List<ExpandedRegion>
)

/**
 * Single source of truth for the capsule geometry: the presets, the bar, the card, and the rule
 * that a bar too narrow to split around the hole falls back to the minimal presentation instead of
 * drawing under the camera.
 */
object CapsuleSpecMapper {
    const val MIN_BESIDE_HOLE_DP = 64
    /** Space kept for the clock on the left and for the LTE/battery icons on the right. */
    const val CLOCK_RESERVE_DP = 48
    const val LTE_RESERVE_DP = 40
    /** The resting capsule is a bar, not a disc: never narrower than three times its height. */
    const val IDLE_MIN_WIDTH_DP = 90
    const val DEFAULT_STATUS_BAR_DP = 30
    const val BAR_MIN_HEIGHT_DP = 30
    const val CARD_WIDTH_DP = 371

    /**
     * Header (40) + gap (12) + one body line (24) + action row (32) + both margins (32). Android has
     * no 160 pt truncation like iOS, and 160 clipped the answer/media/message buttons.
     */
    const val CARD_MIN_CONTENT_DP = 40 + 12 + 24 + 32 + 32
    const val CARD_HEIGHT_DP = 176

    /** A title needs this much room; under it the leading slot keeps the icon alone. */
    const val LEADING_TITLE_MIN_DP = 110
    const val LEADING_ICON_MIN_DP = 26

    /** A trailing value ("42 %", "3:07") needs this much room, or the slot stays closed. */
    const val TRAILING_MIN_DP = 34
    const val SCREEN_MARGIN_DP = 24

    fun metrics(
        style: String,
        cutoutDp: Int,
        customWidthDp: Int,
        customHeightDp: Int,
        screenWidthDp: Int,
        statusBarHeightDp: Int = DEFAULT_STATUS_BAR_DP
    ): CapsuleMetrics {
        val idleWidth = idleWidth(style, cutoutDp, customWidthDp)
        val idleHeight = idleHeight(style, cutoutDp, customHeightDp)
        val barWidth = barWidth(style, customWidthDp, screenWidthDp, cutoutDp)
        val beside = ((barWidth - cutoutDp) / 2).coerceAtLeast(0)
        return CapsuleMetrics(
            idleWidthDp = idleWidth,
            idleHeightDp = idleHeight,
            barWidthDp = barWidth,
            barHeightDp = maxOf(idleHeight, statusBarHeightDp, BAR_MIN_HEIGHT_DP),
            cardWidthDp = minOf(CARD_WIDTH_DP, screenWidthDp - SCREEN_MARGIN_DP),
            cardHeightDp = CARD_HEIGHT_DP,
            besideHoleDp = beside,
            compactFits = beside >= MIN_BESIDE_HOLE_DP
        )
    }

    fun spec(moment: CapsuleMoment, metrics: CapsuleMetrics): CapsuleSpec = when (moment) {
        CapsuleMoment.IDLE -> CapsuleSpec(
            moment = moment,
            widthDp = metrics.idleWidthDp,
            heightDp = metrics.idleHeightDp,
            besideHoleDp = metrics.besideHoleDp,
            minimalOnly = true,
            regions = emptyList()
        )
        CapsuleMoment.COMPACT -> if (metrics.compactFits) {
            CapsuleSpec(
                moment = moment,
                widthDp = metrics.barWidthDp,
                heightDp = metrics.barHeightDp,
                besideHoleDp = metrics.besideHoleDp,
                minimalOnly = false,
                regions = emptyList()
            )
        } else {
            CapsuleSpec(
                moment = moment,
                widthDp = metrics.idleWidthDp,
                heightDp = metrics.idleHeightDp,
                besideHoleDp = metrics.besideHoleDp,
                minimalOnly = true,
                regions = emptyList()
            )
        }
        CapsuleMoment.EXPANDED -> CapsuleSpec(
            moment = moment,
            widthDp = metrics.cardWidthDp,
            heightDp = metrics.cardHeightDp,
            besideHoleDp = metrics.besideHoleDp,
            minimalOnly = false,
            regions = expandedRegions(metrics)
        )
    }

    /**
     * Padding inside each presentation. The bar keeps its content clear of the rounded ends, the
     * card gets a full margin; the idle pill hugs its badges.
     */
    /**
     * Splits the usable width into a leading and a trailing slot, like the reference island whose
     * full width is content + leading + trailing. A slot only opens when what it carries fits, and a
     * closed trailing slot hands its width back to the leading one.
     */
    fun slots(metrics: CapsuleMetrics): CapsuleSlots {
        val half = metrics.besideHoleDp
        val trailingWidth = if (half >= TRAILING_MIN_DP) half else 0
        val leadingWidth = if (trailingWidth == 0) half * 2 else half
        val leading = when {
            leadingWidth >= LEADING_TITLE_MIN_DP -> SlotContent.ICON_AND_TITLE
            leadingWidth >= LEADING_ICON_MIN_DP -> SlotContent.ICON_ONLY
            else -> SlotContent.NONE
        }
        val trailing = if (trailingWidth >= TRAILING_MIN_DP) SlotContent.VALUE else SlotContent.NONE
        return CapsuleSlots(leadingWidth, trailingWidth, leading, trailing)
    }

    fun margins(moment: CapsuleMoment): ContentMargins = when (moment) {
        CapsuleMoment.IDLE -> ContentMargins(horizontalDp = 7)
        CapsuleMoment.COMPACT -> ContentMargins(horizontalDp = 8)
        CapsuleMoment.EXPANDED -> ContentMargins(horizontalDp = 16, verticalDp = 16)
    }

    /** The card is read top-down: the headline first, the actions last. */
    fun expandedRegions(metrics: CapsuleMetrics): List<ExpandedRegion> = listOf(
        ExpandedRegion(
            position = RegionPosition.CENTER,
            priority = 1.0,
            placement = if (metrics.compactFits) Placement.DEFAULT else Placement.BELOW_IF_TOO_WIDE
        ),
        ExpandedRegion(position = RegionPosition.BOTTOM, priority = 0.5)
    )

    fun idleWidth(style: String, cutoutDp: Int, customDp: Int): Int = when (style) {
        // AUTO hugs the punch hole: a thin pill that covers the camera and nothing more.
        CapsuleStyle.COMPACT -> 84
        CapsuleStyle.IPHONE -> 126
        CapsuleStyle.LARGE -> 158
        CapsuleStyle.CUSTOM -> customDp.coerceIn(24, 320)
        else -> maxOf(cutoutDp + 14, IDLE_MIN_WIDTH_DP)
    }

    fun idleHeight(style: String, cutoutDp: Int, customDp: Int): Int = when (style) {
        CapsuleStyle.COMPACT -> 26
        CapsuleStyle.IPHONE -> 37
        CapsuleStyle.LARGE -> 40
        CapsuleStyle.CUSTOM -> customDp.coerceIn(18, 120)
        else -> maxOf(cutoutDp + 8, 20)
    }

    /**
     * The bar spans exactly the gap between the two status bar clusters: the clock on one side and
     * the LTE/battery icons on the other. It is never narrower than the hole plus two usable halves,
     * so a notification can always be split around the camera.
     */
    fun barWidth(style: String, customDp: Int, screenWidthDp: Int, cutoutDp: Int): Int {
        val betweenIcons = screenWidthDp - CLOCK_RESERVE_DP - LTE_RESERVE_DP
        val wanted = when (style) {
            CapsuleStyle.LARGE -> 200
            CapsuleStyle.CUSTOM -> customDp.coerceIn(120, 340)
            else -> betweenIcons
        }
        val minimum = cutoutDp + 2 * MIN_BESIDE_HOLE_DP
        return minOf(maxOf(wanted, minimum), screenWidthDp - SCREEN_MARGIN_DP)
    }
}
