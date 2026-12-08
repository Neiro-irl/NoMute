package com.neiro.aftertone.ui.screens

internal object LaunchScreenGate {
    @JvmStatic
    fun shouldShowLaunchScreen(hasContinued: Boolean, externalAudioRequestPresent: Boolean): Boolean =
        !hasContinued && !externalAudioRequestPresent

    @JvmStatic
    fun shouldOpenNowPlaying(currentTrackId: String?): Boolean = !currentTrackId.isNullOrBlank()

    @JvmStatic
    fun completeIfAnimationFinished(elapsedMs: Long, onAnimationFinished: () -> Unit): Boolean {
        if (elapsedMs < LaunchMotionSpec.ANIMATION_DURATION_MS) return false
        onAnimationFinished()
        return true
    }

    @JvmStatic
    fun shouldContinueAnimation(elapsedMs: Long, isExiting: Boolean): Boolean =
        isExiting || elapsedMs < LaunchMotionSpec.ANIMATION_DURATION_MS

    @JvmStatic
    fun shouldContinueAnimation(elapsedMs: Long, isExiting: Boolean, isDragging: Boolean): Boolean =
        isDragging || shouldContinueAnimation(elapsedMs, isExiting)

    @JvmStatic
    fun completeIfBottomUpSwipe(
        startYpx: Float,
        totalDragYpx: Float,
        screenHeightPx: Float,
        minimumDistancePx: Float,
        onSwipeUp: () -> Unit,
    ): Boolean {
        if (screenHeightPx <= 0f || minimumDistancePx <= 0f) return false
        if (startYpx < screenHeightPx * 2f / 3f || totalDragYpx > -minimumDistancePx) return false
        onSwipeUp()
        return true
    }

    @JvmStatic
    fun rememberDismissed(hasContinued: Boolean, externalAudioRequestPresent: Boolean): Boolean =
        hasContinued || externalAudioRequestPresent
}
