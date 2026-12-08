package com.neiro.aftertone.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val HEADPHONE_CUP_TOP = 499f
private const val HEADPHONE_CUP_HEIGHT = 72f
private const val HEADPHONE_CUP_WIDTH = 46f
private val LEFT_CUP_X = LaunchMotionSpec.DESIGN_WIDTH * LaunchMotionSpec.LEFT_CUP_OUTER_EDGE_FRACTION
private val RIGHT_CUP_X = LaunchMotionSpec.DESIGN_WIDTH * LaunchMotionSpec.RIGHT_CUP_INNER_EDGE_FRACTION
private val LEFT_CUP_CENTER_X = LaunchMotionSpec.DESIGN_WIDTH * LaunchMotionSpec.LEFT_SINE_START_FRACTION
private val RIGHT_CUP_CENTER_X = LaunchMotionSpec.DESIGN_WIDTH * LaunchMotionSpec.RIGHT_SINE_START_FRACTION

private data class FanLayer(
    val halfHeight: Float,
)

internal fun DrawScope.drawLaunchScreenArt(
    elapsedMs: Long,
    background: Color,
    outline: Color,
    characterFill: Color,
    secondary: Color,
) {
    drawRect(background)
    val scale = min(size.width / LaunchMotionSpec.DESIGN_WIDTH, size.height / LaunchMotionSpec.DESIGN_HEIGHT)
    val offset = Offset(
        x = (size.width - LaunchMotionSpec.DESIGN_WIDTH * scale) / 2f,
        y = (size.height - LaunchMotionSpec.DESIGN_HEIGHT * scale) / 2f,
    )

    withTransform({
        translate(offset.x, offset.y)
        scale(scale, scale, Offset.Zero)
    }) {
        val wavePhase = LaunchMotionSpec.fanLayerWavePhaseAt(elapsedMs, 0)
        drawFanWaves(elapsedMs)

        val characterVisible = LaunchMotionSpec.characterVisibleAt(elapsedMs)
        val headphonesVisible = LaunchMotionSpec.headphonesVisibleAt(elapsedMs)
        val headphoneOffsetY = if (headphonesVisible) {
            LaunchMotionSpec.headphoneOffsetYAt(elapsedMs)
        } else {
            0f
        }
        val headOffsetY = LaunchMotionSpec.headDipOffsetYAt(elapsedMs)
        val lineProgress = LaunchMotionSpec.lineRevealProgressAt(elapsedMs)
        if (lineProgress > 0f) {
            drawSineLines(
                revealProgress = lineProgress,
                wavePhase = wavePhase,
                lineColor = characterFill,
            )
        }

        if (characterVisible) drawBust(outline, characterFill)
        if (headphonesVisible) drawHeadphoneBand(headphoneOffsetY, outline, characterFill)
        if (headphonesVisible) {
            drawEarcups(headphoneOffsetY, outline, secondary, characterFill, background)
        }
        if (characterVisible) drawCharacterHead(headOffsetY, outline, characterFill)
    }
}

private fun DrawScope.drawFanWaves(elapsedMs: Long) {
    val layers = listOf(
        FanLayer(LaunchMotionSpec.FAN_MAX_HALF_HEIGHT),
        FanLayer(148f),
        FanLayer(116f),
        FanLayer(88f),
    )

    for ((index, layer) in layers.withIndex()) {
        val layerProgress = LaunchMotionSpec.fanLayerRevealProgressAt(elapsedMs, index)
        if (layerProgress <= 0f) continue
        val layerColor = Color(LaunchMotionSpec.fanLayerColorArgbAt(index).toInt())
        val layerPhase = LaunchMotionSpec.fanLayerWavePhaseAt(elapsedMs, index)
        drawFanLayerSide(-1, LEFT_CUP_CENTER_X, layerProgress, layer.halfHeight, layerPhase, layerColor)
        drawFanLayerSide(1, RIGHT_CUP_CENTER_X, layerProgress, layer.halfHeight, layerPhase, layerColor)
    }
}

private fun DrawScope.drawFanLayerSide(
    side: Int,
    originX: Float,
    revealProgress: Float,
    maximumHalfHeight: Float,
    phase: Float,
    color: Color,
) {
    val revealEdgeX = LaunchMotionSpec.fanRevealEdgeXAt(side, originX, revealProgress)
    val path = fanPath(side, originX, maximumHalfHeight, phase)

    clipRect(
        left = minOf(originX, revealEdgeX),
        top = 0f,
        right = maxOf(originX, revealEdgeX),
        bottom = LaunchMotionSpec.DESIGN_HEIGHT,
    ) {
        drawPath(path, color)
    }
}

private fun fanPath(
    side: Int,
    originX: Float,
    maximumHalfHeight: Float,
    phase: Float,
): Path {
    val centerY = LaunchMotionSpec.FAN_CENTER_Y
    val segments = 88

    return Path().apply {
        moveTo(originX, centerY)
        for (index in 1..segments) {
            val fraction = index / segments.toFloat()
            val x = LaunchMotionSpec.fanXAt(side, originX, fraction)
            val halfHeight = LaunchMotionSpec.fanHalfHeightAt(fraction, maximumHalfHeight, phase)
            lineTo(x, centerY - halfHeight)
        }
        for (index in segments downTo 0) {
            val fraction = index / segments.toFloat()
            val x = LaunchMotionSpec.fanXAt(side, originX, fraction)
            val halfHeight = LaunchMotionSpec.fanHalfHeightAt(fraction, maximumHalfHeight, phase + 0.38f) *
                0.94f
            lineTo(x, centerY + halfHeight)
        }
        close()
    }
}

private fun DrawScope.drawBust(outline: Color, fill: Color) {
    val left = LaunchMotionSpec.CHARACTER_BUST_LEFT
    val right = LaunchMotionSpec.CHARACTER_BUST_RIGHT
    val top = LaunchMotionSpec.CHARACTER_BUST_TOP
    val bottom = LaunchMotionSpec.CHARACTER_BUST_BOTTOM
    val outerBody = Path().apply {
        moveTo(278f, top)
        cubicTo(274f, 594f, 257f, 600f, 236f, 609f)
        cubicTo(208f, 620f, 191f, 641f, 184f, 674f)
        lineTo(left, bottom)
        lineTo(right, bottom)
        lineTo(392f, 674f)
        cubicTo(385f, 641f, 368f, 620f, 340f, 609f)
        cubicTo(319f, 600f, 302f, 594f, 298f, top)
        close()
    }
    val innerBody = Path().apply {
        moveTo(281f, top + 8f)
        cubicTo(276f, 600f, 260f, 607f, 239f, 616f)
        cubicTo(216f, 625f, 201f, 644f, 194f, 676f)
        lineTo(left + 9f, bottom - 10f)
        lineTo(right - 9f, bottom - 10f)
        lineTo(383f, 676f)
        cubicTo(376f, 644f, 361f, 625f, 337f, 616f)
        cubicTo(316f, 607f, 300f, 600f, 295f, top + 8f)
        close()
    }
    drawPath(outerBody, outline)
    drawPath(innerBody, fill)
}

private fun DrawScope.drawHeadphoneBand(
    offsetY: Float,
    outline: Color,
    characterFill: Color,
) {
    val band = Path().apply {
        moveTo(LEFT_CUP_CENTER_X, LaunchMotionSpec.FAN_CENTER_Y)
        cubicTo(220f, 453f, 242f, 427f, 288f, 427f)
        cubicTo(334f, 427f, 356f, 453f, RIGHT_CUP_CENTER_X, LaunchMotionSpec.FAN_CENTER_Y)
    }

    withTransform({ translate(0f, offsetY) }) {
        drawPath(band, outline, style = Stroke(width = 19f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(band, characterFill, style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawCharacterHead(offsetY: Float, outline: Color, fill: Color) {
    val faceLeft = (LaunchMotionSpec.DESIGN_WIDTH - LaunchMotionSpec.CHARACTER_FACE_SIZE) / 2f
    val faceTop = LaunchMotionSpec.CHARACTER_FACE_TOP + offsetY
    val faceSize = LaunchMotionSpec.CHARACTER_FACE_SIZE
    drawOval(outline, topLeft = Offset(faceLeft, faceTop), size = Size(faceSize, faceSize))
    drawOval(
        fill,
        topLeft = Offset(faceLeft + 6f, faceTop + 6f),
        size = Size(faceSize - 12f, faceSize - 12f),
    )
}

private fun DrawScope.drawEarcups(
    offsetY: Float,
    outline: Color,
    earcupFill: Color,
    highlight: Color,
    background: Color,
) {
    withTransform({ translate(0f, offsetY) }) {
        drawEarcup(LEFT_CUP_X, HEADPHONE_CUP_TOP, true, outline, earcupFill, highlight, background)
        drawEarcup(RIGHT_CUP_X, HEADPHONE_CUP_TOP, false, outline, earcupFill, highlight, background)
    }
}

private fun DrawScope.drawEarcup(
    x: Float,
    y: Float,
    isLeft: Boolean,
    outline: Color,
    fill: Color,
    highlight: Color,
    background: Color,
) {
    drawRoundRect(
        color = outline,
        topLeft = Offset(x, y),
        size = Size(HEADPHONE_CUP_WIDTH, HEADPHONE_CUP_HEIGHT),
        cornerRadius = CornerRadius(16f, 16f),
    )
    drawRoundRect(
        color = fill,
        topLeft = Offset(x + 6f, y + 7f),
        size = Size(HEADPHONE_CUP_WIDTH - 12f, HEADPHONE_CUP_HEIGHT - 14f),
        cornerRadius = CornerRadius(11f, 11f),
    )
    val markX = x + if (isLeft) 8f else HEADPHONE_CUP_WIDTH - 18f
    drawRoundRect(
        color = outline.copy(alpha = 0.92f),
        topLeft = Offset(markX, y + 12f),
        size = Size(12f, 48f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(
        color = background.copy(alpha = 0.92f),
        topLeft = Offset(markX + 2.5f, y + 15f),
        size = Size(7f, 42f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
    )
    drawRoundRect(
        color = highlight.copy(alpha = 0.72f),
        topLeft = Offset(markX + if (isLeft) 8f else 3f, y + 20f),
        size = Size(2f, 32f),
        cornerRadius = CornerRadius(1f, 1f),
    )
}

private fun DrawScope.drawSineLines(
    revealProgress: Float,
    wavePhase: Float,
    lineColor: Color,
) {
    val leftFanClip = fanPath(
        -1,
        LEFT_CUP_CENTER_X,
        LaunchMotionSpec.FAN_MAX_HALF_HEIGHT,
        wavePhase,
    )
    drawSineLine(-1, revealProgress, leftFanClip, lineColor)

    val rightFanClip = fanPath(
        1,
        RIGHT_CUP_CENTER_X,
        LaunchMotionSpec.FAN_MAX_HALF_HEIGHT,
        wavePhase,
    )
    drawSineLine(1, revealProgress, rightFanClip, lineColor)
}

private fun DrawScope.drawSineLine(
    side: Int,
    revealProgress: Float,
    fanClip: Path,
    lineColor: Color,
) {
    val startFraction = if (side < 0) {
        LaunchMotionSpec.LEFT_SINE_START_FRACTION
    } else {
        LaunchMotionSpec.RIGHT_SINE_START_FRACTION
    }
    val startX = LaunchMotionSpec.DESIGN_WIDTH * startFraction
    val line = sinePath(side, revealProgress, startX)

    clipPath(fanClip) {
        drawPath(
            line,
            lineColor.copy(alpha = 0.96f),
            style = Stroke(
                width = LaunchMotionSpec.SINE_LINE_STROKE_WIDTH,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

private fun sinePath(side: Int, visibleFraction: Float, startX: Float): Path {
    val segments = (72 * visibleFraction).toInt().coerceAtLeast(2)
    return Path().apply {
        for (index in 0..segments) {
            val fraction = visibleFraction * index / segments.toFloat()
            val point = sinePoint(side, fraction, startX)
            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        }
    }
}

private fun sinePoint(side: Int, fraction: Float, startX: Float): Offset {
    val direction = if (side < 0) -1f else 1f
    val fullDistance = if (side < 0) startX else LaunchMotionSpec.DESIGN_WIDTH - startX
    val phase = fraction * 9f * PI.toFloat()
    return Offset(
        x = startX + direction * fullDistance * fraction,
        y = LaunchMotionSpec.FAN_CENTER_Y + sin(phase) * LaunchMotionSpec.SINE_LINE_AMPLITUDE,
    )
}
