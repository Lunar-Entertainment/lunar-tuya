package com.lunarentertainment.lunartuya.service

import com.lunarentertainment.lunartuya.data.tuya.DeviceDpMapping
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class GradientLoopRunConfig(
    val gradient: GradientLoop,
    val target: LightTarget,
    val deviceIds: List<String>,
    val brightness: Float,
    val dpMappings: Map<String, DeviceDpMapping>
)

@Singleton
class GradientLoopStateHolder @Inject constructor() {
    private val _activeLoop = MutableStateFlow<ActiveGradientLoopState?>(null)
    val activeLoop: StateFlow<ActiveGradientLoopState?> = _activeLoop.asStateFlow()

    @Volatile
    var currentConfig: GradientLoopRunConfig? = null

    fun updateState(state: ActiveGradientLoopState?) {
        _activeLoop.value = state
    }
}
