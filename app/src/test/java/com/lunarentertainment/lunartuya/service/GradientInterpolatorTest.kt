package com.lunarentertainment.lunartuya.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GradientInterpolatorTest {

    @Test
    fun computeThrottleIntervalMs_staysBetween600And1000Ms() {
        assertEquals(1000L, GradientInterpolator.computeThrottleIntervalMs(0f))
        assertEquals(600L, GradientInterpolator.computeThrottleIntervalMs(1f))
        assertEquals(800L, GradientInterpolator.computeThrottleIntervalMs(0.5f))
        assertEquals(1000L, GradientInterpolator.computeThrottleIntervalMs(-0.5f))
        assertEquals(600L, GradientInterpolator.computeThrottleIntervalMs(1.8f))
    }

    @Test
    fun sample_wrapsHueViaShortestArcAcrossZero() {
        val magentaRed = 0xFFFF002AL // ~350 deg
        val orangeRed = 0xFFFF2A00L  // ~10 deg
        val mid = GradientInterpolator.sample(
            colors = listOf(magentaRed, orangeRed),
            phase = 0.25f, // halfway between stop 0 and stop 1
            smoothness = 1f,
            brightness = 0.9f
        )

        // Shortest arc between ~350 and ~10 passes near 0 / 360, not 180 (cyan)
        assertTrue(
            "Expected hue near 0/360, got ${mid.hue}",
            mid.hue <= 20f || mid.hue >= 340f
        )
        assertEquals(0.9f, mid.value, 0.01f)
    }

    @Test
    fun sample_lowSmoothnessHoldsStopColorLonger() {
        val red = 0xFFFF0000L
        val cyan = 0xFF00FFFFL

        val crispNearStart = GradientInterpolator.sample(
            colors = listOf(red, cyan),
            phase = 0.08f, // 16% into first segment
            smoothness = 0f
        )
        assertEquals(0f, crispNearStart.hue, 1f)
    }
}
