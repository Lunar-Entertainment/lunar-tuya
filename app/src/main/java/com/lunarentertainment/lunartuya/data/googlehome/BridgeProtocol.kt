package com.lunarentertainment.lunartuya.data.googlehome

import com.alibaba.fastjson.JSON
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import kotlin.math.roundToInt

sealed interface BridgeCommand {
    data class StartGradient(
        val gradientId: String,
        val brightness: Float? = null
    ) : BridgeCommand

    data class StopGradient(
        val gradientId: String
    ) : BridgeCommand

    data class SetGradientBrightness(
        val gradientId: String,
        val brightness: Float
    ) : BridgeCommand

    data class SetGradientColor(
        val gradientId: String,
        val hue: Float,
        val saturation: Float,
        val value: Float
    ) : BridgeCommand

    data class ActivateScene(
        val shortcutId: String
    ) : BridgeCommand
}

object BridgeProtocol {

    fun encodeCatalogSyncPayload(
        shortcuts: List<PreShortcut>,
        gradients: List<GradientLoop>,
        activeLoop: ActiveGradientLoopState?
    ): String {
        val shortcutsJson = shortcuts.joinToString(prefix = "[", postfix = "]", separator = ",") { sc ->
            """{"id":"${esc(sc.id)}","name":"${esc(sc.name)}","subtitle":"${esc(sc.subtitle)}"}"""
        }

        val gradientsJson = gradients.joinToString(prefix = "[", postfix = "]", separator = ",") { g ->
            val isOn = activeLoop != null && !activeLoop.isPaused && activeLoop.gradient.id == g.id
            val sampleArgb = if (isOn) activeLoop!!.currentColorArgb else g.colors.first()
            val hsv = ColorUtils.argbToHsv(sampleArgb)
            val loopValue = if (isOn) activeLoop!!.brightness.coerceIn(0.05f, 1f) else hsv[2]
            val brightness = if (isOn) (loopValue * 100f).roundToInt().coerceIn(1, 100) else 85
            val colorsArr = g.colors.joinToString(prefix = "[", postfix = "]", separator = ",") { argb ->
                "\"${ColorUtils.formatHex(argb)}\""
            }
            """{"id":"${esc(g.id)}","name":"${esc(g.name)}","colors":$colorsArr,"speed":${g.speed},"smoothness":${g.smoothness},"isOn":$isOn,"brightness":$brightness,"hue":${hsv[0]},"saturation":${hsv[1]},"value":$loopValue}"""
        }

        return """{"shortcuts":$shortcutsJson,"gradients":$gradientsJson}"""
    }

    fun encodeStateReportPayload(
        activeLoop: ActiveGradientLoopState?,
        gradients: List<GradientLoop>
    ): String {
        val entries = gradients.joinToString(separator = ",") { g ->
            val isOn = activeLoop != null && !activeLoop.isPaused && activeLoop.gradient.id == g.id
            val sampleArgb = if (isOn) activeLoop!!.currentColorArgb else g.colors.first()
            val hsv = ColorUtils.argbToHsv(sampleArgb)
            val loopValue = if (isOn) activeLoop!!.brightness.coerceIn(0.05f, 1f) else hsv[2]
            val brightness = if (isOn) (loopValue * 100f).roundToInt().coerceIn(1, 100) else 85
            val deviceKey = "gradient:${esc(g.id)}"
            """"$deviceKey":{"on":$isOn,"brightness":$brightness,"color":{"spectrumHsv":{"hue":${hsv[0]},"saturation":${hsv[1]},"value":$loopValue}}}"""
        }
        return """{"states":{$entries}}"""
    }

    fun parseBridgeCommand(jsonText: String): BridgeCommand? {
        val obj = runCatching { JSON.parseObject(jsonText) }.getOrNull() ?: return null
        val type = obj.getString("type") ?: return null
        return when (type) {
            "START_GRADIENT" -> {
                val id = obj.getString("gradientId")?.removePrefix("gradient:") ?: return null
                val rawBrightness = obj.getFloat("brightness")
                val normalized = rawBrightness?.let { b ->
                    if (b > 1f) (b / 100f).coerceIn(0.05f, 1f) else b.coerceIn(0.05f, 1f)
                }
                BridgeCommand.StartGradient(gradientId = id, brightness = normalized)
            }
            "STOP_GRADIENT" -> {
                val id = obj.getString("gradientId")?.removePrefix("gradient:") ?: ""
                BridgeCommand.StopGradient(gradientId = id)
            }
            "SET_GRADIENT_BRIGHTNESS" -> {
                val id = obj.getString("gradientId")?.removePrefix("gradient:") ?: return null
                val raw = obj.getFloat("brightness") ?: return null
                val normalized = if (raw > 1f) (raw / 100f).coerceIn(0.05f, 1f) else raw.coerceIn(0.05f, 1f)
                BridgeCommand.SetGradientBrightness(gradientId = id, brightness = normalized)
            }
            "SET_GRADIENT_COLOR" -> {
                val id = obj.getString("gradientId")?.removePrefix("gradient:") ?: return null
                val hue = obj.getFloat("hue") ?: 0f
                val sat = obj.getFloat("saturation") ?: 1f
                val value = obj.getFloat("value") ?: 1f
                BridgeCommand.SetGradientColor(
                    gradientId = id,
                    hue = hue,
                    saturation = sat.coerceIn(0f, 1f),
                    value = value.coerceIn(0.05f, 1f)
                )
            }
            "ACTIVATE_SCENE" -> {
                val id = obj.getString("shortcutId")?.removePrefix("scene:") ?: return null
                BridgeCommand.ActivateScene(shortcutId = id)
            }
            else -> null
        }
    }

    private fun esc(value: String): String = buildString(value.length) {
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
}
