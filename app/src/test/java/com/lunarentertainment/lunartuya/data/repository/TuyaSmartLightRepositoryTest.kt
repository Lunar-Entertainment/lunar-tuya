package com.lunarentertainment.lunartuya.data.repository

import com.lunarentertainment.lunartuya.data.googlehome.BridgeCommand
import com.lunarentertainment.lunartuya.data.tuya.TuyaDeviceEvent
import com.lunarentertainment.lunartuya.domain.model.AutomationAction
import com.lunarentertainment.lunartuya.domain.model.AutomationTrigger
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightColorMode
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.testing.TestGradientLoopController
import com.lunarentertainment.lunartuya.testing.TestLunarBridgeClient
import com.lunarentertainment.lunartuya.testing.TestTuyaSdkGateway
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TuyaSmartLightRepositoryTest {

    @Test
    fun loginWithEmail_loadsHomesDevicesAndGroups() = runTest {
        val gateway = TestTuyaSdkGateway()
        val controller = TestGradientLoopController()
        val bridge = TestLunarBridgeClient()
        val repo = TuyaSmartLightRepository(gateway, controller, bridge)

        val result = repo.loginWithEmail("1", "alex@example.com", "secret")
        assertTrue(result.isSuccess)

        val account = repo.accountState.first()
        assertTrue(account.isLoggedIn)
        assertEquals("Main Home", account.currentHomeName)
        assertEquals(2, repo.devices.first().size)
        assertEquals(3, repo.groups.first().size)
    }

    @Test
    fun deviceControls_publishExpectedTuyaDpsAndUpdateState() = runTest {
        val gateway = TestTuyaSdkGateway()
        val controller = TestGradientLoopController()
        val bridge = TestLunarBridgeClient()
        val repo = TuyaSmartLightRepository(gateway, controller, bridge)
        repo.loginWithEmail("1", "alex@example.com", "secret")

        repo.setDevicePower("dev_2", true)
        assertTrue(gateway.publishedDeviceDps.last().let { (id, json) ->
            id == "dev_2" && json == """{"20":true}"""
        })

        repo.setDeviceKelvin("dev_1", 4250)
        assertTrue(gateway.publishedDeviceDps.last().let { (id, json) ->
            id == "dev_1" && json.contains(""""21":"white"""") && json.contains(""""23":500""")
        })

        repo.applyPreShortcut("sc_cyber", target = null)
        assertEquals("sc_cyber", repo.activeShortcutId.first())
        assertTrue(repo.devices.first().all { it.mode == LightColorMode.COLOR && it.colorArgb == 0xFF00E5FFL })
    }

    @Test
    fun applyGradientLoop_startsControllerForNativeTuyaGroup() = runTest {
        val gateway = TestTuyaSdkGateway()
        val controller = TestGradientLoopController()
        val bridge = TestLunarBridgeClient()
        val repo = TuyaSmartLightRepository(gateway, controller, bridge)
        repo.loginWithEmail("1", "alex@example.com", "secret")

        val loop = GradientLoop(
            id = "g1",
            name = "Studio Pulse",
            colors = listOf(0xFF7B61FFL, 0xFF00E5FFL),
            speed = 0.5f,
            smoothness = 0.9f
        )
        val groupTarget = LightTarget.RoomGroup(
            groupId = "tuya_group_99",
            displayName = "Studio Group",
            deviceCount = 1,
            tuyaGroupId = 99L
        )

        repo.applyGradientLoop(loop, groupTarget)

        assertEquals(listOf("dev_2"), controller.lastStartedDeviceIds)
        assertNotNull(repo.activeGradientLoop.first())
        assertEquals(LightColorMode.GRADIENT_LOOP, repo.devices.first().first { it.id == "dev_2" }.mode)

        repo.setDevicePower("dev_2", false)
        assertNull(repo.activeGradientLoop.first())
        val dev2AfterOff = repo.devices.first().first { it.id == "dev_2" }
        assertNull(dev2AfterOff.activeGradient)
        assertEquals(LightColorMode.COLOR, dev2AfterOff.mode)

        repo.applyGradientLoop(loop, groupTarget)
        assertNotNull(repo.devices.first().first { it.id == "dev_2" }.activeGradient)
        repo.stopActiveGradientLoop()
        val dev2AfterStop = repo.devices.first().first { it.id == "dev_2" }
        assertNull(repo.activeGradientLoop.first())
        assertNull(dev2AfterStop.activeGradient)
        assertEquals(LightColorMode.COLOR, dev2AfterStop.mode)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun incomingDpEvent_updatesDeviceStateReactively() = runTest {
        val gateway = TestTuyaSdkGateway()
        val controller = TestGradientLoopController()
        val bridge = TestLunarBridgeClient()
        val repo = TuyaSmartLightRepository(
            sdkGateway = gateway,
            gradientLoopController = controller,
            bridgeClient = bridge,
            eventDispatcher = UnconfinedTestDispatcher(testScheduler)
        )
        repo.loginWithEmail("1", "alex@example.com", "secret")

        gateway.emitEvent(
            TuyaDeviceEvent.DpUpdated(
                deviceId = "dev_2",
                dps = mapOf("20" to true, "21" to "white", "22" to 900, "23" to 1000)
            )
        )

        val updated = repo.devices.first().first { it.id == "dev_2" }
        assertTrue(updated.isOn)
        assertEquals(LightColorMode.WHITE_KELVIN, updated.mode)
        assertEquals(6500, updated.kelvin)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun bridgeCommands_startStopGradientAndActivateScene() = runTest {
        val gateway = TestTuyaSdkGateway()
        val controller = TestGradientLoopController()
        val bridge = TestLunarBridgeClient()
        val repo = TuyaSmartLightRepository(
            sdkGateway = gateway,
            gradientLoopController = controller,
            bridgeClient = bridge,
            eventDispatcher = UnconfinedTestDispatcher(testScheduler)
        )
        repo.loginWithEmail("1", "alex@example.com", "secret")
        repo.configureBridge("http://10.0.2.2:8080", "tok")

        val customLoop = GradientLoop(
            id = "temp",
            name = "Prism Bridge",
            colors = listOf(0xFFFF00AAL, 0xFF00E5FFL),
            speed = 0.5f,
            smoothness = 0.85f
        )
        repo.saveGradientAsShortcut("Prism Bridge", customLoop)
        val savedGrad = repo.savedGradients.first().first { it.name == "Prism Bridge" }
        assertTrue(bridge.pushedCatalogCount >= 1)

        bridge.emitCommand(BridgeCommand.StartGradient(savedGrad.id, brightness = 0.75f))
        val runningLoop = repo.activeGradientLoop.first()
        assertNotNull(runningLoop)
        assertEquals(savedGrad.id, runningLoop?.gradient?.id)
        assertTrue(bridge.reportStateCount >= 1)

        bridge.emitCommand(BridgeCommand.StopGradient(savedGrad.id))
        assertNull(repo.activeGradientLoop.first())

        bridge.emitCommand(BridgeCommand.ActivateScene("sc_cyber"))
        assertEquals("sc_cyber", repo.activeShortcutId.first())
    }

    @Test
    fun automationLifecycle_createTriggerToggleDelete() = runTest {
        val gateway = TestTuyaSdkGateway()
        val controller = TestGradientLoopController()
        val bridge = TestLunarBridgeClient()
        val repo = TuyaSmartLightRepository(gateway, controller, bridge)
        repo.loginWithEmail("1", "alex@example.com", "secret")

        val rule = repo.createAutomation(
            name = "Cyber Desk",
            trigger = AutomationTrigger.GoogleHomePhrase("Hey Google, cyber desk"),
            action = AutomationAction.RunPreShortcut(
                shortcutId = "sc_cyber",
                shortcutName = "Cyber Pulse",
                previewColors = listOf(0xFF00E5FFL)
            ),
            target = LightTarget.SingleDevice("dev_2", "Desk Strip")
        )

        repo.triggerAutomationNow(rule.id)
        val triggered = repo.automations.first().first { it.id == rule.id }
        assertNotNull(triggered.lastTriggeredLabel)
        assertEquals(0xFF00E5FFL, repo.devices.first().first { it.id == "dev_2" }.colorArgb)

        repo.toggleAutomation(rule.id)
        assertFalse(repo.automations.first().first { it.id == rule.id }.isEnabled)

        repo.deleteAutomation(rule.id)
        assertNull(repo.automations.first().find { it.id == rule.id })
    }
}
