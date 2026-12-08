package com.neiro.aftertone.ui.screens

import kotlin.math.min

/** Responsive size contract for the selected splash artwork in Settings. */
internal object LaunchAnimationPreviewLayout {
    private const val MAX_ARTWORK_WIDTH_DP = 112f
    private const val AVAILABLE_WIDTH_FRACTION = 0.35f

    @JvmStatic
    fun artworkWidthDp(availableWidthDp: Float): Float =
        min(availableWidthDp.coerceAtLeast(0f) * AVAILABLE_WIDTH_FRACTION, MAX_ARTWORK_WIDTH_DP)

    @JvmStatic
    fun artworkHeightDp(artworkWidthDp: Float): Float =
        artworkWidthDp.coerceAtLeast(0f) / LaunchMotionSpec.DESIGN_ASPECT_RATIO
}
