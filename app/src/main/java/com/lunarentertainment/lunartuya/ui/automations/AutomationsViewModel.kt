package com.lunarentertainment.lunartuya.ui.automations

import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lunarentertainment.lunartuya.data.googlehome.GoogleHomeGateway
import com.lunarentertainment.lunartuya.domain.model.AutomationAction
import com.lunarentertainment.lunartuya.domain.model.AutomationEngine
import com.lunarentertainment.lunartuya.domain.model.AutomationRule
import com.lunarentertainment.lunartuya.domain.model.AutomationTrigger
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.repository.SmartLightRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AutomationsViewModel @Inject constructor(
    private val repository: SmartLightRepository,
    private val googleHomeGateway: GoogleHomeGateway
) : ViewModel() {

    private data class BuilderDraft(
        val selectedEngine: AutomationEngine = AutomationEngine.LOCAL,
        val googleHomeTriggerType: GoogleHomeTriggerType = GoogleHomeTriggerType.PRESENCE_HOME,
        val selectedSensorDeviceId: String? = null,
        val triggerKind: TriggerKind = TriggerKind.SUNSET,
        val hour: Int = 19,
        val minute: Int = 30,
        val daysLabel: String = "Every day",
        val sunOffsetMinutes: Int = 0,
        val googlePhrase: String = "Hey Google, cinema lights",
        val actionKind: ActionKind = ActionKind.PRE_SHORTCUT,
        val selectedShortcutId: String? = null,
        val selectedGradientId: String? = null,
        val selectedTarget: LightTarget? = null,
        val customName: String = "",
        val feedbackMessage: String? = null
    )

    private val draft = MutableStateFlow(BuilderDraft())

    private val catalogFlow = combine(
        repository.automations,
        repository.preShortcuts,
        repository.savedGradients,
        repository.groups,
        repository.devices
    ) { rules, shortcuts, gradients, groups, devices ->
        CatalogSnapshot(rules, shortcuts, gradients, groups, devices)
    }

    val uiState: StateFlow<AutomationsUiState> = combine(
        catalogFlow,
        googleHomeGateway.connectionState,
        repository.bridgeState,
        draft
    ) { catalog, googleHomeState, bridgeState, d ->
        val groupTargets = catalog.groups.map { group ->
            LightTarget.RoomGroup(
                groupId = group.id,
                displayName = group.name,
                deviceCount = group.deviceIds.size,
                tuyaGroupId = group.tuyaGroupId
            )
        }
        val deviceTargets = catalog.devices.map { device ->
            LightTarget.SingleDevice(
                deviceId = device.id,
                displayName = device.name
            )
        }
        val allTargets: List<LightTarget> = (groupTargets + deviceTargets).ifEmpty {
            listOf(
                LightTarget.RoomGroup(
                    groupId = "group_all",
                    displayName = "All Lights",
                    deviceCount = 0
                )
            )
        }

        val selectedShortcut = catalog.shortcuts.find { it.id == d.selectedShortcutId }
            ?: catalog.shortcuts.firstOrNull()
        val selectedGradient = catalog.gradients.find { it.id == d.selectedGradientId }
            ?: catalog.gradients.firstOrNull()
        val selectedTarget = d.selectedTarget
            ?.let { chosen -> allTargets.find { it.id == chosen.id } }
            ?: allTargets.firstOrNull()

        val ambientColors = when (d.actionKind) {
            ActionKind.PRE_SHORTCUT -> selectedShortcut?.previewColors.orEmpty()
            ActionKind.GRADIENT_LOOP -> selectedGradient?.colors.orEmpty()
        }

        val sensorCandidates = googleHomeState.devices.filter {
            it.supportsOccupancy || it.supportsContact
        }
        val validSensorId = d.selectedSensorDeviceId
            ?.takeIf { id -> sensorCandidates.any { it.id == id } }
            ?: sensorCandidates.firstOrNull()?.id

        AutomationsUiState(
            rules = catalog.rules,
            availableShortcuts = catalog.shortcuts,
            availableGradients = catalog.gradients,
            availableTargets = allTargets,
            googleHomeState = googleHomeState,
            bridgeState = bridgeState,
            selectedEngine = d.selectedEngine,
            googleHomeTriggerType = d.googleHomeTriggerType,
            selectedSensorDeviceId = validSensorId,
            triggerKind = d.triggerKind,
            hour = d.hour,
            minute = d.minute,
            daysLabel = d.daysLabel,
            sunOffsetMinutes = d.sunOffsetMinutes,
            googlePhrase = d.googlePhrase,
            actionKind = d.actionKind,
            selectedShortcutId = selectedShortcut?.id,
            selectedGradientId = selectedGradient?.id,
            selectedTarget = selectedTarget,
            customName = d.customName,
            builderAmbientColors = ambientColors,
            feedbackMessage = d.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AutomationsUiState()
    )

    fun selectEngine(engine: AutomationEngine) {
        draft.update { it.copy(selectedEngine = engine) }
    }

    fun selectGoogleHomeTrigger(type: GoogleHomeTriggerType) {
        draft.update { it.copy(googleHomeTriggerType = type) }
    }

    fun selectSensorDevice(deviceId: String) {
        draft.update { it.copy(selectedSensorDeviceId = deviceId) }
    }

    fun selectTriggerKind(kind: TriggerKind) {
        draft.update { it.copy(triggerKind = kind) }
    }

    fun adjustTime(hourDelta: Int, minuteDelta: Int) {
        draft.update { d ->
            val totalMinutes = ((d.hour * 60 + d.minute + hourDelta * 60 + minuteDelta) % 1440 + 1440) % 1440
            d.copy(hour = totalMinutes / 60, minute = totalMinutes % 60)
        }
    }

    fun setDaysLabel(daysLabel: String) {
        draft.update { it.copy(daysLabel = daysLabel) }
    }

    fun setSunOffset(offsetMinutes: Int) {
        draft.update { it.copy(sunOffsetMinutes = offsetMinutes) }
    }

    fun setGooglePhrase(phrase: String) {
        draft.update { it.copy(googlePhrase = phrase) }
    }

    fun selectActionKind(kind: ActionKind) {
        draft.update { it.copy(actionKind = kind) }
    }

    fun selectShortcut(shortcutId: String) {
        draft.update { it.copy(selectedShortcutId = shortcutId) }
    }

    fun selectGradient(gradientId: String) {
        draft.update { it.copy(selectedGradientId = gradientId) }
    }

    fun selectTarget(target: LightTarget) {
        draft.update { it.copy(selectedTarget = target) }
    }

    fun setCustomName(name: String) {
        draft.update { it.copy(customName = name) }
    }

    fun connectGoogleHome(activity: ComponentActivity) {
        viewModelScope.launch {
            val result = googleHomeGateway.requestAuthorization(activity)
            result.onFailure { err ->
                draft.update { it.copy(feedbackMessage = err.message ?: "Google Home auth failed") }
            }
        }
    }

    fun refreshGoogleHome() {
        viewModelScope.launch {
            googleHomeGateway.refreshStructures()
        }
    }

    fun selectGoogleHomeStructure(structureId: String) {
        googleHomeGateway.selectStructure(structureId)
    }

    fun configureBridge(bridgeUrl: String, bearerToken: String) {
        repository.configureBridge(bridgeUrl, bearerToken)
        draft.update { it.copy(feedbackMessage = "Fulfillment bridge updated") }
    }

    fun syncToGoogleHome() {
        viewModelScope.launch {
            val result = repository.syncCatalogToGoogleHome()
            draft.update {
                it.copy(
                    feedbackMessage = result.fold(
                        onSuccess = { "Catalog synced & Google Home requestSync queued" },
                        onFailure = { err -> err.message ?: "Bridge sync failed" }
                    )
                )
            }
        }
    }

    fun createRule() {
        val d = draft.value
        val state = uiState.value

        if (d.selectedEngine == AutomationEngine.GOOGLE_HOME) {
            createGoogleHomeNativeRule(d, state)
            return
        }

        val target = state.selectedTarget ?: d.selectedTarget ?: return

        val trigger = when (d.triggerKind) {
            TriggerKind.TIME -> AutomationTrigger.ScheduledTime(
                hour = d.hour,
                minute = d.minute,
                daysLabel = d.daysLabel
            )
            TriggerKind.SUNRISE -> AutomationTrigger.Sunrise(d.sunOffsetMinutes)
            TriggerKind.SUNSET -> AutomationTrigger.Sunset(d.sunOffsetMinutes)
            TriggerKind.GOOGLE_HOME -> AutomationTrigger.GoogleHomePhrase(
                d.googlePhrase.trim().ifEmpty { "Hey Google, lights on" }
            )
        }

        val action = when (d.actionKind) {
            ActionKind.PRE_SHORTCUT -> {
                val shortcutId = d.selectedShortcutId ?: state.selectedShortcutId
                val shortcut = state.availableShortcuts.find { it.id == shortcutId }
                    ?: return
                AutomationAction.RunPreShortcut(
                    shortcutId = shortcut.id,
                    shortcutName = shortcut.name,
                    previewColors = shortcut.previewColors
                )
            }
            ActionKind.GRADIENT_LOOP -> {
                val gradientId = d.selectedGradientId ?: state.selectedGradientId
                val gradient = state.availableGradients.find { it.id == gradientId }
                    ?: return
                AutomationAction.RunGradientLoop(gradient)
            }
        }

        viewModelScope.launch {
            val created = repository.createAutomation(
                name = d.customName,
                trigger = trigger,
                action = action,
                target = target
            )
            draft.update {
                it.copy(
                    customName = "",
                    feedbackMessage = "Created \"${created.name}\""
                )
            }
        }
    }

    private fun createGoogleHomeNativeRule(d: BuilderDraft, state: AutomationsUiState) {
        val structureId = state.googleHomeState.selectedStructureId
            ?: state.googleHomeState.structures.firstOrNull()?.id
            ?: run {
                draft.update { it.copy(feedbackMessage = "Connect a Google Home structure first") }
                return
            }

        val (virtualId, virtualName) = when (d.actionKind) {
            ActionKind.PRE_SHORTCUT -> {
                val shortcut = state.availableShortcuts.find {
                    it.id == (d.selectedShortcutId ?: state.selectedShortcutId)
                } ?: return
                "scene:${shortcut.id}" to shortcut.name
            }
            ActionKind.GRADIENT_LOOP -> {
                val gradient = state.availableGradients.find {
                    it.id == (d.selectedGradientId ?: state.selectedGradientId)
                } ?: return
                "gradient:${gradient.id}" to gradient.name
            }
        }

        viewModelScope.launch {
            val result = googleHomeGateway.createNativeAutomation(
                name = d.customName.trim().ifEmpty { "${d.googleHomeTriggerType.label} → $virtualName" },
                description = "Runs $virtualName via Lunar Tuya fulfillment",
                structureId = structureId,
                triggerType = d.googleHomeTriggerType,
                sensorDeviceId = d.selectedSensorDeviceId ?: state.selectedSensorDeviceId,
                hour = d.hour,
                minute = d.minute,
                voicePhrase = d.googlePhrase,
                targetVirtualDeviceId = virtualId,
                targetVirtualDeviceName = virtualName
            )
            draft.update {
                it.copy(
                    customName = if (result.isSuccess) "" else it.customName,
                    feedbackMessage = result.fold(
                        onSuccess = { created -> "Bound Google Home rule \"${created.name}\"" },
                        onFailure = { err -> err.message ?: "Failed to create Google Home rule" }
                    )
                )
            }
        }
    }

    fun deleteGoogleHomeAutomation(structureId: String, automationId: String) {
        viewModelScope.launch {
            googleHomeGateway.deleteNativeAutomation(structureId, automationId)
        }
    }

    fun toggleRule(ruleId: String) {
        viewModelScope.launch {
            repository.toggleAutomation(ruleId)
        }
    }

    fun deleteRule(ruleId: String) {
        viewModelScope.launch {
            repository.deleteAutomation(ruleId)
        }
    }

    fun triggerNow(ruleId: String) {
        viewModelScope.launch {
            repository.triggerAutomationNow(ruleId)
            val ruleName = uiState.value.rules.find { it.id == ruleId }?.name ?: "Automation"
            draft.update { it.copy(feedbackMessage = "Executed \"$ruleName\"") }
        }
    }

    fun clearFeedback() {
        draft.update { it.copy(feedbackMessage = null) }
    }

    private data class CatalogSnapshot(
        val rules: List<AutomationRule>,
        val shortcuts: List<PreShortcut>,
        val gradients: List<GradientLoop>,
        val groups: List<LightGroup>,
        val devices: List<LightDevice>
    )
}
