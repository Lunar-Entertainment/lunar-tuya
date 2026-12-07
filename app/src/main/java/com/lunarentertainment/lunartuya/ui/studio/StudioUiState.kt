package com.lunarentertainment.lunartuya.ui.studio

import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.LightTarget

data class StudioUiState(
    val colors: List<Long> = listOf(0xFF7B61FFL, 0xFF00E5FFL, 0xFF00FFA3L),
    val selectedStopIndex: Int = 0,
    val speed: Float = 0.45f,
    val smoothness: Float = 0.85f,
    val groupTargets: List<LightTarget.RoomGroup> = emptyList(),
    val deviceTargets: List<LightTarget.SingleDevice> = emptyList(),
    val targetFilterIsGroups: Boolean = true,
    val selectedTarget: LightTarget? = null,
    val activeGradientLoop: ActiveGradientLoopState? = null,
    val statusMessage: String? = null
) {
    val activeTargets: List<LightTarget>
        get() = if (targetFilterIsGroups) groupTargets else deviceTargets
}
