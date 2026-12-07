package com.lunarentertainment.lunartuya.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.ui.theme.toComposeColor
import kotlin.math.min

@Composable
fun AnimatedGradientRing(
    colors: List<Long>,
    speed: Float,
    smoothness: Float,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    val latestSpeed by rememberUpdatedState(speed.coerceIn(0f, 1f))
    var rotationDegrees by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameTimeNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameTimeNanos != 0L) {
                    val dtSeconds = (frameNanos - lastFrameTimeNanos) / 1_000_000_000f
                    val degreesPerSecond = 24f + latestSpeed * 180f
                    rotationDegrees = (rotationDegrees + dtSeconds * degreesPerSecond) % 360f
                }
                lastFrameTimeNanos = frameNanos
            }
        }
    }

    val safeColors = if (colors.size >= 2) colors else listOf(0xFF7B61FFL, 0xFF00E5FFL)
    val stops = remember(safeColors, smoothness) {
        buildSmoothnessStops(safeColors, smoothness.coerceIn(0f, 1f))
    }

    Box(
        modifier = modifier.size(196.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidth = 22.dp.toPx()
            val ringRadius = (min(size.width, size.height) - strokeWidth) / 2f - 10.dp.toPx()
            val sweepBrush = Brush.sweepGradient(
                colorStops = stops.toTypedArray(),
                center = center
            )

            rotate(degrees = rotationDegrees, pivot = center) {
                drawCircle(
                    brush = sweepBrush,
                    radius = ringRadius + 4.dp.toPx(),
                    center = center,
                    alpha = 0.24f,
                    style = Stroke(width = strokeWidth + 16.dp.toPx(), cap = StrokeCap.Round)
                )

                drawCircle(
                    brush = sweepBrush,
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            val innerRadius = (ringRadius - strokeWidth / 2f - 6.dp.toPx()).coerceAtLeast(1f)
            drawCircle(
                color = Color(0xFF0C1020).copy(alpha = 0.88f),
                radius = innerRadius,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                radius = innerRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        centerContent()
    }
}

private fun buildSmoothnessStops(
    colors: List<Long>,
    smoothness: Float
): List<Pair<Float, Color>> {
    val n = colors.size
    val boundary = ColorUtils.lerpArgb(colors.last(), colors.first(), 0.5f).toComposeColor()
    val plateau = ((1f - smoothness).coerceIn(0f, 1f)) * (0.72f / n)
    val halfP = plateau / 2f

    return buildList {
        add(0f to boundary)
        colors.forEachIndexed { index, argb ->
            val mid = (index + 0.5f) / n
            val composeColor = argb.toComposeColor()
            if (halfP > 0.002f) {
                add((mid - halfP) to composeColor)
                add((mid + halfP) to composeColor)
            } else {
                add(mid to composeColor)
            }
        }
        add(1f to boundary)
    }
}
