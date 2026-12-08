package com.neiro.aftertone.ui.screens

import kotlin.math.abs
import kotlin.math.roundToLong

internal object LaunchAnimationSpeed {
    @JvmField
    val OPTIONS: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f)

    @JvmField
    val DEFAULT: Float = 1.0f

    @JvmStatic
    fun normalize(speed: Float): Float =
        if (speed.isFinite()) {
            OPTIONS.firstOrNull { abs(it - speed) <= SPEED_MATCH_TOLERANCE } ?: DEFAULT
        } else {
            DEFAULT
        }

    @JvmStatic
    fun label(speed: Float): String = when (normalize(speed)) {
        0.5f -> "0,5×"
        0.75f -> "0,75×"
        1.0f -> "1,0×"
        1.25f -> "1,25×"
        else -> "1,5×"
    }

    @JvmStatic
    fun scaleElapsedMs(realElapsedMs: Long, speed: Float, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        val scaledElapsedMs = (realElapsedMs.coerceAtLeast(0L).toDouble() * normalize(speed)).roundToLong()
        return scaledElapsedMs.coerceIn(0L, durationMs)
    }

    private const val SPEED_MATCH_TOLERANCE = 0.001f
}
