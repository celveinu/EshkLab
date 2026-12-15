package com.eshklab.player.ui

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object LiquidDefaults {
    val blobs: List<Color> = listOf(
        Color(0xFF7C4DFF),
        Color(0xFF00E5FF),
        Color(0xFFFF4081),
        Color(0xFF3D5AFE),
    )
}

@Composable
private fun animatedBlob(target: Color): Color =
    animateColorAsState(targetValue = target, animationSpec = tween(1600), label = "blob").value

/** Slow-moving blurred colour blobs behind the glass. Colours glide when the song changes. */
@Composable
fun LiquidBackground(
    modifier: Modifier = Modifier,
    blobColors: List<Color> = LiquidDefaults.blobs,
    content: @Composable BoxScope.() -> Unit,
) {
    val defaults = LiquidDefaults.blobs
    val colors = listOf(
        animatedBlob(blobColors.getOrElse(0) { defaults[0] }),
        animatedBlob(blobColors.getOrElse(1) { defaults[1] }),
        animatedBlob(blobColors.getOrElse(2) { defaults[2] }),
        animatedBlob(blobColors.getOrElse(3) { defaults[3] }),
    )

    val transition = rememberInfiniteTransition(label = "blobs")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF070712))) {
        Canvas(modifier = Modifier.fillMaxSize().blur(80.dp)) {
            val angle = phase * 2f * PI.toFloat()
            colors.forEachIndexed { i, color ->
                val a = angle + i * (PI.toFloat() / 2f)
                val cx = size.width * (0.5f + 0.38f * cos(a * (1 + i * 0.25f)))
                val cy = size.height * (0.5f + 0.38f * sin(a * (1 + i * 0.15f)))
                drawCircle(
                    color = color.copy(alpha = 0.85f),
                    radius = size.minDimension * (0.38f + 0.05f * i),
                    center = Offset(cx, cy),
                )
            }
        }
        // Darkens the lower part so text and controls stay readable.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33070712), Color(0x99070712))
                    )
                )
        )
        content()
    }
}
