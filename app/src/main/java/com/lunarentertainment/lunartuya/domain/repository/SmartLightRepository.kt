package com.lunarentertainment.lunartuya.domain.repository

import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.AutomationAction
import com.lunarentertainment.lunartuya.domain.model.AutomationRule
import com.lunarentertainment.lunartuya.domain.model.AutomationTrigger
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.model.TuyaAccountState
import kotlinx.coroutines.flow.Flow

interface SmartLightRepository {
    val accountState: Flow<TuyaAccountState>
    val bridgeState: Flow<BridgeConnectionState>
    val activeGradientLoop: Flow<ActiveGradientLoopState?>
    val devices: Flow<List<LightDevice>>
    val groups: Flow<List<LightGroup>>
    val preShortcuts: Flow<List<PreShortcut>>
    val savedGradients: Flow<List<GradientLoop>>
    val automations: Flow<List<AutomationRule>>
    val activeShortcutId: Flow<String?>

    suspend fun loginWithEmail(countryCode: String, email: String, password: String): Result<Unit>
    suspend fun loginWithPhone(countryCode: String, phone: String, password: String): Result<Unit>
    suspend fun logout(): Result<Unit>
    suspend fun refreshHomesAndDevices(): Result<Unit>
    suspend fun selectHome(homeId: Long): Result<Unit>

    fun configureBridge(bridgeUrl: String, bearerToken: String)
    suspend fun syncCatalogToGoogleHome(): Result<Unit>

    suspend fun toggleDevicePower(deviceId: String)
    suspend fun setDevicePower(deviceId: String, isOn: Boolean)
    suspend fun setAllPower(isOn: Boolean)
    suspend fun setDeviceBrightness(deviceId: String, brightness: Float)
    suspend fun setDeviceKelvin(deviceId: String, kelvin: Int)
    suspend fun setDeviceColor(deviceId: String, argb: Long)

    suspend fun applyPreShortcut(shortcutId: String, target: LightTarget? = null)
    suspend fun applyGradientLoop(gradient: GradientLoop, target: LightTarget)
    suspend fun toggleActiveGradientLoopPause()
    suspend fun stopActiveGradientLoop()
    suspend fun saveGradientAsShortcut(name: String, gradient: GradientLoop): PreShortcut

    suspend fun createAutomation(
        name: String,
        trigger: AutomationTrigger,
        action: AutomationAction,
        target: LightTarget
    ): AutomationRule

    suspend fun toggleAutomation(ruleId: String)
    suspend fun deleteAutomation(ruleId: String)
    suspend fun triggerAutomationNow(ruleId: String)
}
