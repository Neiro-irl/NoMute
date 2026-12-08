package com.neiro.aftertone.ui.screens

internal data class LaunchGestureFrame(
    val totalDragYpx: Float,
    val screenOffsetYpx: Float,
)

internal data class LaunchGestureRelease(
    val screenOffsetYpx: Float,
    val exitProgress: Float,
    val targetExiting: Boolean,
    val isDragging: Boolean,
)

internal object LaunchScreenGesture {
    @JvmStatic
    fun beginDrag(currentScreenOffsetYpx: Float): LaunchGestureFrame = LaunchGestureFrame(
        totalDragYpx = 0f,
        screenOffsetYpx = currentScreenOffsetYpx.takeIf(Float::isFinite) ?: 0f,
    )

    @JvmStatic
    fun dragBy(
        frame: LaunchGestureFrame,
        deltaYpx: Float,
        screenHeightPx: Float,
    ): LaunchGestureFrame {
        val safeDelta = deltaYpx.takeIf(Float::isFinite) ?: 0f
        val height = screenHeightPx.takeIf { it.isFinite() && it > 0f } ?: 0f
        val currentOffset = (frame.screenOffsetYpx.takeIf(Float::isFinite) ?: 0f).coerceAtMost(0f)
        val nextTotal = (frame.totalDragYpx + safeDelta).let { total ->
            when {
                total.isFinite() -> total
                safeDelta < 0f -> -Float.MAX_VALUE
                else -> Float.MAX_VALUE
            }
        }
        val nextOffset = if (height > 0f) {
            (currentOffset + safeDelta).coerceIn(-height, 0f)
        } else {
            currentOffset
        }
        return frame.copy(totalDragYpx = nextTotal, screenOffsetYpx = nextOffset)
    }

    @JvmStatic
    fun finishDrag(
        frame: LaunchGestureFrame,
        currentExitTarget: Boolean,
        minimumDistancePx: Float,
        screenHeightPx: Float,
    ): LaunchGestureRelease {
        val height = screenHeightPx.takeIf { it.isFinite() && it > 0f } ?: 0f
        val threshold = minimumDistancePx.takeIf { it.isFinite() && it > 0f }
        val totalDrag = frame.totalDragYpx.takeIf(Float::isFinite) ?: 0f
        val targetExiting = when {
            height <= 0f || threshold == null -> currentExitTarget
            totalDrag <= -threshold -> true
            totalDrag >= threshold -> false
            else -> currentExitTarget
        }
        val offset = frame.screenOffsetYpx.takeIf(Float::isFinite) ?: 0f
        val progress = if (height > 0f) {
            (-offset / height).coerceIn(0f, 1f)
        } else {
            0f
        }
        return LaunchGestureRelease(
            screenOffsetYpx = offset,
            exitProgress = progress,
            targetExiting = targetExiting,
            isDragging = false,
        )
    }

    @JvmStatic
    fun cancelDrag(
        frame: LaunchGestureFrame,
        currentExitTarget: Boolean,
        screenHeightPx: Float,
    ): LaunchGestureRelease = finishDrag(
        frame = frame,
        currentExitTarget = currentExitTarget,
        minimumDistancePx = Float.POSITIVE_INFINITY,
        screenHeightPx = screenHeightPx,
    )
}
