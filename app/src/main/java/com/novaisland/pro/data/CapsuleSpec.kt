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
    /** True when each half is too narrow for a title, like Apple's limited-width presentation. */
    val narrowBar: Boolean = false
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

    /** The system truncates a Live Activity taller than 160 points, so the card stays under it. */
    const val CARD_HEIGHT_DP = 160

    /** Below this, a half of the bar only fits an icon and a value: the title has to go. */
    const val NARROW_BESIDE_DP = 80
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
            compactFits = beside >= MIN_BESIDE_HOLE_DP,
            narrowBar = beside < NARROW_BESIDE_DP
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
