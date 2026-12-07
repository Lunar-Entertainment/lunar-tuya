package com.lunarentertainment.lunartuya.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.model.TuyaAccountState
import com.lunarentertainment.lunartuya.domain.repository.SmartLightRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: SmartLightRepository
) : ViewModel() {

    private val selectedRoomId = MutableStateFlow<String?>(null)

    private val repoCatalog = combine(
        repository.devices,
        repository.groups,
        repository.preShortcuts,
        repository.activeShortcutId
    ) { devices, groups, shortcuts, activeShortcutId ->
        RepoCatalog(devices, groups, shortcuts, activeShortcutId)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.accountState,
        repository.activeGradientLoop,
        repoCatalog,
        selectedRoomId
    ) { accountState, activeLoop, catalog, roomFilter ->
        val validRoomFilter = roomFilter?.takeIf { filter ->
            filter == "group_all" ||
                catalog.groups.any { it.id == filter } ||
                catalog.devices.any { it.roomId == filter }
        }
        val filtered = if (validRoomFilter == null || validRoomFilter == "group_all") {
            catalog.devices
        } else {
            val groupDeviceIds = catalog.groups.find { it.id == validRoomFilter }?.deviceIds?.toSet()
            if (groupDeviceIds != null) {
                catalog.devices.filter { it.id in groupDeviceIds }
            } else {
                catalog.devices.filter { it.roomId == validRoomFilter }
            }
        }

        val deviceAmbient = catalog.devices
            .filter { it.isOn }
            .flatMap { it.effectiveGlowColors }
            .distinct()

        val ambientColors = buildList {
            if (activeLoop != null && !activeLoop.isPaused) {
                add(activeLoop.currentColorArgb)
            }
            addAll(deviceAmbient)
        }.distinct().take(3)

        DashboardUiState(
            accountState = accountState,
            activeGradientLoop = activeLoop,
            devices = catalog.devices,
            filteredDevices = filtered,
            groups = catalog.groups,
            selectedRoomId = validRoomFilter,
            preShortcuts = catalog.shortcuts,
            activeShortcutId = catalog.activeShortcutId,
            onCount = catalog.devices.count { it.isOn },
            totalCount = catalog.devices.size,
            ambientGlowColors = ambientColors
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    fun selectRoom(roomId: String?) {
        selectedRoomId.value = roomId
    }

    fun togglePower(deviceId: String) {
        viewModelScope.launch {
            repository.toggleDevicePower(deviceId)
        }
    }

    fun setAllPower(isOn: Boolean) {
        viewModelScope.launch {
            repository.setAllPower(isOn)
        }
    }

    fun setBrightness(deviceId: String, brightness: Float) {
        viewModelScope.launch {
            repository.setDeviceBrightness(deviceId, brightness)
        }
    }

    fun setKelvin(deviceId: String, kelvin: Int) {
        viewModelScope.launch {
            repository.setDeviceKelvin(deviceId, kelvin)
        }
    }

    fun applyPreShortcut(shortcutId: String) {
        viewModelScope.launch {
            repository.applyPreShortcut(shortcutId, target = null)
        }
    }

    fun loginWithEmail(countryCode: String, email: String, password: String) {
        viewModelScope.launch {
            repository.loginWithEmail(countryCode, email, password)
        }
    }

    fun loginWithPhone(countryCode: String, phone: String, password: String) {
        viewModelScope.launch {
            repository.loginWithPhone(countryCode, phone, password)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    fun refreshTuya() {
        viewModelScope.launch {
            repository.refreshHomesAndDevices()
        }
    }

    fun selectHome(homeId: Long) {
        viewModelScope.launch {
            repository.selectHome(homeId)
        }
    }

    fun toggleGradientPause() {
        viewModelScope.launch {
            repository.toggleActiveGradientLoopPause()
        }
    }

    fun stopGradientLoop() {
        viewModelScope.launch {
            repository.stopActiveGradientLoop()
        }
    }

    private data class RepoCatalog(
        val devices: List<LightDevice>,
        val groups: List<LightGroup>,
        val shortcuts: List<PreShortcut>,
        val activeShortcutId: String?
    )
}
