package com.lunarentertainment.lunartuya.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.ui.theme.toComposeColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun ColorWheelPicker(
    colors: List<Long>,
    selectedIndex: Int,
    onSelectStop: (Int) -> Unit,
    onColorChanged: (index: Int, argb: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestColors by rememberUpdatedState(colors)
    val latestSelected by rememberUpdatedState(selectedIndex)
    val latestOnSelectStop by rememberUpdatedState(onSelectStop)
    val latestOnColorChanged by rememberUpdatedState(onColorChanged)
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                val handleHitRadiusPx = 34.dp.toPx()
                val handlePaddingPx = 22.dp.toPx()

                fun pointToArgb(position: Offset, center: Offset, wheelRadius: Float): Long {
                    val dx = position.x - center.x
                    val dy = position.y - center.y
                    val dist = hypot(dx, dy).coerceAtMost(wheelRadius)
                    val sat = (dist / wheelRadius).coerceIn(0.05f, 1f)
                    val angleDeg = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                    return ColorUtils.hsvToArgb(hue = angleDeg, saturation = sat, value = 1f)
                }

                fun stopOffset(argb: Long, center: Offset, wheelRadius: Float): Offset {
                    val hsv = ColorUtils.argbToHsv(argb)
                    val rad = Math.toRadians(hsv[0].toDouble())
                    val dist = hsv[1].coerceIn(0f, 1f) * wheelRadius
                    return Offset(
                        x = center.x + (cos(rad) * dist).toFloat(),
                        y = center.y + (sin(rad) * dist).toFloat()
                    )
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val wheelRadius = (min(size.width, size.height) / 2f - handlePaddingPx)
                        .coerceAtLeast(1f)

                    val currentList = latestColors
                    var closestIdx = -1
                    var closestDist = Float.MAX_VALUE
                    currentList.forEachIndexed { idx, argb ->
                        val pos = stopOffset(argb, center, wheelRadius)
                        val d = hypot(down.position.x - pos.x, down.position.y - pos.y)
                        if (d < handleHitRadiusPx && d < closestDist) {
                            closestDist = d
                            closestIdx = idx
                        }
                    }

                    val activeIdx = if (closestIdx >= 0) {
                        latestOnSelectStop(closestIdx)
                        closestIdx
                    } else {
                        latestSelected.coerceIn(0, (currentList.size - 1).coerceAtLeast(0))
                    }

                    if (closestIdx < 0 && currentList.isNotEmpty()) {
                        latestOnColorChanged(activeIdx, pointToArgb(down.position, center, wheelRadius))
                    }
                    down.consume()

                    drag(down.id) { change ->
                        change.consume()
                        if (activeIdx in latestColors.indices) {
                            latestOnColorChanged(
                                activeIdx,
                                pointToArgb(change.position, center, wheelRadius)
                            )
                        }
                    }
                }
            }
    ) {
        val handlePadding = 22.dp.toPx()
        val wheelRadius = (min(size.width, size.height) / 2f - handlePadding).coerceAtLeast(1f)
        val wheelCenter = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFFFF0000),
                    Color(0xFFFFFF00),
                    Color(0xFF00FF00),
                    Color(0xFF00FFFF),
                    Color(0xFF0000FF),
                    Color(0xFFFF00FF),
                    Color(0xFFFF0000)
                ),
                center = wheelCenter
            ),
            radius = wheelRadius,
            center = wheelCenter
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.Transparent),
                center = wheelCenter,
                radius = wheelRadius
            ),
            radius = wheelRadius,
            center = wheelCenter
        )

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.12f)
                )
            ),
            radius = wheelRadius,
            center = wheelCenter,
            style = Stroke(width = 1.5.dp.toPx())
        )

        colors.forEachIndexed { index, argb ->
            val hsv = ColorUtils.argbToHsv(argb)
            val rad = Math.toRadians(hsv[0].toDouble())
            val dist = hsv[1].coerceIn(0f, 1f) * wheelRadius
            val handleCenter = Offset(
                x = wheelCenter.x + (cos(rad) * dist).toFloat(),
                y = wheelCenter.y + (sin(rad) * dist).toFloat()
            )
            val isSelected = index == selectedIndex
            val handleRadius = if (isSelected) 16.dp.toPx() else 13.dp.toPx()
            val stopColor = argb.toComposeColor()

            if (isSelected) {
                drawCircle(
                    color = stopColor.copy(alpha = 0.40f),
                    radius = handleRadius + 7.dp.toPx(),
                    center = handleCenter
                )
            }

            drawCircle(
                color = stopColor,
                radius = handleRadius,
                center = handleCenter
            )

            drawCircle(
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                radius = handleRadius,
                center = handleCenter,
                style = Stroke(width = if (isSelected) 3.dp.toPx() else 2.dp.toPx())
            )

            val luminance = 0.299f * stopColor.red + 0.587f * stopColor.green + 0.114f * stopColor.blue
            val labelLayout = textMeasurer.measure(
                text = "${index + 1}",
                style = TextStyle(
                    color = if (luminance > 0.62f) Color(0xFF0A0D18) else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(
                    x = handleCenter.x - labelLayout.size.width / 2f,
                    y = handleCenter.y - labelLayout.size.height / 2f
                )
            )
        }
    }
}
