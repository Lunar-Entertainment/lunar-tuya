package com.lunarentertainment.lunartuya.data.googlehome

import com.alibaba.fastjson.JSON
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.model.ShortcutAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BridgeProtocolTest {

    @Test
    fun encodeCatalogSyncPayload_encodesShortcutsGradientsAndActiveState() {
        val grad = GradientLoop(
            id = "grad_aurora",
            name = "Aurora Mist",
            colors = listOf(0xFF22D3EEL, 0xFF7C3AEDL),
            speed = 0.5f,
            smoothness = 0.9f
        )
        val shortcut = PreShortcut(
            id = "sc_cyber",
            name = "Cyber Pulse",
            subtitle = "Cyan/Violet glow",
            action = ShortcutAction.GradientScene(grad),
            previewColors = grad.colors
        )
        val activeLoop = ActiveGradientLoopState(
            gradient = grad,
            target = LightTarget.RoomGroup("group_all", "All Lights", 2),
            isRunning = true,
            isPaused = false,
            currentColorArgb = 0xFF22D3EEL,
            intervalMs = 800L
        )

        val jsonText = BridgeProtocol.encodeCatalogSyncPayload(
            shortcuts = listOf(shortcut),
            gradients = listOf(grad),
            activeLoop = activeLoop
        )

        val parsed = JSON.parseObject(jsonText)
        val shortcutsArr = parsed.getJSONArray("shortcuts")
        val gradientsArr = parsed.getJSONArray("gradients")
        assertEquals(1, shortcutsArr.size)
        assertEquals("sc_cyber", shortcutsArr.getJSONObject(0).getString("id"))
        assertEquals(1, gradientsArr.size)
        val gObj = gradientsArr.getJSONObject(0)
        assertEquals("grad_aurora", gObj.getString("id"))
        assertTrue(gObj.getBoolean("isOn"))
    }

    @Test
    fun parseBridgeCommand_parsesAllSupportedCommandsAndNormalizesIds() {
        val start = BridgeProtocol.parseBridgeCommand(
            """{"type":"START_GRADIENT","gradientId":"gradient:grad_1","brightness":80}"""
        )
        assertEquals(
            BridgeCommand.StartGradient(gradientId = "grad_1", brightness = 0.8f),
            start
        )

        val stop = BridgeProtocol.parseBridgeCommand(
            """{"type":"STOP_GRADIENT","gradientId":"grad_1"}"""
        )
        assertEquals(BridgeCommand.StopGradient("grad_1"), stop)

        val bright = BridgeProtocol.parseBridgeCommand(
            """{"type":"SET_GRADIENT_BRIGHTNESS","gradientId":"grad_1","brightness":50}"""
        )
        assertEquals(BridgeCommand.SetGradientBrightness("grad_1", 0.5f), bright)

        val color = BridgeProtocol.parseBridgeCommand(
            """{"type":"SET_GRADIENT_COLOR","gradientId":"grad_1","hue":180,"saturation":0.75,"value":0.9}"""
        )
        assertEquals(BridgeCommand.SetGradientColor("grad_1", 180f, 0.75f, 0.9f), color)

        val scene = BridgeProtocol.parseBridgeCommand(
            """{"type":"ACTIVATE_SCENE","shortcutId":"scene:sc_cyber"}"""
        )
        assertEquals(BridgeCommand.ActivateScene("sc_cyber"), scene)

        assertNull(BridgeProtocol.parseBridgeCommand("not-json"))
        assertNull(BridgeProtocol.parseBridgeCommand("""{"type":"UNKNOWN"}"""))
    }

    @Test
    fun encodeCatalogAndStateReport_preserveActiveLoopBrightnessAndEscapeControls() {
        val grad = GradientLoop(
            id = "grad_dim",
            name = "Dimmed\nLoop\t1",
            colors = listOf(0xFFFF0000L, 0xFF0000FFL),
            speed = 0.5f,
            smoothness = 0.8f
        )
        val shortcut = PreShortcut(
            id = "sc_esc",
            name = "Line\nBreak\tTest",
            subtitle = "Escaped",
            action = ShortcutAction.GradientScene(grad, brightness = 0.42f),
            previewColors = grad.colors
        )
        val activeLoop = ActiveGradientLoopState(
            gradient = grad,
            target = LightTarget.RoomGroup("group_all", "All Lights", 1),
            isRunning = true,
            isPaused = false,
            currentColorArgb = 0xFFFF0000L, // UI display color at full V=1.0
            intervalMs = 800L,
            brightness = 0.42f
        )

        val catalogJson = BridgeProtocol.encodeCatalogSyncPayload(listOf(shortcut), listOf(grad), activeLoop)
        val catalogObj = JSON.parseObject(catalogJson)
        assertEquals("Line\nBreak\tTest", catalogObj.getJSONArray("shortcuts").getJSONObject(0).getString("name"))
        val gObj = catalogObj.getJSONArray("gradients").getJSONObject(0)
        assertEquals(42, gObj.getIntValue("brightness"))
        assertEquals(0.42f, gObj.getFloatValue("value"), 0.01f)

        val stateJson = BridgeProtocol.encodeStateReportPayload(activeLoop, listOf(grad))
        val stateObj = JSON.parseObject(stateJson).getJSONObject("states").getJSONObject("gradient:grad_dim")
        assertEquals(42, stateObj.getIntValue("brightness"))
        assertEquals(0.42f, stateObj.getJSONObject("color").getJSONObject("spectrumHsv").getFloatValue("value"), 0.01f)
    }
}
