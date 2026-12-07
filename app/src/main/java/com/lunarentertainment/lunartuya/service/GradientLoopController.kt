package com.lunarentertainment.lunartuya.service

import com.lunarentertainment.lunartuya.data.tuya.DeviceDpMapping
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import kotlinx.coroutines.flow.StateFlow

interface GradientLoopController {
    val activeLoop: StateFlow<ActiveGradientLoopState?>
    fun startLoop(
        gradient: GradientLoop,
        target: LightTarget,
        deviceIds: List<String>,
        brightness: Float,
        dpMappings: Map<String, DeviceDpMapping>
    )
    fun togglePause()
    fun stopLoop()
}
