package com.neiro.aftertone.ui.screens

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal object LaunchMotionSpec {
    const val DESIGN_WIDTH = 576f
    const val DESIGN_HEIGHT = 1280f
    const val DESIGN_ASPECT_RATIO = 9f / 20f
    const val ANIMATION_DURATION_MS = 6000L
    const val EXIT_DURATION_MS = 900L
    const val EXIT_ARTWORK_LAG_MAX_PX = 60f
    const val EXIT_ARTWORK_LAG_RAMP_DURATION_MS = EXIT_DURATION_MS * 3L / 10L

    const val HEADPHONES_APPEAR_MS = 0L
    const val CHARACTER_APPEAR_MS = 500L
    const val HEADPHONE_RISE_START_MS = 100L
    const val HEADPHONE_RISE_END_MS = 500L
    const val HEADPHONE_DROP_START_MS = 650L
    const val HEADPHONE_SEAT_MS = 980L
    const val HEADPHONE_START_OFFSET_Y = 160f
    const val HEADPHONE_FLOAT_OFFSET_Y = -160f

    const val HEAD_DIP_START_MS = 980L
    const val HEAD_DIP_PEAK_MS = 1030L
    const val HEAD_DIP_RETURN_END_MS = 1350L
    const val HEAD_DIP_MAX_OFFSET_Y = 8f

    const val FAN_OPEN_START_MS = 1750L
    const val FAN_OPEN_DURATION_MS = 800L
    const val FAN_OPEN_END_MS = FAN_OPEN_START_MS + FAN_OPEN_DURATION_MS
    const val FAN_LAYER_COUNT = 4
    const val FAN_LAYER_REVEAL_DURATION_MS = FAN_OPEN_DURATION_MS / FAN_LAYER_COUNT.toLong()
    const val LINE_REVEAL_START_MS = 3000L
    const val LINE_REVEAL_DURATION_MS = 300L

    const val LEFT_CUP_OUTER_EDGE_FRACTION = 0.345f
    const val LEFT_CUP_INNER_EDGE_FRACTION = 0.425f
    const val RIGHT_CUP_INNER_EDGE_FRACTION = 0.575f
    const val RIGHT_CUP_OUTER_EDGE_FRACTION = 0.655f
    const val LEFT_SINE_START_FRACTION =
        (LEFT_CUP_OUTER_EDGE_FRACTION + LEFT_CUP_INNER_EDGE_FRACTION) / 2f
    const val RIGHT_SINE_START_FRACTION =
        (RIGHT_CUP_INNER_EDGE_FRACTION + RIGHT_CUP_OUTER_EDGE_FRACTION) / 2f

    @JvmStatic
    fun exitProgressAt(elapsedMs: Long): Float =
        (elapsedMs.toFloat() / EXIT_DURATION_MS).coerceIn(0f, 1f)

    @JvmStatic
    fun exitScreenOffsetYAt(elapsedMs: Long, screenHeightPx: Float): Float =
        -screenHeightPx.coerceAtLeast(0f) * exitProgressAt(elapsedMs)

    @JvmStatic
    fun exitArtworkLagOffsetYAt(elapsedMs: Long): Float {
        val rampProgress = (elapsedMs.toFloat() / EXIT_ARTWORK_LAG_RAMP_DURATION_MS).coerceIn(0f, 1f)
        return smoothStep(rampProgress) * EXIT_ARTWORK_LAG_MAX_PX
    }

    const val CHARACTER_FACE_TOP = 468f
    const val CHARACTER_FACE_SIZE = 114f
    const val CHARACTER_BUST_TOP = 578f
    const val CHARACTER_BUST_BOTTOM = 752f
    const val CHARACTER_BUST_LEFT = 178f
    const val CHARACTER_BUST_RIGHT = 398f

    const val FAN_CENTER_Y = 535f
    const val FAN_MAX_HALF_HEIGHT = 180f
    const val WAVE_PHASE_DRIFT_RADIANS_PER_MS = 0.0011f
    const val WAVE_PHASE_LAYER_OFFSET_RADIANS = 0.42f
    const val SINE_LINE_AMPLITUDE = 6f
    const val SINE_LINE_STROKE_WIDTH = 1.5f

    @JvmStatic
    fun headphonesVisibleAt(elapsedMs: Long): Boolean = elapsedMs >= HEADPHONES_APPEAR_MS

    @JvmStatic
    fun characterVisibleAt(elapsedMs: Long): Boolean = elapsedMs >= CHARACTER_APPEAR_MS

    @JvmStatic
    fun headphoneOffsetYAt(elapsedMs: Long): Float = when {
        elapsedMs < HEADPHONE_RISE_START_MS -> HEADPHONE_START_OFFSET_Y
        elapsedMs < HEADPHONE_RISE_END_MS -> interpolate(
            HEADPHONE_START_OFFSET_Y,
            HEADPHONE_FLOAT_OFFSET_Y,
            (elapsedMs - HEADPHONE_RISE_START_MS).toFloat() /
                (HEADPHONE_RISE_END_MS - HEADPHONE_RISE_START_MS),
        )
        elapsedMs < HEADPHONE_DROP_START_MS -> HEADPHONE_FLOAT_OFFSET_Y
        elapsedMs < HEADPHONE_SEAT_MS -> {
            val dropProgress = (elapsedMs - HEADPHONE_DROP_START_MS).toFloat() /
                (HEADPHONE_SEAT_MS - HEADPHONE_DROP_START_MS)
            interpolate(HEADPHONE_FLOAT_OFFSET_Y, 0f, dropProgress * dropProgress)
        }
        else -> headDipOffsetYAt(elapsedMs)
    }

    @JvmStatic
    fun headDipOffsetYAt(elapsedMs: Long): Float = when {
        elapsedMs < HEAD_DIP_START_MS || elapsedMs >= HEAD_DIP_RETURN_END_MS -> 0f
        elapsedMs <= HEAD_DIP_PEAK_MS -> interpolate(
            0f,
            HEAD_DIP_MAX_OFFSET_Y,
            (elapsedMs - HEAD_DIP_START_MS).toFloat() / (HEAD_DIP_PEAK_MS - HEAD_DIP_START_MS),
        )
        else -> interpolate(
            HEAD_DIP_MAX_OFFSET_Y,
            0f,
            (elapsedMs - HEAD_DIP_PEAK_MS).toFloat() /
                (HEAD_DIP_RETURN_END_MS - HEAD_DIP_PEAK_MS),
        )
    }

    @JvmStatic
    fun fanOpenProgressAt(elapsedMs: Long): Float =
        smoothStep((elapsedMs - FAN_OPEN_START_MS).toFloat() / FAN_OPEN_DURATION_MS)

    @JvmStatic
    fun fanLayerColorArgbAt(layerIndex: Int): Long = when (layerIndex) {
        0 -> 0xFF5056ADL
        1 -> 0xFF6F65C6L
        2 -> 0xFF947BD8L
        3 -> 0xFFBA90DAL
        else -> 0L
    }

    @JvmStatic
    fun fanLayerRevealProgressAt(elapsedMs: Long, layerIndex: Int): Float {
        if (layerIndex !in 0 until FAN_LAYER_COUNT) return 0f
        val layerStartMs = FAN_OPEN_START_MS + layerIndex.toLong() * FAN_LAYER_REVEAL_DURATION_MS
        return smoothStep((elapsedMs - layerStartMs).toFloat() / FAN_LAYER_REVEAL_DURATION_MS)
    }

    @JvmStatic
    fun fanLayerWavePhaseAt(elapsedMs: Long, layerIndex: Int): Float {
        if (layerIndex !in 0 until FAN_LAYER_COUNT) return 0f
        val layerStartMs = FAN_OPEN_START_MS + layerIndex.toLong() * FAN_LAYER_REVEAL_DURATION_MS
        val travelMs = (elapsedMs - layerStartMs).coerceAtLeast(0L).toFloat()
        return layerIndex * WAVE_PHASE_LAYER_OFFSET_RADIANS -
            travelMs * WAVE_PHASE_DRIFT_RADIANS_PER_MS
    }

    @JvmStatic
    fun lineRevealProgressAt(elapsedMs: Long): Float {
        if (elapsedMs < FAN_OPEN_END_MS || elapsedMs < LINE_REVEAL_START_MS) return 0f
        return smoothStep((elapsedMs - LINE_REVEAL_START_MS).toFloat() / LINE_REVEAL_DURATION_MS)
    }

    @JvmStatic
    fun fanHalfHeightAt(distanceFraction: Float, maximum: Float, phase: Float): Float {
        val distance = distanceFraction.coerceIn(0f, 1f)
        val boundedMaximum = maximum.coerceAtLeast(0f)
        val envelope = sqrt(distance) * (0.72f + 0.28f * sin(PI.toFloat() * distance))
        val ripple = 0.82f + 0.18f * cos(4f * PI.toFloat() * distance + phase)
        return (boundedMaximum * envelope * ripple * 1.2f).coerceIn(0f, boundedMaximum)
    }

    @JvmStatic
    fun fanXAt(side: Int, originX: Float, fraction: Float): Float {
        val edgeX = if (side < 0) 0f else DESIGN_WIDTH
        return originX + (edgeX - originX) * fraction.coerceIn(0f, 1f)
    }

    @JvmStatic
    fun fanRevealEdgeXAt(side: Int, originX: Float, progress: Float): Float {
        val edgeX = if (side < 0) 0f else DESIGN_WIDTH
        return originX + (edgeX - originX) * progress.coerceIn(0f, 1f)
    }

    private fun interpolate(start: Float, end: Float, progress: Float): Float =
        start + (end - start) * smoothStep(progress)

    private fun smoothStep(progress: Float): Float {
        val clamped = progress.coerceIn(0f, 1f)
        return clamped * clamped * (3f - 2f * clamped)
    }
}
