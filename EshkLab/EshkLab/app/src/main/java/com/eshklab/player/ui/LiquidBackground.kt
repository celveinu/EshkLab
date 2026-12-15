package com.eshklab.player.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Slow-moving blurred colour blobs that sit behind the glass panels. */
@Composable
fun LiquidBackground(
    modifier: Modifier = Modifier,
    blobColors: List<Color> = listOf(
        Color(0xFF7C4DFF),
        Color(0xFF00E5FF),
        Color(0xFFFF4081),
        Color(0xFF3D5AFE),
    ),
    content: @Composable BoxScope.() -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "blobs")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF070712))) {
        Canvas(modifier = Modifier.fillMaxSize().blur(70.dp)) {
            val angle = phase * 2f * PI.toFloat()
            blobColors.forEachIndexed { i, color ->
                val offsetAngle = angle + i * (PI.toFloat() / 2f)
                val cx = size.width * (0.5f + 0.35f * cos(offsetAngle * (1 + i * 0.3f)))
                val cy = size.height * (0.5f + 0.35f * sin(offsetAngle * (1 + i * 0.2f)))
                drawCircle(
                    color = color.copy(alpha = 0.75f),
                    radius = size.minDimension * (0.35f + 0.05f * i),
                    center = Offset(cx, cy),
                )
            }
        }
        content()
    }
}
