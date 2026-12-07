package com.lunarentertainment.lunartuya.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorUtilsTest {
    @Test
    fun kelvinToArgb_warmAt2000K_andCoolAt6500K() {
        val warm = ColorUtils.kelvinToArgb(2000)
        val cool = ColorUtils.kelvinToArgb(6500)

        val warmR = (warm ushr 16) and 0xFFL
        val warmG = (warm ushr 8) and 0xFFL
        val warmB = warm and 0xFFL

        val coolR = (cool ushr 16) and 0xFFL
        val coolG = (cool ushr 8) and 0xFFL
        val coolB = cool and 0xFFL

        assertTrue("Expected warm R > G at 2000K", warmR > warmG)
        assertTrue("Expected warm G > B at 2000K", warmG > warmB)
        assertTrue("Expected cool blue much higher than warm blue", coolB > warmB + 200)
        assertTrue("Expected cool channels high at 6500K", coolR >= 245 && coolG >= 245 && coolB >= 245)
    }

    @Test
    fun hsvRoundTrip_preservesHueAndSaturation() {
        val hues = listOf(0f, 60f, 120f, 180f, 240f, 300f)
        for (hue in hues) {
            val argb = ColorUtils.hsvToArgb(hue = hue, saturation = 1f, value = 1f)
            val hsv = ColorUtils.argbToHsv(argb)
            assertEquals(hue, hsv[0], 1.5f)
            assertEquals(1f, hsv[1], 0.02f)
            assertEquals(1f, hsv[2], 0.02f)
        }
    }

    @Test
    fun lerpArgb_returnsEndpointsAndMidpoint() {
        val black = 0xFF000000L
        val white = 0xFFFFFFFFL
        assertEquals(black, ColorUtils.lerpArgb(black, white, 0f))
        assertEquals(white, ColorUtils.lerpArgb(black, white, 1f))

        val mid = ColorUtils.lerpArgb(0xFF000000L, 0xFFFEFEFEL, 0.5f)
        assertEquals(0xFF7F7F7FL, mid)
    }

    @Test
    fun formatHex_formatsSixUppercaseHexDigits() {
        assertEquals("#7B61FF", ColorUtils.formatHex(0xFF7B61FFL))
        assertEquals("#00E5FF", ColorUtils.formatHex(0xFF00E5FFL))
    }
}
