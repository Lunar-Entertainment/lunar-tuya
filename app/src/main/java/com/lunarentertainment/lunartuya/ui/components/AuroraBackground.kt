package com.lunarentertainment.lunartuya.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.lunarentertainment.lunartuya.ui.theme.LunarCyan
import com.lunarentertainment.lunartuya.ui.theme.LunarMagenta
import com.lunarentertainment.lunartuya.ui.theme.LunarViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuroraBackground(
    ambientColors: List<Color>,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val targetA = ambientColors.getOrElse(0) { LunarViolet }
    val targetB = ambientColors.getOrElse(1) { ambientColors.firstOrNull() ?: LunarCyan }
    val targetC = ambientColors.getOrElse(2) { ambientColors.getOrNull(0) ?: LunarMagenta }

    val colorA by animateColorAsState(
        targetValue = targetA,
        animationSpec = tween(durationMillis = 700),
        label = "aurora_color_a"
    )
    val colorB by animateColorAsState(
        targetValue = targetB,
        animationSpec = tween(durationMillis = 700),
        label = "aurora_color_b"
    )
    val colorC by animateColorAsState(
        targetValue = targetC,
        animationSpec = tween(durationMillis = 700),
        label = "aurora_color_c"
    )

    val transition = rememberInfiniteTransition(label = "aurora_mesh")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_phase"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060810),
                        Color(0xFF0A0E1B),
                        Color(0xFF070912)
                    )
                )
            )

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val centerA = Offset(
                x = w * (0.22f + 0.14f * cos(phase)),
                y = h * (0.16f + 0.08f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colorA.copy(alpha = 0.24f), Color.Transparent),
                    center = centerA,
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = centerA
            )

            val centerB = Offset(
                x = w * (0.78f - 0.15f * sin(phase * 0.85f)),
                y = h * (0.36f + 0.10f * cos(phase * 0.85f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colorB.copy(alpha = 0.20f), Color.Transparent),
                    center = centerB,
                    radius = w * 0.80f
                ),
                radius = w * 0.80f,
                center = centerB
            )

            val centerC = Offset(
                x = w * (0.48f + 0.18f * sin(phase * 1.1f)),
                y = h * (0.78f - 0.08f * cos(phase * 1.1f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colorC.copy(alpha = 0.16f), Color.Transparent),
                    center = centerC,
                    radius = w * 0.90f
                ),
                radius = w * 0.90f,
                center = centerC
            )
        }
        content()
    }
}
