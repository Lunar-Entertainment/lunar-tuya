package com.lunarentertainment.lunartuya.data.tuya

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TuyaDpCodecTest {

    @Test
    fun encodeAndDecodeColourDataV2_roundTripsHsv() {
        val redHex = TuyaDpCodec.encodeColourDataV2(hue = 0f, saturation = 1f, value = 1f)
        assertEquals("000003e803e8", redHex)

        val cyanHex = TuyaDpCodec.encodeColourDataV2(hue = 180f, saturation = 1f, value = 0.5f)
        assertEquals("00b403e801f4", cyanHex)

        val decoded = TuyaDpCodec.decodeColourDataV2(cyanHex)
        assertNotNull(decoded)
        assertEquals(180f, decoded!![0], 0.5f)
        assertEquals(1f, decoded[1], 0.01f)
        assertEquals(0.5f, decoded[2], 0.01f)
    }

    @Test
    fun encodeColourDataV2_enforcesMinimumValueOf10() {
        val minHex = TuyaDpCodec.encodeColourDataV2(hue = 240f, saturation = 0.8f, value = 0f)
        assertEquals("00f00320000a", minHex)
    }

    @Test
    fun brightnessAndKelvinConversions_handleV2AndV1Ranges() {
        assertEquals(1000, TuyaDpCodec.brightnessToTuya(1f, isV2 = true))
        assertEquals(10, TuyaDpCodec.brightnessToTuya(0f, isV2 = true))
        assertEquals(255, TuyaDpCodec.brightnessToTuya(1f, isV2 = false))
        assertEquals(25, TuyaDpCodec.brightnessToTuya(0f, isV2 = false))

        assertEquals(0, TuyaDpCodec.kelvinToTuya(2000, isV2 = true))
        assertEquals(1000, TuyaDpCodec.kelvinToTuya(6500, isV2 = true))
        assertEquals(2000, TuyaDpCodec.tuyaToKelvin(0, isV2 = true))
        assertEquals(6500, TuyaDpCodec.tuyaToKelvin(1000, isV2 = true))
        assertEquals(4250, TuyaDpCodec.tuyaToKelvin(500, isV2 = true))
    }

    @Test
    fun resolveMapping_usesSchemaIdsWhenProvidedAndFallsBackToDefaults() {
        val customMapping = TuyaDpCodec.resolveMapping(
            mapOf(
                "switch_led" to "1",
                "work_mode" to "2",
                "bright_value" to "3",
                "temp_value" to "4",
                "colour_data" to "5"
            )
        )
        assertEquals("1", customMapping.switchDpId)
        assertEquals("2", customMapping.workModeDpId)
        assertEquals("3", customMapping.brightDpId)
        assertEquals("4", customMapping.tempDpId)
        assertEquals("5", customMapping.colourDpId)
        assertEquals(false, customMapping.isV2Brightness)
        assertEquals(false, customMapping.isV2Temp)
        assertEquals(false, customMapping.isV2Colour)

        val defaultMapping = TuyaDpCodec.resolveMapping(emptyMap())
        assertEquals("20", defaultMapping.switchDpId)
        assertEquals("22", defaultMapping.brightDpId)
        assertEquals("24", defaultMapping.colourDpId)
        assertEquals(true, defaultMapping.isV2Colour)
    }

    @Test
    fun dpJsonBuilders_includeExpectedTuyaDpIdsAndValues() {
        val mapping = DeviceDpMapping()
        assertEquals("""{"20":true}""", TuyaDpCodec.buildPowerDpsJson(true, mapping))
        assertEquals("""{"22":500}""", TuyaDpCodec.buildBrightnessDpsJson(0.5f, mapping))

        val kelvinJson = TuyaDpCodec.buildKelvinDpsJson(4250, 0.8f, mapping, turnOn = true)
        assertTrue(kelvinJson.contains(""""20":true"""))
        assertTrue(kelvinJson.contains(""""21":"white""""))
        assertTrue(kelvinJson.contains(""""22":800"""))
        assertTrue(kelvinJson.contains(""""23":500"""))

        val colorJson = TuyaDpCodec.buildColorDpsJson(180f, 1f, 0.9f, mapping, turnOn = true)
        assertTrue(colorJson.contains(""""20":true"""))
        assertTrue(colorJson.contains(""""21":"colour""""))
        assertTrue(colorJson.contains(""""24":"00b403e80384""""))
    }

    @Test
    fun encodeColourDataV2_wrapsNear360HueToZero() {
        val encoded = TuyaDpCodec.encodeColourDataV2(hue = 359.8f, saturation = 1f, value = 1f)
        assertEquals("000003e803e8", encoded)
    }

    @Test
    fun applyDpsToDevice_clearsActiveGradientWhenSwitchedOff() {
        val gradient = com.lunarentertainment.lunartuya.domain.model.GradientLoop(
            id = "g1",
            name = "Aurora",
            colors = listOf(0xFF7B61FFL, 0xFF00E5FFL),
            speed = 0.5f,
            smoothness = 0.9f
        )
        val device = com.lunarentertainment.lunartuya.domain.model.LightDevice(
            id = "dev_1",
            name = "Lamp",
            roomId = "room_1",
            roomName = "Living",
            type = com.lunarentertainment.lunartuya.domain.model.DeviceType.BULB,
            isOn = true,
            brightness = 0.85f,
            kelvin = 4000,
            colorArgb = 0xFF7B61FFL,
            mode = com.lunarentertainment.lunartuya.domain.model.LightColorMode.GRADIENT_LOOP,
            activeGradient = gradient
        )

        val updated = TuyaDpCodec.applyDpsToDevice(device, mapOf("20" to false), DeviceDpMapping())
        assertEquals(false, updated.isOn)
        assertEquals(null, updated.activeGradient)
        assertEquals(com.lunarentertainment.lunartuya.domain.model.LightColorMode.COLOR, updated.mode)
    }
}
