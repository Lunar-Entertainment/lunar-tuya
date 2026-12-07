package com.lunarentertainment.lunartuya.service

import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong

object GradientInterpolator {
    const val MIN_THROTTLE_MS = 600L
    const val MAX_THROTTLE_MS = 1000L

    data class InterpolatedHsv(
        val hue: Float,
        val saturation: Float,
        val value: Float,
        val argb: Long
    )

    fun computeThrottleIntervalMs(speed: Float): Long {
        val s = speed.coerceIn(0f, 1f)
        return (MAX_THROTTLE_MS - (s * (MAX_THROTTLE_MS - MIN_THROTTLE_MS)).roundToLong())
            .coerceIn(MIN_THROTTLE_MS, MAX_THROTTLE_MS)
    }

    fun computePhaseStep(speed: Float, intervalMs: Long): Float {
        val cycleSeconds = 28f - speed.coerceIn(0f, 1f) * 22f
        val intervalSeconds = intervalMs.coerceAtLeast(1L) / 1000f
        return (intervalSeconds / cycleSeconds).coerceIn(0.01f, 0.25f)
    }

    fun sample(
        colors: List<Long>,
        phase: Float,
        smoothness: Float,
        brightness: Float = 1f
    ): InterpolatedHsv {
        val safeColors = if (colors.isNotEmpty()) colors else listOf(0xFF7B61FFL, 0xFF00E5FFL)
        val clampedValue = brightness.coerceIn(0.05f, 1f)

        if (safeColors.size == 1) {
            val hsv = ColorUtils.argbToHsv(safeColors.first())
            val argb = ColorUtils.hsvToArgb(hsv[0], hsv[1], 1f)
            return InterpolatedHsv(hsv[0], hsv[1], clampedValue, argb)
        }

        val wrappedPhase = ((phase % 1f) + 1f) % 1f
        val scaled = wrappedPhase * safeColors.size
        val index = scaled.toInt().coerceIn(0, safeColors.lastIndex)
        val nextIndex = (index + 1) % safeColors.size
        val localFraction = scaled - index

        val shapedFraction = shapeFraction(localFraction, smoothness.coerceIn(0f, 1f))
        val hsvA = ColorUtils.argbToHsv(safeColors[index])
        val hsvB = ColorUtils.argbToHsv(safeColors[nextIndex])

        val hue = interpolateHue(hsvA[0], hsvB[0], shapedFraction)
        val sat = hsvA[1] + (hsvB[1] - hsvA[1]) * shapedFraction
        val argb = ColorUtils.hsvToArgb(hue = hue, saturation = sat, value = 1f)

        return InterpolatedHsv(
            hue = hue,
            saturation = sat.coerceIn(0f, 1f),
            value = clampedValue,
            argb = argb
        )
    }

    private fun interpolateHue(startHue: Float, endHue: Float, fraction: Float): Float {
        var delta = endHue - startHue
        while (delta > 180f) delta -= 360f
        while (delta < -180f) delta += 360f
        return (((startHue + delta * fraction) % 360f) + 360f) % 360f
    }

    private fun shapeFraction(t: Float, smoothness: Float): Float {
        // Low smoothness holds each stop longer before transitioning quickly;
        // high smoothness blends smoothly via cosine easing.
        val plateauHalf = (1f - smoothness) * 0.36f
        return when {
            t <= plateauHalf -> 0f
            t >= 1f - plateauHalf -> 1f
            else -> {
                val normalized = (t - plateauHalf) / (1f - 2f * plateauHalf)
                val eased = (0.5f - 0.5f * cos(normalized * PI).toFloat())
                val linear = normalized
                linear + (eased - linear) * smoothness
            }
        }
    }
}
