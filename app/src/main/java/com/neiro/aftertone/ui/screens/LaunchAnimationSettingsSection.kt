package com.neiro.aftertone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neiro.aftertone.ui.components.ActionPill
import com.neiro.aftertone.ui.theme.AftertoneAccent
import com.neiro.aftertone.ui.theme.AftertoneMuted
import com.neiro.aftertone.ui.theme.AftertoneOutline
import com.neiro.aftertone.ui.theme.AftertoneSurface
import com.neiro.aftertone.ui.theme.AftertoneSurfaceHigh
import com.neiro.aftertone.ui.theme.AftertoneText
import kotlin.math.roundToLong

@Composable
internal fun LaunchAnimationSettingsSection(
    speed: Float,
    onSpeedSelected: (Float) -> Unit,
) {
    val selectedSpeed = LaunchAnimationSpeed.normalize(speed)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "АНИМАЦИЯ ЗАПУСКА",
            color = AftertoneMuted,
            style = MaterialTheme.typography.labelMedium,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = AftertoneSurface,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = AftertoneOutline.copy(alpha = 0.78f),
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Скорость анимации",
                            color = AftertoneText,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "При запуске и разблокировке",
                            color = AftertoneMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AftertoneSurfaceHigh,
                    ) {
                        Text(
                            text = LaunchAnimationSpeed.label(selectedSpeed),
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                            color = AftertoneAccent,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Slider(
                    value = selectedSpeed,
                    onValueChange = { onSpeedSelected(LaunchAnimationSpeed.normalize(it)) },
                    valueRange = LaunchAnimationSpeed.OPTIONS.first()..LaunchAnimationSpeed.OPTIONS.last(),
                    steps = LaunchAnimationSpeed.OPTIONS.size - 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = "Скорость анимации"
                            stateDescription = LaunchAnimationSpeed.label(selectedSpeed)
                        },
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    LaunchAnimationSpeed.OPTIONS.forEach { option ->
                        Text(
                            text = LaunchAnimationSpeed.label(option),
                            modifier = Modifier.weight(1f),
                            color = if (option == selectedSpeed) AftertoneAccent else AftertoneMuted,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Text(
            text = "ПРЕДПРОСМОТР",
            color = AftertoneMuted,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        LaunchAnimationPreviewCard(speed = selectedSpeed)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = AftertoneMuted,
                modifier = Modifier.width(18.dp).height(18.dp),
            )
            Text(
                text = "Музыка не включается. Предпросмотр можно остановить в любой момент.",
                color = AftertoneMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun LaunchAnimationPreviewCard(speed: Float) {
    var isPlaying by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    val currentSpeed by rememberUpdatedState(LaunchAnimationSpeed.normalize(speed))

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var animationElapsedMs = elapsedMs
        var previousFrameNanos = withFrameNanos { it }
        while (animationElapsedMs < LaunchMotionSpec.ANIMATION_DURATION_MS) {
            val frameNanos = withFrameNanos { it }
            val frameElapsedMs = ((frameNanos - previousFrameNanos) / 1_000_000L).coerceAtLeast(0L)
            animationElapsedMs = (
                animationElapsedMs + LaunchAnimationSpeed.scaleElapsedMs(
                    frameElapsedMs,
                    currentSpeed,
                    LaunchMotionSpec.ANIMATION_DURATION_MS,
                )
            ).coerceAtMost(LaunchMotionSpec.ANIMATION_DURATION_MS)
            elapsedMs = animationElapsedMs
            previousFrameNanos = frameNanos
        }
        elapsedMs = 0L
        isPlaying = false
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AftertoneSurface,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = AftertoneOutline.copy(alpha = 0.78f),
        ),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            val availableWidthDp = maxWidth.value
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val artworkWidth = LaunchAnimationPreviewLayout.artworkWidthDp(availableWidthDp).dp
                LaunchAnimationPreviewArtwork(
                    elapsedMs = elapsedMs,
                    artworkWidth = artworkWidth,
                    artworkHeight = LaunchAnimationPreviewLayout.artworkHeightDp(artworkWidth.value).dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Заставка NoMute",
                        color = AftertoneText,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Та же анимация на выбранной скорости.",
                        color = AftertoneMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(2.dp))
                    ActionPill(
                        label = if (isPlaying) "Остановить" else "Показать пример",
                        onClick = {
                            if (isPlaying) {
                                isPlaying = false
                                elapsedMs = 0L
                            } else {
                                elapsedMs = 0L
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isPlaying) AftertoneAccent else AftertoneOutline),
                        )
                        Text(
                            text = if (isPlaying) {
                                "Предпросмотр · ${LaunchAnimationSpeed.label(speed)}"
                            } else {
                                "Только заставка"
                            },
                            color = if (isPlaying) AftertoneAccent else AftertoneMuted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchAnimationPreviewArtwork(
    elapsedMs: Long,
    artworkWidth: Dp,
    artworkHeight: Dp,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier = Modifier
            .width(artworkWidth)
            .height(artworkHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background),
    ) {
        val artworkWidth = minOf(maxWidth, maxHeight * LaunchMotionSpec.DESIGN_ASPECT_RATIO)
        val artworkHeight = artworkWidth / LaunchMotionSpec.DESIGN_ASPECT_RATIO
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .width(artworkWidth)
                .height(artworkHeight),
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
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 7.dp),
            color = colors.onBackground,
            fontFamily = FontFamily.Serif,
            fontSize = 5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Продолжить",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
            color = colors.onBackground,
            fontFamily = FontFamily.Serif,
            fontSize = 4.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
