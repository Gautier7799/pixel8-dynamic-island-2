package com.novaisland.pro.ui

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Single source of truth for spacing, radii, type sizes and text contrast. */
object Metrics {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp

    val cardWidth = 371.dp
    val cardHeight = 170.dp
    val cardRadius = 40.dp

    val iconLarge = 34.dp
    val iconSmall = 18.dp

    val titleSize = 15.sp
    val bodySize = 12.5.sp
    val captionSize = 10.5.sp
    val pillSize = 12.sp

    // Alphas chosen so body text keeps AA contrast on the near-black capsule.
    const val BODY_ALPHA = 0.92f
    const val SECONDARY_ALPHA = 0.72f
    const val TERTIARY_ALPHA = 0.55f
}
