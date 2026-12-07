package com.lunarentertainment.lunartuya.data.tuya

import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.LightColorMode
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import kotlin.math.roundToInt

data class DeviceDpMapping(
    val switchDpId: String = TuyaDpCodec.DEFAULT_SWITCH_DP_ID,
    val workModeDpId: String = TuyaDpCodec.DEFAULT_WORK_MODE_DP_ID,
    val brightDpId: String = TuyaDpCodec.DEFAULT_BRIGHT_DP_ID,
    val tempDpId: String = TuyaDpCodec.DEFAULT_TEMP_DP_ID,
    val colourDpId: String = TuyaDpCodec.DEFAULT_COLOUR_DP_ID,
    val isV2Brightness: Boolean = true,
    val isV2Temp: Boolean = true,
    val isV2Colour: Boolean = true
)

object TuyaDpCodec {
    const val CODE_SWITCH_LED = "switch_led"
    const val CODE_WORK_MODE = "work_mode"
    const val CODE_BRIGHT_V2 = "bright_value_v2"
    const val CODE_BRIGHT_V1 = "bright_value"
    const val CODE_TEMP_V2 = "temp_value_v2"
    const val CODE_TEMP_V1 = "temp_value"
    const val CODE_COLOUR_V2 = "colour_data_v2"
    const val CODE_COLOUR_V1 = "colour_data"

    const val DEFAULT_SWITCH_DP_ID = "20"
    const val DEFAULT_WORK_MODE_DP_ID = "21"
    const val DEFAULT_BRIGHT_DP_ID = "22"
    const val DEFAULT_TEMP_DP_ID = "23"
    const val DEFAULT_COLOUR_DP_ID = "24"

    const val WORK_MODE_WHITE = "white"
    const val WORK_MODE_COLOUR = "colour"

    fun resolveMapping(schemaCodeToId: Map<String, String>): DeviceDpMapping {
        val switchId = schemaCodeToId[CODE_SWITCH_LED]
            ?: schemaCodeToId["switch_1"]
            ?: DEFAULT_SWITCH_DP_ID
        val workModeId = schemaCodeToId[CODE_WORK_MODE] ?: DEFAULT_WORK_MODE_DP_ID

        val brightV2Id = schemaCodeToId[CODE_BRIGHT_V2]
        val brightV1Id = schemaCodeToId[CODE_BRIGHT_V1]
        val isV2Bright = brightV2Id != null || brightV1Id == null
        val brightId = brightV2Id ?: brightV1Id ?: DEFAULT_BRIGHT_DP_ID

        val tempV2Id = schemaCodeToId[CODE_TEMP_V2]
        val tempV1Id = schemaCodeToId[CODE_TEMP_V1]
        val isV2Temp = tempV2Id != null || tempV1Id == null
        val tempId = tempV2Id ?: tempV1Id ?: DEFAULT_TEMP_DP_ID

        val colourV2Id = schemaCodeToId[CODE_COLOUR_V2]
        val colourV1Id = schemaCodeToId[CODE_COLOUR_V1]
        val isV2Colour = colourV2Id != null || colourV1Id == null
        val colourId = colourV2Id ?: colourV1Id ?: DEFAULT_COLOUR_DP_ID

        return DeviceDpMapping(
            switchDpId = switchId,
            workModeDpId = workModeId,
            brightDpId = brightId,
            tempDpId = tempId,
            colourDpId = colourId,
            isV2Brightness = isV2Bright,
            isV2Temp = isV2Temp,
            isV2Colour = isV2Colour
        )
    }

    fun encodeColourDataV2(hue: Float, saturation: Float, value: Float): String {
        val h = (((hue % 360f) + 360f) % 360f).roundToInt() % 360
        val s = (saturation.coerceIn(0f, 1f) * 1000f).roundToInt().coerceIn(0, 1000)
        val v = (value.coerceIn(0f, 1f) * 1000f).roundToInt().coerceIn(10, 1000)
        return h.toHex4() + s.toHex4() + v.toHex4()
    }

    fun encodeColourDataV1(hue: Float, saturation: Float, value: Float): String {
        val h = (((hue % 360f) + 360f) % 360f).roundToInt() % 360
        val s = (saturation.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        val v = (value.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(1, 255)
        val argb = ColorUtils.hsvToArgb(hue = h.toFloat(), saturation = saturation, value = value)
        val rgbHex = (argb and 0xFFFFFFL).toString(16).lowercase().padStart(6, '0')
        return rgbHex + h.toHex4() + s.toHex2() + v.toHex2()
    }

    fun decodeColourDataV2(hex: String): FloatArray? {
        val cleaned = hex.trim()
        return when (cleaned.length) {
            12 -> {
                val h = cleaned.substring(0, 4).toIntOrNull(16) ?: return null
                val s = cleaned.substring(4, 8).toIntOrNull(16) ?: return null
                val v = cleaned.substring(8, 12).toIntOrNull(16) ?: return null
                floatArrayOf(
                    (h % 360).toFloat(),
                    (s / 1000f).coerceIn(0f, 1f),
                    (v / 1000f).coerceIn(0f, 1f)
                )
            }
            14 -> {
                val h = cleaned.substring(6, 10).toIntOrNull(16) ?: return null
                val s = cleaned.substring(10, 12).toIntOrNull(16) ?: return null
                val v = cleaned.substring(12, 14).toIntOrNull(16) ?: return null
                floatArrayOf(
                    (h % 360).toFloat(),
                    (s / 255f).coerceIn(0f, 1f),
                    (v / 255f).coerceIn(0f, 1f)
                )
            }
            else -> null
        }
    }

    fun brightnessToTuya(brightness: Float, isV2: Boolean = true): Int {
        val clamped = brightness.coerceIn(0.01f, 1f)
        return if (isV2) {
            (clamped * 1000f).roundToInt().coerceIn(10, 1000)
        } else {
            (clamped * 255f).roundToInt().coerceIn(25, 255)
        }
    }

    fun tuyaToBrightness(raw: Int, isV2: Boolean = true): Float {
        return if (isV2) {
            (raw / 1000f).coerceIn(0.05f, 1f)
        } else {
            (raw / 255f).coerceIn(0.05f, 1f)
        }
    }

    fun kelvinToTuya(kelvin: Int, isV2: Boolean = true): Int {
        val fraction = ((kelvin.coerceIn(2000, 6500) - 2000) / 4500f).coerceIn(0f, 1f)
        val maxVal = if (isV2) 1000 else 255
        return (fraction * maxVal).roundToInt().coerceIn(0, maxVal)
    }

    fun tuyaToKelvin(raw: Int, isV2: Boolean = true): Int {
        val maxVal = if (isV2) 1000f else 255f
        val fraction = (raw / maxVal).coerceIn(0f, 1f)
        return (2000 + (fraction * 4500f).roundToInt()).coerceIn(2000, 6500)
    }

    fun buildPowerDpsJson(
        isOn: Boolean,
        mapping: DeviceDpMapping = DeviceDpMapping()
    ): String = jsonObject(
        mapping.switchDpId to isOn
    )

    fun buildBrightnessDpsJson(
        brightness: Float,
        mapping: DeviceDpMapping = DeviceDpMapping(),
        turnOn: Boolean = false
    ): String {
        val pairs = buildList {
            if (turnOn) add(mapping.switchDpId to true)
            add(mapping.brightDpId to brightnessToTuya(brightness, mapping.isV2Brightness))
        }
        return jsonObject(*pairs.toTypedArray())
    }

    fun buildKelvinDpsJson(
        kelvin: Int,
        brightness: Float? = null,
        mapping: DeviceDpMapping = DeviceDpMapping(),
        turnOn: Boolean = true
    ): String {
        val pairs = buildList {
            if (turnOn) add(mapping.switchDpId to true)
            add(mapping.workModeDpId to WORK_MODE_WHITE)
            if (brightness != null) {
                add(mapping.brightDpId to brightnessToTuya(brightness, mapping.isV2Brightness))
            }
            add(mapping.tempDpId to kelvinToTuya(kelvin, mapping.isV2Temp))
        }
        return jsonObject(*pairs.toTypedArray())
    }

    fun buildColorDpsJson(
        hue: Float,
        saturation: Float,
        value: Float,
        mapping: DeviceDpMapping = DeviceDpMapping(),
        turnOn: Boolean = true
    ): String {
        val encodedColour = if (mapping.isV2Colour) {
            encodeColourDataV2(hue, saturation, value)
        } else {
            encodeColourDataV1(hue, saturation, value)
        }
        val pairs = buildList {
            if (turnOn) add(mapping.switchDpId to true)
            add(mapping.workModeDpId to WORK_MODE_COLOUR)
            add(mapping.colourDpId to encodedColour)
        }
        return jsonObject(*pairs.toTypedArray())
    }

    fun buildColorDpsJsonFromArgb(
        argb: Long,
        brightness: Float,
        mapping: DeviceDpMapping = DeviceDpMapping(),
        turnOn: Boolean = true
    ): String {
        val hsv = ColorUtils.argbToHsv(argb)
        return buildColorDpsJson(
            hue = hsv[0],
            saturation = hsv[1],
            value = brightness.coerceIn(0.05f, 1f),
            mapping = mapping,
            turnOn = turnOn
        )
    }

    fun applyDpsToDevice(
        device: LightDevice,
        dps: Map<String, Any?>,
        mapping: DeviceDpMapping
    ): LightDevice {
        var isOn = device.isOn
        var mode = device.mode
        var brightness = device.brightness
        var kelvin = device.kelvin
        var colorArgb = device.colorArgb
        var activeGradient = device.activeGradient

        (dps[mapping.switchDpId] as? Boolean)?.let { switchedOn ->
            isOn = switchedOn
            if (!switchedOn) {
                activeGradient = null
                if (mode == LightColorMode.GRADIENT_LOOP) {
                    mode = LightColorMode.COLOR
                }
            }
        }

        when (dps[mapping.workModeDpId] as? String) {
            WORK_MODE_WHITE -> {
                mode = LightColorMode.WHITE_KELVIN
                activeGradient = null
            }
            WORK_MODE_COLOUR -> {
                if (mode != LightColorMode.GRADIENT_LOOP) {
                    mode = LightColorMode.COLOR
                }
            }
        }

        (dps[mapping.brightDpId] as? Number)?.let { brightNum ->
            brightness = tuyaToBrightness(brightNum.toInt(), mapping.isV2Brightness)
        }

        (dps[mapping.tempDpId] as? Number)?.let { tempNum ->
            kelvin = tuyaToKelvin(tempNum.toInt(), mapping.isV2Temp)
        }

        (dps[mapping.colourDpId] as? String)?.let { hex ->
            decodeColourDataV2(hex)?.let { hsv ->
                colorArgb = ColorUtils.hsvToArgb(hsv[0], hsv[1], 1f)
                if (mode == LightColorMode.COLOR) {
                    brightness = hsv[2].coerceIn(0.05f, 1f)
                }
            }
        }

        return device.copy(
            isOn = isOn,
            mode = mode,
            brightness = brightness,
            kelvin = kelvin,
            colorArgb = colorArgb,
            activeGradient = activeGradient
        )
    }

    private fun jsonObject(vararg entries: Pair<String, Any>): String {
        val body = entries.joinToString(separator = ",") { (k, v) ->
            val escapedKey = "\"${escapeJson(k)}\""
            val encodedValue = when (v) {
                is Boolean, is Number -> v.toString()
                else -> "\"${escapeJson(v.toString())}\""
            }
            "$escapedKey:$encodedValue"
        }
        return "{$body}"
    }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
    }

    private fun Int.toHex4(): String = toString(16).lowercase().padStart(4, '0')
    private fun Int.toHex2(): String = toString(16).lowercase().padStart(2, '0')
}
