package com.lunarentertainment.lunartuya.ui.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightTarget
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
class StudioViewModel @Inject constructor(
    private val repository: SmartLightRepository
) : ViewModel() {

    private data class StudioDraft(
        val colors: List<Long> = listOf(0xFF7B61FFL, 0xFF00E5FFL, 0xFF00FFA3L),
        val selectedStopIndex: Int = 0,
        val speed: Float = 0.45f,
        val smoothness: Float = 0.85f,
        val targetFilterIsGroups: Boolean = true,
        val selectedTarget: LightTarget? = null,
        val statusMessage: String? = null
    )

    private val draft = MutableStateFlow(StudioDraft())

    val uiState: StateFlow<StudioUiState> = combine(
        repository.groups,
        repository.devices,
        repository.activeGradientLoop,
        draft
    ) { groups, devices, activeLoop, d ->
        val groupTargets = groups.map { group ->
            LightTarget.RoomGroup(
                groupId = group.id,
                displayName = group.name,
                deviceCount = group.deviceIds.size,
                tuyaGroupId = group.tuyaGroupId
            )
        }
        val deviceTargets = devices.map { device ->
            LightTarget.SingleDevice(
                deviceId = device.id,
                displayName = device.name
            )
        }
        val allTargets: List<LightTarget> = groupTargets + deviceTargets
        val validTarget = d.selectedTarget
            ?.let { chosen -> allTargets.find { it.id == chosen.id } }
            ?: if (d.targetFilterIsGroups) {
                groupTargets.firstOrNull() ?: deviceTargets.firstOrNull()
            } else {
                deviceTargets.firstOrNull() ?: groupTargets.firstOrNull()
            }
        StudioUiState(
            colors = d.colors,
            selectedStopIndex = d.selectedStopIndex.coerceIn(0, d.colors.lastIndex),
            speed = d.speed,
            smoothness = d.smoothness,
            groupTargets = groupTargets,
            deviceTargets = deviceTargets,
            targetFilterIsGroups = d.targetFilterIsGroups,
            selectedTarget = validTarget,
            activeGradientLoop = activeLoop,
            statusMessage = d.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioUiState()
    )

    fun selectStop(index: Int) {
        draft.update { d ->
            if (index in d.colors.indices) d.copy(selectedStopIndex = index) else d
        }
    }

    fun updateStopColor(index: Int, argb: Long) {
        draft.update { d ->
            if (index !in d.colors.indices) return@update d
            val updated = d.colors.toMutableList().apply { set(index, argb) }
            d.copy(colors = updated, statusMessage = null)
        }
    }

    fun addColorStop() {
        draft.update { d ->
            if (d.colors.size >= 6) return@update d
            val baseColor = d.colors[d.selectedStopIndex.coerceIn(0, d.colors.lastIndex)]
            val hsv = ColorUtils.argbToHsv(baseColor)
            val newColor = ColorUtils.hsvToArgb(
                hue = (hsv[0] + 55f) % 360f,
                saturation = hsv[1].coerceAtLeast(0.75f),
                value = 1f
            )
            val updated = d.colors + newColor
            d.copy(
                colors = updated,
                selectedStopIndex = updated.lastIndex,
                statusMessage = null
            )
        }
    }

    fun removeColorStop(index: Int) {
        draft.update { d ->
            if (d.colors.size <= 2 || index !in d.colors.indices) return@update d
            val updated = d.colors.toMutableList().apply { removeAt(index) }
            val nextIdx = d.selectedStopIndex.coerceAtMost(updated.lastIndex)
            d.copy(colors = updated, selectedStopIndex = nextIdx, statusMessage = null)
        }
    }

    fun updateSpeed(speed: Float) {
        draft.update { it.copy(speed = speed.coerceIn(0f, 1f)) }
    }

    fun updateSmoothness(smoothness: Float) {
        draft.update { it.copy(smoothness = smoothness.coerceIn(0f, 1f)) }
    }

    fun applyPreset(colors: List<Long>) {
        if (colors.size !in 2..6) return
        draft.update { it.copy(colors = colors, selectedStopIndex = 0, statusMessage = null) }
    }

    fun setTargetMode(groups: Boolean) {
        draft.update { d ->
            val currentState = uiState.value
            val fallbackTarget = if (groups) {
                currentState.groupTargets.firstOrNull()
            } else {
                currentState.deviceTargets.firstOrNull()
            }
            d.copy(targetFilterIsGroups = groups, selectedTarget = fallbackTarget)
        }
    }

    fun selectTarget(target: LightTarget) {
        draft.update { it.copy(selectedTarget = target) }
    }

    fun applyLive() {
        val d = draft.value
        val target = uiState.value.selectedTarget ?: d.selectedTarget
        if (target == null) {
            draft.update { it.copy(statusMessage = "Sign in to Tuya to select a room or bulb first") }
            return
        }
        val gradient = GradientLoop(
            id = "grad_live",
            name = "Live Studio Loop",
            colors = d.colors,
            speed = d.speed,
            smoothness = d.smoothness
        )
        viewModelScope.launch {
            repository.applyGradientLoop(gradient, target)
            draft.update { it.copy(statusMessage = "Streaming gradient loop to ${target.displayName}") }
        }
    }

    fun stopActiveLoop() {
        viewModelScope.launch {
            repository.stopActiveGradientLoop()
            draft.update { it.copy(statusMessage = "Stopped live gradient loop") }
        }
    }

    fun saveAsShortcut(name: String) {
        val d = draft.value
        val cleanName = name.trim().ifEmpty { "Studio Loop" }
        val gradient = GradientLoop(
            id = "grad_draft",
            name = cleanName,
            colors = d.colors,
            speed = d.speed,
            smoothness = d.smoothness
        )
        viewModelScope.launch {
            val saved = repository.saveGradientAsShortcut(cleanName, gradient)
            draft.update { it.copy(statusMessage = "Saved \"${saved.name}\" to Pre-Shortcuts") }
        }
    }

    fun clearStatusMessage() {
        draft.update { it.copy(statusMessage = null) }
    }
}
