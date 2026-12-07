package com.lunarentertainment.lunartuya.ui

import com.lunarentertainment.lunartuya.data.repository.TuyaSmartLightRepository
import com.lunarentertainment.lunartuya.domain.model.AutomationEngine
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import com.lunarentertainment.lunartuya.domain.model.LightColorMode
import com.lunarentertainment.lunartuya.testing.TestGoogleHomeGateway
import com.lunarentertainment.lunartuya.testing.TestGradientLoopController
import com.lunarentertainment.lunartuya.testing.TestLunarBridgeClient
import com.lunarentertainment.lunartuya.testing.TestTuyaSdkGateway
import com.lunarentertainment.lunartuya.ui.automations.ActionKind
import com.lunarentertainment.lunartuya.ui.automations.AutomationsViewModel
import com.lunarentertainment.lunartuya.ui.automations.TriggerKind
import com.lunarentertainment.lunartuya.ui.dashboard.DashboardViewModel
import com.lunarentertainment.lunartuya.ui.studio.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dashboardViewModel_logsInFiltersRoomAndAppliesPreShortcut() = runTest(testDispatcher) {
        val repo = TuyaSmartLightRepository(
            TestTuyaSdkGateway(),
            TestGradientLoopController(),
            TestLunarBridgeClient()
        )
        val viewModel = DashboardViewModel(repo)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        testScheduler.advanceUntilIdle()

        viewModel.loginWithEmail("1", "alex@example.com", "secret")
        testScheduler.advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.totalCount)

        viewModel.selectRoom("room_101")
        testScheduler.advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredDevices.size)

        viewModel.applyPreShortcut("sc_focus")
        testScheduler.advanceUntilIdle()
        assertEquals("sc_focus", viewModel.uiState.value.activeShortcutId)
        assertTrue(viewModel.uiState.value.devices.all { it.mode == LightColorMode.WHITE_KELVIN && it.kelvin == 5400 })
    }

    @Test
    fun studioViewModel_enforcesTwoToSixColorStops_andSavesShortcut() = runTest(testDispatcher) {
        val repo = TuyaSmartLightRepository(
            TestTuyaSdkGateway(),
            TestGradientLoopController(),
            TestLunarBridgeClient()
        )
        repo.loginWithEmail("1", "alex@example.com", "secret")
        val viewModel = StudioViewModel(repo)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        testScheduler.advanceUntilIdle()

        viewModel.removeColorStop(2)
        viewModel.removeColorStop(1)
        testScheduler.advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.colors.size)

        repeat(6) { viewModel.addColorStop() }
        testScheduler.advanceUntilIdle()
        assertEquals(6, viewModel.uiState.value.colors.size)

        viewModel.applyLive()
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.statusMessage?.startsWith("Streaming gradient loop") == true)

        viewModel.saveAsShortcut("Prism Wave")
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.statusMessage?.contains("Prism Wave") == true)
    }

    @Test
    fun automationsViewModel_buildsAndTriggersRule() = runTest(testDispatcher) {
        val repo = TuyaSmartLightRepository(
            TestTuyaSdkGateway(),
            TestGradientLoopController(),
            TestLunarBridgeClient()
        )
        repo.loginWithEmail("1", "alex@example.com", "secret")
        val viewModel = AutomationsViewModel(repo, TestGoogleHomeGateway())

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        testScheduler.advanceUntilIdle()

        val initialRuleCount = viewModel.uiState.value.rules.size

        viewModel.selectTriggerKind(TriggerKind.GOOGLE_HOME)
        viewModel.setGooglePhrase("Hey Google, relax lights")
        viewModel.selectActionKind(ActionKind.GRADIENT_LOOP)
        viewModel.setCustomName("Relax Routine")
        viewModel.createRule()
        testScheduler.advanceUntilIdle()

        val rules = viewModel.uiState.value.rules
        assertEquals(initialRuleCount + 1, rules.size)
        val created = rules.first()
        assertEquals("Relax Routine", created.name)

        viewModel.triggerNow(created.id)
        testScheduler.advanceUntilIdle()
        assertEquals("Triggered just now", viewModel.uiState.value.rules.first().lastTriggeredLabel)
    }

    @Test
    fun automationsViewModel_bindsGoogleHomeNativeAutomationAndSyncsBridge() = runTest(testDispatcher) {
        val bridge = TestLunarBridgeClient()
        val googleHome = TestGoogleHomeGateway()
        val repo = TuyaSmartLightRepository(
            TestTuyaSdkGateway(),
            TestGradientLoopController(),
            bridge
        )
        repo.loginWithEmail("1", "alex@example.com", "secret")
        val viewModel = AutomationsViewModel(repo, googleHome)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        testScheduler.advanceUntilIdle()

        viewModel.configureBridge("http://10.0.2.2:8080", "dev-secret")
        viewModel.syncToGoogleHome()
        testScheduler.advanceUntilIdle()
        assertEquals(1, bridge.pushedCatalogCount)
        assertTrue(viewModel.uiState.value.bridgeState.isConnected)

        viewModel.selectEngine(AutomationEngine.GOOGLE_HOME)
        viewModel.selectGoogleHomeTrigger(GoogleHomeTriggerType.SENSOR_MOTION)
        viewModel.selectActionKind(ActionKind.GRADIENT_LOOP)
        viewModel.setCustomName("Hallway Aurora")
        viewModel.createRule()
        testScheduler.advanceUntilIdle()

        val nativeRules = viewModel.uiState.value.googleHomeState.nativeAutomations
        assertEquals(1, nativeRules.size)
        assertEquals("Hallway Aurora", nativeRules.first().name)
        assertTrue(viewModel.uiState.value.feedbackMessage?.contains("Bound Google Home rule") == true)
    }
}
