package com.neiro.aftertone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
internal fun LaunchScreen(
    onContinue: () -> Unit,
    animationSpeed: Float = LaunchAnimationSpeed.DEFAULT,
) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var screenOffsetYpx by remember { mutableFloatStateOf(0f) }
    var isExiting by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var gestureFrame by remember { mutableStateOf(LaunchGestureFrame(0f, 0f)) }
    var completionDelivered by remember { mutableStateOf(false) }
    val latestOnContinue = rememberUpdatedState(onContinue)
    val latestAnimationSpeed = rememberUpdatedState(LaunchAnimationSpeed.normalize(animationSpeed))
    val beginExit: () -> Unit = {
        if (!isExiting && !completionDelivered) isExiting = true
    }
    val latestBeginExit = rememberUpdatedState(beginExit)
    val latestIsExiting = rememberUpdatedState(isExiting)
    val latestIsDragging = rememberUpdatedState(isDragging)

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        var animationCompleted = false
        do {
            val frameNanos = withFrameNanos { it }
            val realElapsedMs = (frameNanos - startNanos) / 1_000_000L
            elapsedMs = LaunchAnimationSpeed.scaleElapsedMs(
                realElapsedMs,
                latestAnimationSpeed.value,
                LaunchMotionSpec.ANIMATION_DURATION_MS,
            )
            if (!animationCompleted) {
                animationCompleted = LaunchScreenGate.completeIfAnimationFinished(elapsedMs) {
                    latestBeginExit.value.invoke()
                }
            }
        } while (LaunchScreenGate.shouldContinueAnimation(
                elapsedMs,
                latestIsExiting.value,
                latestIsDragging.value,
            ))
    }

    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val minimumSwipeDistancePx = with(density) { 72.dp.toPx() }
    val latestMinimumSwipeDistancePx = rememberUpdatedState(minimumSwipeDistancePx)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = screenOffsetYpx }
            .background(colors.background)
            .pointerInput(Unit) {
                var dragInProgress = false
                fun settleCancelledDrag() {
                    if (!dragInProgress) return
                    val release = LaunchScreenGesture.cancelDrag(
                        frame = gestureFrame,
                        currentExitTarget = latestIsExiting.value,
                        screenHeightPx = size.height.toFloat(),
                    )
                    screenOffsetYpx = release.screenOffsetYpx
                    isExiting = release.targetExiting
                    isDragging = release.isDragging
                    dragInProgress = false
                }

                try {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragInProgress = true
                            gestureFrame = LaunchScreenGesture.beginDrag(screenOffsetYpx)
                            isDragging = true
                        },
                        onVerticalDrag = { _, dragAmount ->
                            gestureFrame = LaunchScreenGesture.dragBy(
                                frame = gestureFrame,
                                deltaYpx = dragAmount,
                                screenHeightPx = size.height.toFloat(),
                            )
                            screenOffsetYpx = gestureFrame.screenOffsetYpx
                        },
                        onDragEnd = {
                            val release = LaunchScreenGesture.finishDrag(
                                frame = gestureFrame,
                                currentExitTarget = latestIsExiting.value,
                                minimumDistancePx = latestMinimumSwipeDistancePx.value,
                                screenHeightPx = size.height.toFloat(),
                            )
                            screenOffsetYpx = release.screenOffsetYpx
                            isExiting = release.targetExiting
                            isDragging = release.isDragging
                            dragInProgress = false
                        },
                        onDragCancel = { settleCancelledDrag() },
                    )
                } finally {
                    settleCancelledDrag()
                }
            },
    ) {
        val screenHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(0f)
        LaunchedEffect(isExiting, isDragging, screenHeightPx) {
            if (isDragging || screenHeightPx <= 0f) return@LaunchedEffect

            val targetOffsetYpx = if (isExiting) -screenHeightPx else 0f
            val startOffsetYpx = screenOffsetYpx
            val distanceYpx = targetOffsetYpx - startOffsetYpx
            if (abs(distanceYpx) < 0.5f) {
                screenOffsetYpx = targetOffsetYpx
                if (isExiting && !completionDelivered) {
                    completionDelivered = true
                    latestOnContinue.value.invoke()
                }
                return@LaunchedEffect
            }

            val distanceFraction = (abs(distanceYpx) / screenHeightPx).coerceIn(0f, 1f)
            val transitionDurationMs =
                (LaunchMotionSpec.EXIT_DURATION_MS * distanceFraction).toLong().coerceAtLeast(1L)
            val startNanos = withFrameNanos { it }
            var transitionElapsedMs = 0L
            while (transitionElapsedMs < transitionDurationMs) {
                val frameNanos = withFrameNanos { it }
                val realElapsedMs = (frameNanos - startNanos) / 1_000_000L
                transitionElapsedMs = LaunchAnimationSpeed.scaleElapsedMs(
                    realElapsedMs,
                    latestAnimationSpeed.value,
                    transitionDurationMs,
                )
                val progress = (transitionElapsedMs.toFloat() / transitionDurationMs).coerceIn(0f, 1f)
                screenOffsetYpx = startOffsetYpx + distanceYpx * progress
            }
            screenOffsetYpx = targetOffsetYpx
            if (isExiting && !completionDelivered) {
                completionDelivered = true
                latestOnContinue.value.invoke()
            }
        }

        val artworkWidth = minOf(maxWidth, maxHeight * LaunchMotionSpec.DESIGN_ASPECT_RATIO)
        val artworkHeight = artworkWidth / LaunchMotionSpec.DESIGN_ASPECT_RATIO
        val screenProgress = if (screenHeightPx > 0f) {
            (-screenOffsetYpx / screenHeightPx).coerceIn(0f, 1f)
        } else {
            0f
        }
        val artworkLagElapsedMs = (screenProgress * LaunchMotionSpec.EXIT_DURATION_MS).toLong()
        val artworkLagOffsetY = LaunchMotionSpec.exitArtworkLagOffsetYAt(artworkLagElapsedMs)

        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .width(artworkWidth)
                .height(artworkHeight)
                .graphicsLayer { translationY = artworkLagOffsetY },
        ) {
            drawLaunchScreenArt(
                elapsedMs = elapsedMs,
                background = colors.background,
                outline = colors.outline,
                characterFill = colors.onBackground,
                secondary = colors.secondary,
            )
        }

        Text(
            text = "NoMute",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
            color = colors.onBackground,
            fontFamily = FontFamily.Serif,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
