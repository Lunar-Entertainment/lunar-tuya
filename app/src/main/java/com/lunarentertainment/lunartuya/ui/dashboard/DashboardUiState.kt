package com.lunarentertainment.lunartuya.ui.dashboard

import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.model.TuyaAccountState

data class DashboardUiState(
    val accountState: TuyaAccountState = TuyaAccountState(),
    val activeGradientLoop: ActiveGradientLoopState? = null,
    val devices: List<LightDevice> = emptyList(),
    val filteredDevices: List<LightDevice> = emptyList(),
    val groups: List<LightGroup> = emptyList(),
    val selectedRoomId: String? = null,
    val preShortcuts: List<PreShortcut> = emptyList(),
    val activeShortcutId: String? = null,
    val onCount: Int = 0,
    val totalCount: Int = 0,
    val ambientGlowColors: List<Long> = emptyList()
)
