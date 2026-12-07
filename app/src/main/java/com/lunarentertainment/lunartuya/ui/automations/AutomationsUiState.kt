package com.lunarentertainment.lunartuya.ui.automations

import com.lunarentertainment.lunartuya.domain.model.AutomationEngine
import com.lunarentertainment.lunartuya.domain.model.AutomationRule
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.domain.model.PreShortcut

enum class TriggerKind(val label: String) {
    TIME("Time"),
    SUNRISE("Sunrise"),
    SUNSET("Sunset"),
    GOOGLE_HOME("Google Home")
}

enum class ActionKind(val label: String) {
    PRE_SHORTCUT("Pre-Shortcut"),
    GRADIENT_LOOP("Rotating Gradient")
}

data class AutomationsUiState(
    val rules: List<AutomationRule> = emptyList(),
    val availableShortcuts: List<PreShortcut> = emptyList(),
    val availableGradients: List<GradientLoop> = emptyList(),
    val availableTargets: List<LightTarget> = emptyList(),
    val googleHomeState: GoogleHomeConnectionState = GoogleHomeConnectionState(),
    val bridgeState: BridgeConnectionState = BridgeConnectionState(),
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
    val builderAmbientColors: List<Long> = emptyList(),
    val feedbackMessage: String? = null
)
