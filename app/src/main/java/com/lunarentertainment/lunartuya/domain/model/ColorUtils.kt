package com.lunarentertainment.lunartuya.domain.model

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

object ColorUtils {
    fun kelvinToArgb(kelvin: Int): Long {
        val temp = kelvin.coerceIn(2000, 6500) / 100.0

        val red = if (temp <= 66.0) {
            255.0
        } else {
            329.698727446 * (temp - 60.0).pow(-0.1332047592)
        }

        val green = if (temp <= 66.0) {
            99.4708025861 * ln(temp) - 161.1195681661
        } else {
            288.1221695283 * (temp - 60.0).pow(-0.0755148492)
        }

        val blue = when {
            temp >= 66.0 -> 255.0
            temp <= 19.0 -> 0.0
            else -> 138.5177312231 * ln(temp - 10.0) - 305.0447927307
        }

        val r = red.roundToInt().coerceIn(0, 255).toLong()
        val g = green.roundToInt().coerceIn(0, 255).toLong()
        val b = blue.roundToInt().coerceIn(0, 255).toLong()

        return 0xFF000000L or (r shl 16) or (g shl 8) or b
    }

    fun hsvToArgb(hue: Float, saturation: Float, value: Float = 1f): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)

        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c

        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()

        return 0xFF000000L or (r shl 16) or (g shl 8) or b
    }

    fun argbToHsv(argb: Long): FloatArray {
        val r = ((argb ushr 16) and 0xFFL) / 255f
        val g = ((argb ushr 8) and 0xFFL) / 255f
        val b = (argb and 0xFFL) / 255f

        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min

        val hue = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val saturation = if (max == 0f) 0f else delta / max
        return floatArrayOf(hue, saturation, max)
    }

    fun lerpArgb(start: Long, end: Long, fraction: Float): Long {
        val t = fraction.coerceIn(0f, 1f)
        val a1 = ((start ushr 24) and 0xFFL).toFloat()
        val r1 = ((start ushr 16) and 0xFFL).toFloat()
        val g1 = ((start ushr 8) and 0xFFL).toFloat()
        val b1 = (start and 0xFFL).toFloat()

        val a2 = ((end ushr 24) and 0xFFL).toFloat()
        val r2 = ((end ushr 16) and 0xFFL).toFloat()
        val g2 = ((end ushr 8) and 0xFFL).toFloat()
        val b2 = (end and 0xFFL).toFloat()

        val a = (a1 + (a2 - a1) * t).roundToInt().coerceIn(0, 255).toLong()
        val r = (r1 + (r2 - r1) * t).roundToInt().coerceIn(0, 255).toLong()
        val g = (g1 + (g2 - g1) * t).roundToInt().coerceIn(0, 255).toLong()
        val b = (b1 + (b2 - b1) * t).roundToInt().coerceIn(0, 255).toLong()

        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun formatHex(argb: Long): String {
        val hex = (argb and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')
        return "#$hex"
    }
}
